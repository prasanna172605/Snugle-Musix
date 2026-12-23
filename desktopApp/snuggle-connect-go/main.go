package main

import (
	"bytes"
	"crypto/aes"
	"crypto/cipher"
	"crypto/rand"
	"crypto/sha256"
	"crypto/subtle"
	"encoding/base64"
	"encoding/hex"
	"encoding/json"
	"flag"
	"fmt"
	"io"
	"log"
	"math/big"
	"net"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"time"
)

const (
	discoveryPort = 45679
	serviceType   = "snuggle-connect-v1"
)

type Peer struct {
	ID         string `json:"id"`
	Name       string `json:"name"`
	Platform   string `json:"platform"`
	Host       string `json:"host"`
	Port       int    `json:"port"`
	LastSeenMs int64  `json:"lastSeenMs"`
}

type TrackDTO struct {
	ID           string `json:"id,omitempty"`
	VideoID      string `json:"videoId,omitempty"`
	Title        string `json:"title"`
	Artist       string `json:"artist"`
	Album        string `json:"album,omitempty"`
	DurationSec  int    `json:"durationSec"`
	ThumbnailURL string `json:"thumbnailUrl,omitempty"`
	Thumbnail    string `json:"thumbnail,omitempty"`
}

func (t TrackDTO) normalized() TrackDTO {
	id := strings.TrimSpace(t.ID)
	if id == "" {
		id = strings.TrimSpace(t.VideoID)
	}
	thumb := strings.TrimSpace(t.ThumbnailURL)
	if thumb == "" {
		thumb = strings.TrimSpace(t.Thumbnail)
	}
	t.ID = id
	t.VideoID = id
	t.ThumbnailURL = thumb
	t.Thumbnail = thumb
	return t
}

type PlaylistDTO struct {
	ID     string     `json:"id,omitempty"`
	SyncID string     `json:"syncId,omitempty"`
	Name   string     `json:"name,omitempty"`
	Title  string     `json:"title,omitempty"`
	Tracks []TrackDTO `json:"tracks"`
}

func (p PlaylistDTO) normalized() PlaylistDTO {
	id := strings.TrimSpace(p.ID)
	if id == "" {
		id = strings.TrimSpace(p.SyncID)
	}
	name := strings.TrimSpace(p.Name)
	if name == "" {
		name = strings.TrimSpace(p.Title)
	}
	p.ID = id
	p.SyncID = id
	p.Name = name
	p.Title = name
	p.Tracks = dedupTracks(p.Tracks)
	return p
}

type PlaybackStateDTO struct {
	DeviceID        string     `json:"deviceId"`
	DeviceName      string     `json:"deviceName"`
	Platform        string     `json:"platform"`
	Playing         bool       `json:"playing"`
	PlayImmediately bool       `json:"playImmediately,omitempty"`
	Volume          float64    `json:"volume"`
	PositionMs      int64      `json:"positionMs"`
	DurationMs      int64      `json:"durationMs"`
	Shuffle         bool       `json:"shuffle,omitempty"`
	Repeat          string     `json:"repeat,omitempty"`
	Current         *TrackDTO  `json:"current,omitempty"`
	Queue           []TrackDTO `json:"queue,omitempty"`
	Items           []TrackDTO `json:"items,omitempty"`
	Index           int        `json:"index"`
}

func (s PlaybackStateDTO) normalized() PlaybackStateDTO {
	if len(s.Queue) == 0 && len(s.Items) > 0 {
		s.Queue = s.Items
	}
	for i := range s.Queue {
		s.Queue[i] = s.Queue[i].normalized()
	}
	s.Items = s.Queue
	if s.Current != nil {
		c := s.Current.normalized()
		s.Current = &c
	} else if s.Index >= 0 && s.Index < len(s.Queue) {
		c := s.Queue[s.Index]
		s.Current = &c
	}
	return s
}

type PersistedConnectState struct {
	DeviceID       string `json:"deviceId"`
	PairedPeerID   string `json:"pairedPeerId"`
	PairedPeerName string `json:"pairedPeerName"`
	PairedPeerHost string `json:"pairedPeerHost"`
	PairedPeerPort int    `json:"pairedPeerPort"`
	PairedToken    string `json:"pairedToken"`
}

type Adapter struct {
	mu              sync.RWMutex
	persistPath     string
	deviceID        string
	deviceName      string
	lanPort         int
	pairingCode     string
	pairingExpMs    int64
	pairedPeerID    string
	pairedPeerName  string
	pairedPeerHost  string
	pairedPeerPort  int
	pairedToken     string
	peers           map[string]Peer
	localState      PlaybackStateDTO
	pendingHandoff  *PlaybackStateDTO
	syncedPlaylists []PlaylistDTO
}

func connectStatePath() string {
	dir := os.Getenv("LOCALAPPDATA")
	if dir == "" {
		home, _ := os.UserHomeDir()
		dir = filepath.Join(home, ".snugglemusix")
	} else {
		dir = filepath.Join(dir, "SnuggleMusix")
	}
	_ = os.MkdirAll(dir, 0o755)
	return filepath.Join(dir, "snuggle_connect.json")
}

func (a *Adapter) loadPersisted() {
	if a.persistPath == "" {
		return
	}
	raw, err := os.ReadFile(a.persistPath)
	if err != nil {
		return
	}
	var p PersistedConnectState
	if err := json.Unmarshal(raw, &p); err != nil {
		return
	}
	a.mu.Lock()
	if p.DeviceID != "" {
		a.deviceID = p.DeviceID
	}
	a.pairedPeerID = p.PairedPeerID
	a.pairedPeerName = p.PairedPeerName
	a.pairedPeerHost = p.PairedPeerHost
	a.pairedPeerPort = p.PairedPeerPort
	a.pairedToken = p.PairedToken
	a.mu.Unlock()
}

func (a *Adapter) savePersisted() {
	if a.persistPath == "" {
		return
	}
	a.mu.RLock()
	p := PersistedConnectState{
		DeviceID:       a.deviceID,
		PairedPeerID:   a.pairedPeerID,
		PairedPeerName: a.pairedPeerName,
		PairedPeerHost: a.pairedPeerHost,
		PairedPeerPort: a.pairedPeerPort,
		PairedToken:    a.pairedToken,
	}
	a.mu.RUnlock()
	if raw, err := json.MarshalIndent(p, "", "  "); err == nil {
		_ = os.WriteFile(a.persistPath, raw, 0o600)
	}
}

func encryptEnvelope(plain []byte, token string) ([]byte, error) {
	sum := sha256.Sum256([]byte(token))
	block, err := aes.NewCipher(sum[:])
	if err != nil {
		return nil, err
	}
	gcm, err := cipher.NewGCM(block)
	if err != nil {
		return nil, err
	}
	iv := make([]byte, gcm.NonceSize())
	if _, err := rand.Read(iv); err != nil {
		return nil, err
	}
	ct := gcm.Seal(nil, iv, plain, nil)
	return json.Marshal(map[string]string{
		"iv": base64.StdEncoding.EncodeToString(iv),
		"ct": base64.StdEncoding.EncodeToString(ct),
	})
}

func decryptEnvelope(raw []byte, token string) ([]byte, error) {
	var env struct {
		IV string `json:"iv"`
		CT string `json:"ct"`
	}
	if err := json.Unmarshal(raw, &env); err != nil || env.IV == "" || env.CT == "" {
		return nil, fmt.Errorf("invalid envelope")
	}
	iv, err := base64.StdEncoding.DecodeString(env.IV)
	if err != nil {
		return nil, err
	}
	ct, err := base64.StdEncoding.DecodeString(env.CT)
	if err != nil {
		return nil, err
	}
	sum := sha256.Sum256([]byte(token))
	block, err := aes.NewCipher(sum[:])
	if err != nil {
		return nil, err
	}
	gcm, err := cipher.NewGCM(block)
	if err != nil {
		return nil, err
	}
	return gcm.Open(nil, iv, ct, nil)
}

func randomHex(nBytes int) string {
	b := make([]byte, nBytes)
	_, _ = rand.Read(b)
	return hex.EncodeToString(b)
}

func randomSixDigit() string {
	n, err := rand.Int(rand.Reader, big.NewInt(900000))
	if err != nil {
		return "000000"
	}
	return fmt.Sprintf("%06d", n.Int64()+100000)
}

func getLocalIPs() []string {
	var ips []string
	ifaces, err := net.Interfaces()
	if err != nil {
		return ips
	}
	for _, iface := range ifaces {
		if iface.Flags&net.FlagUp == 0 || iface.Flags&net.FlagLoopback != 0 {
			continue
		}
		addrs, _ := iface.Addrs()
		for _, a := range addrs {
			if ipnet, ok := a.(*net.IPNet); ok && !ipnet.IP.IsLoopback() {
				if ip4 := ipnet.IP.To4(); ip4 != nil {
					ips = append(ips, ip4.String())
				}
			}
		}
	}
	return ips
}

func (a *Adapter) isAuthorized(r *http.Request) bool {
	a.mu.RLock()
	tok := a.pairedToken
	a.mu.RUnlock()
	if tok == "" {
		return false
	}
	auth := r.Header.Get("Authorization")
	if !strings.HasPrefix(auth, "Bearer ") {
		return false
	}
	provided := strings.TrimPrefix(auth, "Bearer ")
	return len(provided) == len(tok) && subtle.ConstantTimeCompare([]byte(provided), []byte(tok)) == 1
}

func writeJSON(w http.ResponseWriter, code int, v any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(code)
	_ = json.NewEncoder(w).Encode(v)
}

func (a *Adapter) runDiscoveryBroadcast(stop <-chan struct{}) {
	addr, err := net.ResolveUDPAddr("udp4", fmt.Sprintf("255.255.255.255:%d", discoveryPort))
	if err != nil {
		return
	}
	conn, err := net.DialUDP("udp4", nil, addr)
	if err != nil {
		return
	}
	defer conn.Close()
	ticker := time.NewTicker(2500 * time.Millisecond)
	defer ticker.Stop()
	for {
		select {
		case <-stop:
			return
		case <-ticker.C:
			a.mu.RLock()
			msg := map[string]any{
				"type":     serviceType,
				"id":       a.deviceID,
				"name":     a.deviceName,
				"platform": "windows",
				"port":     a.lanPort,
			}
			a.mu.RUnlock()
			payload, _ := json.Marshal(msg)
			_, _ = conn.Write(payload)
		}
	}
}

func (a *Adapter) runDiscoveryListen(stop <-chan struct{}) {
	addr, err := net.ResolveUDPAddr("udp4", fmt.Sprintf(":%d", discoveryPort))
	if err != nil {
		return
	}
	conn, err := net.ListenUDP("udp4", addr)
	if err != nil {
		return
	}
	defer conn.Close()
	buf := make([]byte, 2048)
	for {
		select {
		case <-stop:
			return
		default:
		}
		_ = conn.SetReadDeadline(time.Now().Add(2 * time.Second))
		n, remoteAddr, err := conn.ReadFromUDP(buf)
		if err != nil {
			continue
		}
		var msg struct {
			Type     string `json:"type"`
			ID       string `json:"id"`
			Name     string `json:"name"`
			Platform string `json:"platform"`
			Port     int    `json:"port"`
		}
		if err := json.Unmarshal(buf[:n], &msg); err != nil {
			continue
		}
		if msg.Type != serviceType || msg.ID == "" || msg.Port <= 0 {
			continue
		}
		a.mu.Lock()
		if msg.ID != a.deviceID {
			a.peers[msg.ID] = Peer{
				ID:         msg.ID,
				Name:       msg.Name,
				Platform:   msg.Platform,
				Host:       remoteAddr.IP.String(),
				Port:       msg.Port,
				LastSeenMs: time.Now().UnixMilli(),
			}
		}
		a.mu.Unlock()
	}
}

func (a *Adapter) readLanBody(r *http.Request) ([]byte, error) {
	raw, err := io.ReadAll(io.LimitReader(r.Body, 4*1024*1024))
	if err != nil {
		return nil, err
	}
	if r.Header.Get("X-Snuggle-Enc") == "aes-256-gcm" && len(raw) > 0 {
		a.mu.RLock()
		tok := a.pairedToken
		a.mu.RUnlock()
		return decryptEnvelope(raw, tok)
	}
	return raw, nil
}

func (a *Adapter) writeLanJSON(w http.ResponseWriter, r *http.Request, code int, v any) {
	plain, _ := json.Marshal(v)
	if r.Header.Get("X-Snuggle-Enc") == "aes-256-gcm" {
		a.mu.RLock()
		tok := a.pairedToken
		a.mu.RUnlock()
		if tok != "" {
			if enc, err := encryptEnvelope(plain, tok); err == nil {
				w.Header().Set("Content-Type", "application/json; charset=utf-8")
				w.Header().Set("X-Snuggle-Enc", "aes-256-gcm")
				w.WriteHeader(code)
				_, _ = w.Write(enc)
				return
			}
		}
	}
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(code)
	_, _ = w.Write(plain)
}

func (a *Adapter) postPeerEncrypted(url string, tok string, body []byte, timeout time.Duration) (*http.Response, []byte, error) {
	encBody, err := encryptEnvelope(body, tok)
	useEnc := err == nil
	if !useEnc {
		encBody = body
	}
	req, _ := http.NewRequest(http.MethodPost, url, bytes.NewReader(encBody))
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Authorization", "Bearer "+tok)
	if useEnc {
		req.Header.Set("X-Snuggle-Enc", "aes-256-gcm")
	}
	resp, err := (&http.Client{Timeout: timeout}).Do(req)
	if err != nil {
		return nil, nil, err
	}
	defer resp.Body.Close()
	raw, _ := io.ReadAll(io.LimitReader(resp.Body, 4*1024*1024))
	if resp.Header.Get("X-Snuggle-Enc") == "aes-256-gcm" && len(raw) > 0 {
		if dec, derr := decryptEnvelope(raw, tok); derr == nil {
			raw = dec
		}
	}
	return resp, raw, nil
}

func (a *Adapter) lanHandler() http.Handler {
	mux := http.NewServeMux()
	mux.HandleFunc("/v1/info", func(w http.ResponseWriter, r *http.Request) {
		a.mu.RLock()
		defer a.mu.RUnlock()
		writeJSON(w, 200, map[string]any{
			"service":  serviceType,
			"deviceId": a.deviceID,
			"name":     a.deviceName,
			"platform": "windows",
			"paired":   a.pairedToken != "",
		})
	})

	// User-confirmed expiring 6-digit code pairing
	mux.HandleFunc("/v1/pair/start", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			writeJSON(w, 405, map[string]string{"error": "method not allowed"})
			return
		}
		code := randomSixDigit()
		exp := time.Now().Add(2 * time.Minute).UnixMilli()
		a.mu.Lock()
		a.pairingCode = code
		a.pairingExpMs = exp
		a.mu.Unlock()
		writeJSON(w, 200, map[string]any{"status": "awaiting_confirmation", "expiresAtMs": exp})
	})

	mux.HandleFunc("/v1/pair/verify", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			writeJSON(w, 405, map[string]string{"error": "method not allowed"})
			return
		}
		var req struct {
			PeerID     string `json:"peerId"`
			DeviceID   string `json:"deviceId"`
			PeerName   string `json:"peerName"`
			DeviceName string `json:"deviceName"`
			PeerPort   int    `json:"peerPort"`
			Port       int    `json:"port"`
			Code       string `json:"code"`
		}
		if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
			writeJSON(w, 400, map[string]string{"error": "invalid json"})
			return
		}
		pid := strings.TrimSpace(req.PeerID)
		if pid == "" {
			pid = strings.TrimSpace(req.DeviceID)
		}
		pname := strings.TrimSpace(req.PeerName)
		if pname == "" {
			pname = strings.TrimSpace(req.DeviceName)
		}
		pport := req.PeerPort
		if pport <= 0 {
			pport = req.Port
		}
		host, _, _ := net.SplitHostPort(r.RemoteAddr)
		a.mu.Lock()
		if a.pairingCode == "" || time.Now().UnixMilli() > a.pairingExpMs {
			a.pairingCode = ""
			a.mu.Unlock()
			writeJSON(w, 403, map[string]string{"error": "pairing code expired"})
			return
		}
		if subtle.ConstantTimeCompare([]byte(strings.TrimSpace(req.Code)), []byte(a.pairingCode)) != 1 {
			a.mu.Unlock()
			writeJSON(w, 403, map[string]string{"error": "invalid pairing code"})
			return
		}
		tok := randomHex(32)
		a.pairingCode = ""
		a.pairedToken = tok
		a.pairedPeerID = pid
		a.pairedPeerName = pname
		a.pairedPeerHost = host
		if pport > 0 {
			a.pairedPeerPort = pport
		} else if existing, ok := a.peers[pid]; ok {
			a.pairedPeerPort = existing.Port
		}
		a.mu.Unlock()
		a.savePersisted()
		writeJSON(w, 200, map[string]any{
			"ok":         true,
			"paired":     true,
			"token":      tok,
			"pairToken":  tok,
			"deviceId":   a.deviceID,
			"deviceName": a.deviceName,
			"platform":   "windows",
		})
	})

	mux.HandleFunc("/v1/pair/unpair", func(w http.ResponseWriter, r *http.Request) {
		if !a.isAuthorized(r) {
			writeJSON(w, 401, map[string]string{"error": "unauthorized"})
			return
		}
		a.mu.Lock()
		a.pairedToken = ""
		a.pairedPeerID = ""
		a.pairedPeerName = ""
		a.pairedPeerHost = ""
		a.pairedPeerPort = 0
		a.mu.Unlock()
		a.savePersisted()
		a.writeLanJSON(w, r, 200, map[string]bool{"ok": true, "unpaired": true})
	})

	mux.HandleFunc("/v1/state", func(w http.ResponseWriter, r *http.Request) {
		if !a.isAuthorized(r) {
			writeJSON(w, 401, map[string]string{"error": "unauthorized"})
			return
		}
		a.mu.RLock()
		st := a.localState.normalized()
		a.mu.RUnlock()
		a.writeLanJSON(w, r, 200, st)
	})

	mux.HandleFunc("/v1/handoff", func(w http.ResponseWriter, r *http.Request) {
		if !a.isAuthorized(r) {
			writeJSON(w, 401, map[string]string{"error": "unauthorized"})
			return
		}
		raw, err := a.readLanBody(r)
		if err != nil {
			writeJSON(w, 400, map[string]string{"error": "invalid payload"})
			return
		}
		var st PlaybackStateDTO
		if err := json.Unmarshal(raw, &st); err != nil {
			writeJSON(w, 400, map[string]string{"error": "invalid payload"})
			return
		}
		norm := st.normalized()
		if !norm.Playing && norm.PlayImmediately {
			norm.Playing = true
		}
		a.mu.Lock()
		a.pendingHandoff = &norm
		a.mu.Unlock()
		a.writeLanJSON(w, r, 200, map[string]bool{"accepted": true})
	})

	mux.HandleFunc("/v1/sync", func(w http.ResponseWriter, r *http.Request) {
		if !a.isAuthorized(r) {
			writeJSON(w, 401, map[string]string{"error": "unauthorized"})
			return
		}
		raw, err := a.readLanBody(r)
		if err != nil {
			writeJSON(w, 400, map[string]string{"error": "invalid payload"})
			return
		}
		var payload struct {
			Playlists      []PlaylistDTO `json:"playlists"`
			LocalPlaylists []PlaylistDTO `json:"localPlaylists"`
		}
		if err := json.Unmarshal(raw, &payload); err != nil {
			writeJSON(w, 400, map[string]string{"error": "invalid payload"})
			return
		}
		incoming := append(payload.Playlists, payload.LocalPlaylists...)
		a.mu.Lock()
		merged := mergePlaylists(a.syncedPlaylists, incoming)
		a.syncedPlaylists = merged
		a.mu.Unlock()
		a.writeLanJSON(w, r, 200, map[string]any{"playlists": merged, "localPlaylists": merged})
	})

	return mux
}

func mergePlaylists(a, b []PlaylistDTO) []PlaylistDTO {
	byKey := map[string]PlaylistDTO{}
	order := []string{}
	add := func(pl PlaylistDTO) {
		pl = pl.normalized()
		key := strings.ToLower(strings.TrimSpace(pl.Name))
		if key == "" {
			key = pl.ID
		}
		existing, ok := byKey[key]
		if !ok {
			byKey[key] = pl
			order = append(order, key)
			return
		}
		existing.Tracks = dedupTracks(append(existing.Tracks, pl.Tracks...))
		byKey[key] = existing
	}
	for _, p := range a {
		add(p)
	}
	for _, p := range b {
		add(p)
	}
	out := make([]PlaylistDTO, 0, len(order))
	for _, k := range order {
		out = append(out, byKey[k])
	}
	return out
}

func dedupTracks(tracks []TrackDTO) []TrackDTO {
	seen := map[string]bool{}
	out := make([]TrackDTO, 0, len(tracks))
	for _, t := range tracks {
		t = t.normalized()
		if t.ID == "" || seen[t.ID] {
			continue
		}
		seen[t.ID] = true
		out = append(out, t)
	}
	return out
}

func (a *Adapter) localHandler() http.Handler {
	mux := http.NewServeMux()
	mux.HandleFunc("/local/status", func(w http.ResponseWriter, r *http.Request) {
		a.mu.Lock()
		now := time.Now().UnixMilli()
		peers := make([]Peer, 0, len(a.peers))
		for id, p := range a.peers {
			if now-p.LastSeenMs > 20000 {
				delete(a.peers, id)
				continue
			}
			peers = append(peers, p)
		}
		code := a.pairingCode
		if now > a.pairingExpMs {
			code = ""
			a.pairingCode = ""
		}
		handoff := a.pendingHandoff
		a.pendingHandoff = nil
		resp := map[string]any{
			"deviceId":       a.deviceID,
			"deviceName":     a.deviceName,
			"lanPort":        a.lanPort,
			"ips":            getLocalIPs(),
			"pairingCode":    code,
			"pairingExpMs":   a.pairingExpMs,
			"paired":         a.pairedToken != "",
			"pairedPeerId":   a.pairedPeerID,
			"pairedPeerName": a.pairedPeerName,
			"pairedPeerHost": a.pairedPeerHost,
			"pairedPeerPort": a.pairedPeerPort,
			"peers":          peers,
			"pendingHandoff": handoff,
			"playlists":      a.syncedPlaylists,
		}
		a.mu.Unlock()
		writeJSON(w, 200, resp)
	})

	mux.HandleFunc("/local/pair/generate", func(w http.ResponseWriter, r *http.Request) {
		code := randomSixDigit()
		exp := time.Now().Add(2 * time.Minute).UnixMilli()
		a.mu.Lock()
		a.pairingCode = code
		a.pairingExpMs = exp
		a.mu.Unlock()
		writeJSON(w, 200, map[string]any{"code": code, "expiresAtMs": exp})
	})

	mux.HandleFunc("/local/pair/connect", func(w http.ResponseWriter, r *http.Request) {
		var req struct {
			Host string `json:"host"`
			Port int    `json:"port"`
			Code string `json:"code"`
		}
		if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
			writeJSON(w, 400, map[string]string{"error": "bad request"})
			return
		}
		a.mu.RLock()
		body, _ := json.Marshal(map[string]any{
			"peerId":     a.deviceID,
			"deviceId":   a.deviceID,
			"peerName":   a.deviceName,
			"deviceName": a.deviceName,
			"peerPort":   a.lanPort,
			"port":       a.lanPort,
			"code":       req.Code,
		})
		a.mu.RUnlock()
		client := &http.Client{Timeout: 4 * time.Second}
		resp, err := client.Post(fmt.Sprintf("http://%s:%d/v1/pair/verify", req.Host, req.Port), "application/json", bytes.NewReader(body))
		if err != nil {
			writeJSON(w, 502, map[string]string{"error": err.Error()})
			return
		}
		defer resp.Body.Close()
		raw, _ := io.ReadAll(resp.Body)
		if resp.StatusCode != 200 {
			writeJSON(w, resp.StatusCode, map[string]string{"error": string(raw)})
			return
		}
		var out struct {
			OK         bool   `json:"ok"`
			Paired     bool   `json:"paired"`
			Token      string `json:"token"`
			PairToken  string `json:"pairToken"`
			DeviceID   string `json:"deviceId"`
			DeviceName string `json:"deviceName"`
		}
		if err := json.Unmarshal(raw, &out); err != nil || (!out.Paired && !out.OK) {
			writeJSON(w, 403, map[string]string{"error": "pairing rejected"})
			return
		}
		tok := out.Token
		if tok == "" {
			tok = out.PairToken
		}
		a.mu.Lock()
		a.pairedToken = tok
		a.pairedPeerID = out.DeviceID
		a.pairedPeerName = out.DeviceName
		a.pairedPeerHost = req.Host
		a.pairedPeerPort = req.Port
		a.mu.Unlock()
		a.savePersisted()
		writeJSON(w, 200, map[string]any{"paired": true, "peerId": out.DeviceID, "peerName": out.DeviceName})
	})

	mux.HandleFunc("/local/unpair", func(w http.ResponseWriter, r *http.Request) {
		a.mu.Lock()
		host, port, tok := a.pairedPeerHost, a.pairedPeerPort, a.pairedToken
		a.pairedToken = ""
		a.pairedPeerID = ""
		a.pairedPeerName = ""
		a.pairedPeerHost = ""
		a.pairedPeerPort = 0
		a.mu.Unlock()
		a.savePersisted()
		if tok != "" && host != "" && port > 0 {
			_, _, _ = a.postPeerEncrypted(fmt.Sprintf("http://%s:%d/v1/pair/unpair", host, port), tok, []byte(fmt.Sprintf(`{"deviceId":"%s"}`, a.deviceID)), 2*time.Second)
		}
		writeJSON(w, 200, map[string]bool{"unpaired": true})
	})

	mux.HandleFunc("/local/state", func(w http.ResponseWriter, r *http.Request) {
		var st PlaybackStateDTO
		if err := json.NewDecoder(r.Body).Decode(&st); err == nil {
			a.mu.Lock()
			st.DeviceID = a.deviceID
			st.DeviceName = a.deviceName
			st.Platform = "windows"
			a.localState = st
			a.mu.Unlock()
		}
		writeJSON(w, 200, map[string]bool{"ok": true})
	})

	mux.HandleFunc("/local/handoff", func(w http.ResponseWriter, r *http.Request) {
		var st PlaybackStateDTO
		if err := json.NewDecoder(r.Body).Decode(&st); err != nil {
			writeJSON(w, 400, map[string]string{"error": "bad json"})
			return
		}
		a.mu.RLock()
		host, port, tok := a.pairedPeerHost, a.pairedPeerPort, a.pairedToken
		a.mu.RUnlock()
		if tok == "" || host == "" || port <= 0 {
			writeJSON(w, 409, map[string]string{"error": "no paired device"})
			return
		}
		norm := st.normalized()
		norm.PlayImmediately = norm.Playing
		b, _ := json.Marshal(norm)
		resp, _, err := a.postPeerEncrypted(fmt.Sprintf("http://%s:%d/v1/handoff", host, port), tok, b, 4*time.Second)
		if err != nil {
			writeJSON(w, 502, map[string]string{"error": err.Error()})
			return
		}
		writeJSON(w, resp.StatusCode, map[string]bool{"handedOff": resp.StatusCode == 200})
	})

	mux.HandleFunc("/local/control", func(w http.ResponseWriter, r *http.Request) {
		raw, err := io.ReadAll(io.LimitReader(r.Body, 64*1024))
		if err != nil {
			writeJSON(w, 400, map[string]string{"error": "bad json"})
			return
		}
		a.mu.RLock()
		host, port, tok := a.pairedPeerHost, a.pairedPeerPort, a.pairedToken
		a.mu.RUnlock()
		if tok == "" || host == "" || port <= 0 {
			writeJSON(w, 409, map[string]string{"error": "no paired device"})
			return
		}
		resp, body, err := a.postPeerEncrypted(fmt.Sprintf("http://%s:%d/v1/control", host, port), tok, raw, 3*time.Second)
		if err != nil {
			writeJSON(w, 502, map[string]string{"error": err.Error()})
			return
		}
		w.Header().Set("Content-Type", "application/json; charset=utf-8")
		w.WriteHeader(resp.StatusCode)
		_, _ = w.Write(body)
	})

	mux.HandleFunc("/local/remote_state", func(w http.ResponseWriter, r *http.Request) {
		a.mu.RLock()
		host, port, tok := a.pairedPeerHost, a.pairedPeerPort, a.pairedToken
		a.mu.RUnlock()
		if tok == "" || host == "" || port <= 0 {
			writeJSON(w, 409, map[string]string{"error": "no paired device"})
			return
		}
		req, _ := http.NewRequest(http.MethodGet, fmt.Sprintf("http://%s:%d/v1/state", host, port), nil)
		req.Header.Set("Authorization", "Bearer "+tok)
		resp, err := (&http.Client{Timeout: 3 * time.Second}).Do(req)
		if err != nil {
			writeJSON(w, 502, map[string]string{"error": err.Error()})
			return
		}
		defer resp.Body.Close()
		raw, _ := io.ReadAll(io.LimitReader(resp.Body, 4*1024*1024))
		if resp.Header.Get("X-Snuggle-Enc") == "aes-256-gcm" && len(raw) > 0 {
			if dec, derr := decryptEnvelope(raw, tok); derr == nil {
				raw = dec
			}
		}
		w.Header().Set("Content-Type", "application/json; charset=utf-8")
		w.WriteHeader(resp.StatusCode)
		_, _ = w.Write(raw)
	})

	mux.HandleFunc("/local/sync", func(w http.ResponseWriter, r *http.Request) {
		var payload struct {
			Playlists []PlaylistDTO `json:"playlists"`
		}
		if err := json.NewDecoder(r.Body).Decode(&payload); err != nil {
			writeJSON(w, 400, map[string]string{"error": "bad json"})
			return
		}
		a.mu.Lock()
		a.syncedPlaylists = mergePlaylists(a.syncedPlaylists, payload.Playlists)
		host, port, tok := a.pairedPeerHost, a.pairedPeerPort, a.pairedToken
		merged := a.syncedPlaylists
		a.mu.Unlock()
		if tok == "" || host == "" || port <= 0 {
			writeJSON(w, 200, map[string]any{"playlists": merged, "syncedRemote": false})
			return
		}
		b, _ := json.Marshal(map[string]any{"playlists": merged, "localPlaylists": merged})
		resp, respRaw, err := a.postPeerEncrypted(fmt.Sprintf("http://%s:%d/v1/sync", host, port), tok, b, 5*time.Second)
		if err != nil {
			writeJSON(w, 502, map[string]string{"error": err.Error()})
			return
		}
		var remote struct {
			Playlists      []PlaylistDTO `json:"playlists"`
			LocalPlaylists []PlaylistDTO `json:"localPlaylists"`
		}
		if err := json.Unmarshal(respRaw, &remote); err == nil {
			inc := append(remote.Playlists, remote.LocalPlaylists...)
			a.mu.Lock()
			a.syncedPlaylists = mergePlaylists(a.syncedPlaylists, inc)
			merged = a.syncedPlaylists
			a.mu.Unlock()
		}
		writeJSON(w, 200, map[string]any{"playlists": merged, "syncedRemote": resp.StatusCode == 200})
	})

	return mux
}

func main() {
	lanPort := flag.Int("lan-port", 45680, "LAN HTTP server port")
	ipcPort := flag.Int("ipc-port", 45681, "Local loopback IPC port")
	nameFlag := flag.String("name", "", "Device display name")
	flag.Parse()

	hostName, _ := os.Hostname()
	if *nameFlag != "" {
		hostName = *nameFlag
	}
	if hostName == "" {
		hostName = "Snuggle Desktop"
	}

	lanLn, err := net.Listen("tcp", fmt.Sprintf(":%d", *lanPort))
	if err != nil {
		lanLn, err = net.Listen("tcp", ":0")
		if err != nil {
			log.Fatalf("lan listen failed: %v", err)
		}
	}
	actualLanPort := lanLn.Addr().(*net.TCPAddr).Port

	ipcLn, err := net.Listen("tcp", fmt.Sprintf("127.0.0.1:%d", *ipcPort))
	if err != nil {
		log.Fatalf("ipc listen failed: %v", err)
	}

	adapter := &Adapter{
		persistPath: connectStatePath(),
		deviceID:    "snuggle-" + randomHex(6),
		deviceName:  hostName,
		lanPort:     actualLanPort,
		peers:       map[string]Peer{},
	}
	adapter.loadPersisted()

	stop := make(chan struct{})
	defer close(stop)
	go adapter.runDiscoveryBroadcast(stop)
	go adapter.runDiscoveryListen(stop)
	go func() {
		log.Printf("[SnuggleConnect-Go] LAN listening on :%d (IPC 127.0.0.1:%d)", actualLanPort, *ipcPort)
		_ = http.Serve(lanLn, adapter.lanHandler())
	}()
	_ = http.Serve(ipcLn, adapter.localHandler())
}
