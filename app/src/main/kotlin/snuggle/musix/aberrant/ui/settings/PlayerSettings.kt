package snuggle.musix.aberrant.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import snuggle.musix.aberrant.BuildConfig
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.AudioNormalizationKey
import snuggle.musix.aberrant.constants.AudioOffload
import snuggle.musix.aberrant.constants.AudioQuality
import snuggle.musix.aberrant.constants.AudioQualityKey
import snuggle.musix.aberrant.constants.AutoDownloadLimitKey
import snuggle.musix.aberrant.constants.AutoDownloadOnLikeKey
import snuggle.musix.aberrant.constants.AutoDownloadOnListenKey
import snuggle.musix.aberrant.constants.AutoLoadMoreKey
import snuggle.musix.aberrant.constants.AutoSkipNextOnErrorKey
import snuggle.musix.aberrant.constants.AutoplayOnAutomotiveConnectKey
import snuggle.musix.aberrant.constants.CrossfadeEnabledKey
import snuggle.musix.aberrant.constants.CrossmixStyleKey
import snuggle.musix.aberrant.playback.smart.CrossmixStyle
import snuggle.musix.aberrant.constants.DisableLoadMoreWhenRepeatAllKey
import snuggle.musix.aberrant.constants.DownloadOnWifiOnlyKey
import snuggle.musix.aberrant.constants.DownloadWithMetadataKey
import snuggle.musix.aberrant.constants.EnableBitPerfectUsbDacKey
import snuggle.musix.aberrant.constants.EnableExportAsMp3Key
import snuggle.musix.aberrant.constants.EnableGoogleCastKey
import snuggle.musix.aberrant.constants.HistoryDuration
import snuggle.musix.aberrant.constants.KeepScreenOn
import snuggle.musix.aberrant.constants.PauseOnMute
import snuggle.musix.aberrant.constants.PersistentQueueKey
import snuggle.musix.aberrant.constants.PersistentShuffleAcrossQueuesKey
import snuggle.musix.aberrant.constants.PreloadLyricsEnabledKey
import snuggle.musix.aberrant.constants.PreloadNextSongEnabledKey
import snuggle.musix.aberrant.constants.PreloadNextSongLimitKey
import snuggle.musix.aberrant.constants.PreventDuplicateTracksInQueueKey
import snuggle.musix.aberrant.constants.RememberShuffleAndRepeatKey
import snuggle.musix.aberrant.constants.ResumeOnBluetoothConnectKey
import snuggle.musix.aberrant.constants.ScreenOffVolumeKeyControlsKey
import snuggle.musix.aberrant.constants.SeekExtraSeconds
import snuggle.musix.aberrant.constants.ShowBestPartKey
import snuggle.musix.aberrant.constants.ShufflePlaylistFirstKey
import snuggle.musix.aberrant.constants.SimilarContent
import snuggle.musix.aberrant.constants.SkipSilenceInstantKey
import snuggle.musix.aberrant.constants.SkipSilenceKey
import snuggle.musix.aberrant.constants.StopMusicOnTaskClearKey
import snuggle.musix.aberrant.constants.UsbDacVolumeModeKey
import snuggle.musix.aberrant.constants.VarispeedKey
import snuggle.musix.aberrant.ui.component.DefaultDialog
import snuggle.musix.aberrant.ui.component.SnuggleSwitch
import snuggle.musix.aberrant.ui.component.EnumDialog
import snuggle.musix.aberrant.ui.component.IconButton
import snuggle.musix.aberrant.ui.component.Material3SettingsGroup
import snuggle.musix.aberrant.ui.component.Material3SettingsItem
import snuggle.musix.aberrant.ui.utils.backToMain
import snuggle.musix.aberrant.utils.rememberEnumPreference
import snuggle.musix.aberrant.utils.rememberPreference
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettings(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val scrollState = androidx.compose.foundation.rememberScrollState()

  val (audioQuality, onAudioQualityChange) =
    rememberEnumPreference(AudioQualityKey, defaultValue = AudioQuality.OPUS)
  val (audioQualityWifi, onAudioQualityWifiChange) =
    rememberEnumPreference(
      snuggle.musix.aberrant.constants.AudioQualityWifiKey,
      defaultValue = AudioQuality.LOSSLESS,
    )
  val (audioQualityCellular, onAudioQualityCellularChange) =
    rememberEnumPreference(
      snuggle.musix.aberrant.constants.AudioQualityCellularKey,
      defaultValue = AudioQuality.MEDIUM,
    )

  val (crossfadeEnabled, _) =
    rememberPreference(CrossfadeEnabledKey, defaultValue = false)
  val (crossmixStyleName, _) =
    rememberPreference(CrossmixStyleKey, defaultValue = CrossmixStyle.AUTO.name)
  val crossmixStyle =
    runCatching { CrossmixStyle.valueOf(crossmixStyleName) }.getOrDefault(CrossmixStyle.AUTO)
  val (persistentQueue, onPersistentQueueChange) =
    rememberPreference(PersistentQueueKey, defaultValue = true)
  val (skipSilence, onSkipSilenceChange) = rememberPreference(SkipSilenceKey, defaultValue = false)
  val (skipSilenceInstant, onSkipSilenceInstantChange) =
    rememberPreference(SkipSilenceInstantKey, defaultValue = false)
  val (varispeed, onVarispeedChange) = rememberPreference(VarispeedKey, defaultValue = false)
  val (audioNormalization, onAudioNormalizationChange) =
    rememberPreference(AudioNormalizationKey, defaultValue = true)
  val (audioLoudnessPreset, onAudioLoudnessPresetChange) =
    rememberEnumPreference(
      snuggle.musix.aberrant.constants.AudioLoudnessPresetKey,
      defaultValue = snuggle.musix.aberrant.constants.AudioLoudnessPreset.NORMAL,
    )
  var showLoudnessPresetDialog by remember { mutableStateOf(false) }

  val (spatialAudio, onSpatialAudioChange) =
    rememberPreference(snuggle.musix.aberrant.constants.SpatialAudioKey, defaultValue = false)

  val (audioOffload, onAudioOffloadChange) =
    rememberPreference(key = AudioOffload, defaultValue = false)

  val (enableBitPerfectUsbDac, onEnableBitPerfectUsbDacChange) =
    rememberPreference(key = EnableBitPerfectUsbDacKey, defaultValue = false)

  val (usbDacVolumeMode, onUsbDacVolumeModeChange) =
    rememberPreference(key = UsbDacVolumeModeKey, defaultValue = "PURE_BIT_PERFECT")

  val (preloadNextSongEnabled, onPreloadNextSongEnabledChange) =
    rememberPreference(key = PreloadNextSongEnabledKey, defaultValue = true)

  val (preloadNextSongLimit, onPreloadNextSongLimitChange) =
    rememberPreference(key = PreloadNextSongLimitKey, defaultValue = 10)

  val (preloadLyricsEnabled, onPreloadLyricsEnabledChange) =
    rememberPreference(key = PreloadLyricsEnabledKey, defaultValue = true)

  val (dataSaverEnabled, onDataSaverEnabledChange) =
    rememberPreference(key = snuggle.musix.aberrant.constants.DataSaverEnabledKey, defaultValue = false)

  val (enableExportAsMp3, onEnableExportAsMp3Change) =
    rememberPreference(key = EnableExportAsMp3Key, defaultValue = false)

  val (showBestPart, onShowBestPartChange) =
    rememberPreference(key = ShowBestPartKey, defaultValue = true)

  val context = androidx.compose.ui.platform.LocalContext.current

  val (enableGoogleCast, onEnableGoogleCastChange) =
    rememberPreference(key = EnableGoogleCastKey, defaultValue = true)

  val (showSeekButtons, onShowSeekButtonsChange) =
    rememberPreference(snuggle.musix.aberrant.constants.ShowSeekButtonsKey, defaultValue = false)

  val (seekExtraSeconds, onSeekExtraSeconds) =
    rememberPreference(SeekExtraSeconds, defaultValue = false)

  val (autoLoadMore, onAutoLoadMoreChange) =
    rememberPreference(AutoLoadMoreKey, defaultValue = true)
  val (disableLoadMoreWhenRepeatAll, onDisableLoadMoreWhenRepeatAllChange) =
    rememberPreference(DisableLoadMoreWhenRepeatAllKey, defaultValue = false)
  val (autoDownloadOnLike, onAutoDownloadOnLikeChange) =
    rememberPreference(AutoDownloadOnLikeKey, defaultValue = false)
  val (autoDownloadOnListen, onAutoDownloadOnListenChange) =
    rememberPreference(AutoDownloadOnListenKey, defaultValue = false)
  val (autoDownloadLimit, onAutoDownloadLimitChange) =
    rememberPreference(AutoDownloadLimitKey, defaultValue = 25)
  val (downloadOnWifiOnly, onDownloadOnWifiOnlyChange) =
    rememberPreference(DownloadOnWifiOnlyKey, defaultValue = false)
  val (downloadWithMetadata, onDownloadWithMetadataChange) =
    rememberPreference(DownloadWithMetadataKey, defaultValue = true)
  val (similarContentEnabled, similarContentEnabledChange) =
    rememberPreference(key = SimilarContent, defaultValue = true)
  val (autoSkipNextOnError, onAutoSkipNextOnErrorChange) =
    rememberPreference(AutoSkipNextOnErrorKey, defaultValue = false)
  val (persistentShuffleAcrossQueues, onPersistentShuffleAcrossQueuesChange) =
    rememberPreference(PersistentShuffleAcrossQueuesKey, defaultValue = false)
  val (rememberShuffleAndRepeat, onRememberShuffleAndRepeatChange) =
    rememberPreference(RememberShuffleAndRepeatKey, defaultValue = true)
  val (shufflePlaylistFirst, onShufflePlaylistFirstChange) =
    rememberPreference(ShufflePlaylistFirstKey, defaultValue = false)
  val (preventDuplicateTracksInQueue, onPreventDuplicateTracksInQueueChange) =
    rememberPreference(PreventDuplicateTracksInQueueKey, defaultValue = false)
  val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) =
    rememberPreference(StopMusicOnTaskClearKey, defaultValue = true)
  val (lanSyncEnabled, onLanSyncEnabledChange) =
    rememberPreference(snuggle.musix.aberrant.constants.LanSyncEnabledKey, defaultValue = true)
  val (pauseOnMute, onPauseOnMuteChange) = rememberPreference(PauseOnMute, defaultValue = false)
  val (screenOffVolumeKeyControls, onScreenOffVolumeKeyControlsChange) =
    rememberPreference(ScreenOffVolumeKeyControlsKey, defaultValue = false)
  val (resumeOnBluetoothConnect, onResumeOnBluetoothConnectChange) =
    rememberPreference(ResumeOnBluetoothConnectKey, defaultValue = false)
  val (autoplayOnAutomotiveConnect, onAutoplayOnAutomotiveConnectChange) =
    rememberPreference(AutoplayOnAutomotiveConnectKey, defaultValue = false)
  val (keepScreenOn, onKeepScreenOnChange) = rememberPreference(KeepScreenOn, defaultValue = false)
  val (historyDuration, onHistoryDurationChange) =
    rememberPreference(HistoryDuration, defaultValue = 1f)

  var showAudioQualityWifiDialog by remember { mutableStateOf(false) }
  var showAudioQualityCellularDialog by remember { mutableStateOf(false) }
  var showDownloadQualityDialog by remember { mutableStateOf(false) }
  var showAutoDownloadLimitDialog by remember { mutableStateOf(false) }
  var showPlaybackEngineDialog by remember { mutableStateOf(false) }

  val (playbackEngine, onPlaybackEngineChange) =
    rememberEnumPreference(
      snuggle.musix.aberrant.constants.PlaybackEngineKey,
      defaultValue = snuggle.musix.aberrant.constants.PlaybackEngine.AUTO,
    )

  val (downloadQuality, onDownloadQualityChange) =
    rememberEnumPreference(
      snuggle.musix.aberrant.constants.DownloadQualityKey,
      defaultValue = snuggle.musix.aberrant.constants.DownloadQuality.YOUTUBE,
    )

  if (showAutoDownloadLimitDialog) {
    EnumDialog(
      onDismiss = { showAutoDownloadLimitDialog = false },
      onSelect = {
        onAutoDownloadLimitChange(it)
        showAutoDownloadLimitDialog = false
      },
      title = stringResource(R.string.auto_download_limit),
      current = autoDownloadLimit,
      values = listOf(10, 25, 50, 100, 0),
      valueText = {
        if (it == 0) stringResource(R.string.auto_download_limit_unlimited)
        else pluralStringResource(R.plurals.auto_download_limit_songs, it, it)
      },
      valueDescription = {
        if (it == 0) stringResource(R.string.auto_download_limit_unlimited_desc)
        else stringResource(R.string.auto_download_limit_finite_desc, it)
      },
    )
  }

  if (showAudioQualityWifiDialog) {
    EnumDialog(
      onDismiss = { showAudioQualityWifiDialog = false },
      onSelect = {
        onAudioQualityWifiChange(it)
        showAudioQualityWifiDialog = false
      },
      title = stringResource(R.string.audio_quality_wifi),
      current = audioQualityWifi,
      values =
        listOf(
          AudioQuality.LOSSLESS,
          AudioQuality.HIGH,
          AudioQuality.MEDIUM,
          AudioQuality.LOW,
        ),
      valueText = { it.label },
      valueDescription = { "${it.detail} (${it.hourly})" },
    )
  }

  if (showAudioQualityCellularDialog) {
    EnumDialog(
      onDismiss = { showAudioQualityCellularDialog = false },
      onSelect = {
        onAudioQualityCellularChange(it)
        showAudioQualityCellularDialog = false
      },
      title = stringResource(R.string.audio_quality_cellular),
      current = audioQualityCellular,
      values =
        listOf(
          AudioQuality.MEDIUM,
          AudioQuality.LOW,
          AudioQuality.HIGH,
          AudioQuality.LOSSLESS,
        ),
      valueText = { it.label },
      valueDescription = { "${it.detail} (${it.hourly})" },
    )
  }

  if (showDownloadQualityDialog) {
    EnumDialog(
      onDismiss = { showDownloadQualityDialog = false },
      onSelect = {
        onDownloadQualityChange(it)
        showDownloadQualityDialog = false
      },
      title = stringResource(R.string.download_quality_title),
      current = downloadQuality,
      values = listOf(snuggle.musix.aberrant.constants.DownloadQuality.YOUTUBE),
      valueText = {
        when (it) {
          snuggle.musix.aberrant.constants.DownloadQuality.YOUTUBE -> "YouTube Music (AAC/Default)"
          else -> ""
        }
      },
    )
  }

  if (showLoudnessPresetDialog) {
    EnumDialog(
      onDismiss = { showLoudnessPresetDialog = false },
      onSelect = {
        onAudioLoudnessPresetChange(it)
        showLoudnessPresetDialog = false
      },
      title = stringResource(R.string.audio_loudness_preset),
      current = audioLoudnessPreset,
      values =
        listOf(
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.QUIET,
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.NORMAL,
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.LOUD,
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.AGGRESSIVE,
        ),
      valueText = {
        when (it) {
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.QUIET ->
            stringResource(R.string.loudness_preset_quiet)
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.NORMAL ->
            stringResource(R.string.loudness_preset_normal)
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.LOUD ->
            stringResource(R.string.loudness_preset_loud)
          snuggle.musix.aberrant.constants.AudioLoudnessPreset.AGGRESSIVE ->
            stringResource(R.string.loudness_preset_aggressive)
        }
      },
    )
  }

  if (showPlaybackEngineDialog) {
    EnumDialog(
      onDismiss = { showPlaybackEngineDialog = false },
      onSelect = {
        onPlaybackEngineChange(it)
        snuggle.musix.aberrant.utils.YTPlayerUtils.playbackEngine = it
        showPlaybackEngineDialog = false
      },
      title = "Playback Engine",
      current = playbackEngine,
      values =
        listOf(
          snuggle.musix.aberrant.constants.PlaybackEngine.POTOKEN,
          snuggle.musix.aberrant.constants.PlaybackEngine.BRAVEPIPE,
          snuggle.musix.aberrant.constants.PlaybackEngine.AUTO,
        ),
      valueText = {
        when (it) {
          snuggle.musix.aberrant.constants.PlaybackEngine.POTOKEN -> "eXtended InnerTube"
          snuggle.musix.aberrant.constants.PlaybackEngine.BRAVEPIPE -> "BravePipe (NewPipe)"
          snuggle.musix.aberrant.constants.PlaybackEngine.AUTO -> "Auto (Try Both)"
        }
      },
      valueDescription = {
        when (it) {
          snuggle.musix.aberrant.constants.PlaybackEngine.POTOKEN ->
            "Uses WebView PoToken + CipherDeobfuscator. Most reliable and future-proof."
          snuggle.musix.aberrant.constants.PlaybackEngine.BRAVEPIPE ->
            "Uses NewPipe extractor for stream resolution. Lightweight but may break with YouTube updates."
          snuggle.musix.aberrant.constants.PlaybackEngine.AUTO ->
            "Tries PoToken first, falls back to BravePipe if it fails."
        }
      },
    )
  }

  Column(
    Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
      )
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
      ),
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = "Data Saver",
      items =
        buildList {
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == "Data Saver Mode (Beta)"),
              icon = painterResource(R.drawable.offline),
              title = { Text("Data Saver Mode (Beta)") },
              description = {
                Text(
                  "Disable lyrics, videos, preloading, background syncs, and force Opus audio to save data.",
                )
              },
              trailingContent = {
                SnuggleSwitch(
                  checked = dataSaverEnabled,
                  onCheckedChange = onDataSaverEnabledChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (dataSaverEnabled) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onDataSaverEnabledChange(!dataSaverEnabled) },
            ),
          )
        },
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = stringResource(R.string.player),
      items =
        buildList {
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.show_seek_buttons)),
              icon = painterResource(R.drawable.fast_forward),
              title = { Text(stringResource(R.string.show_seek_buttons)) },
              description = { Text(stringResource(R.string.show_seek_buttons_desc)) },
              trailingContent = {
                SnuggleSwitch(checked = showSeekButtons, onCheckedChange = onShowSeekButtonsChange)
              },
              onClick = { onShowSeekButtonsChange(!showSeekButtons) },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.audio_quality_wifi)),
              icon = painterResource(R.drawable.wifi_proxy),
              title = { Text(stringResource(R.string.audio_quality_wifi)) },
              description = {
                Text("${audioQualityWifi.label} · ${audioQualityWifi.detail}")
              },
              onClick = { showAudioQualityWifiDialog = true },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.audio_quality_cellular)),
              icon = painterResource(R.drawable.network_node),
              title = { Text(stringResource(R.string.audio_quality_cellular)) },
              description = {
                Text(
                  "${audioQualityCellular.label} · ${audioQualityCellular.detail} (${audioQualityCellular.hourly})",
                )
              },
              onClick = { showAudioQualityCellularDialog = true },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.download_quality_title)),
              icon = painterResource(R.drawable.download),
              title = { Text(stringResource(R.string.download_quality_title)) },
              description = {
                Text(
                  when (downloadQuality) {
                    snuggle.musix.aberrant.constants.DownloadQuality.YOUTUBE ->
                      "YouTube Music (AAC/Default)"
                    else -> "YouTube Music (AAC/Default)"
                  },
                )
              },
              onClick = { showDownloadQualityDialog = true },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == "Download with metadata"),
              icon = painterResource(R.drawable.download),
              title = { Text("Download with metadata") },
              description = { Text("Downloads lyrics when downloading a song") },
              trailingContent = {
                SnuggleSwitch(
                  checked = downloadWithMetadata,
                  onCheckedChange = onDownloadWithMetadataChange,
                  thumbContent = {
                    if (downloadWithMetadata) {
                      Icon(
                        painter = painterResource(id = R.drawable.check),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                      )
                    } else {
                      Icon(
                        painter = painterResource(id = R.drawable.close),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                      )
                    }
                  },
                )
              },
              onClick = { onDownloadWithMetadataChange(!downloadWithMetadata) },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.download_on_wifi_only)),
              icon = painterResource(R.drawable.download),
              title = { Text(stringResource(R.string.download_on_wifi_only)) },
              description = { Text(stringResource(R.string.download_on_wifi_only_desc)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = downloadOnWifiOnly,
                  onCheckedChange = onDownloadOnWifiOnlyChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (downloadOnWifiOnly) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onDownloadOnWifiOnlyChange(!downloadOnWifiOnly) },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = false,
              icon = painterResource(R.drawable.tune),
              title = { Text("Playback Engine") },
              description = {
                Text(
                  when (playbackEngine) {
                    snuggle.musix.aberrant.constants.PlaybackEngine.POTOKEN -> "eXtended InnerTube"
                    snuggle.musix.aberrant.constants.PlaybackEngine.BRAVEPIPE -> "BravePipe (NewPipe)"
                    snuggle.musix.aberrant.constants.PlaybackEngine.AUTO -> "Auto (Try Both)"
                  },
                )
              },
              onClick = { showPlaybackEngineDialog = true },
            ),
          )

          // Crossfade, the Mix and Smart Crossmix: one screen for how songs turn into each other.
          add(
            Material3SettingsItem(
              isHighlighted =
                highlightKey == stringResource(R.string.transitions) ||
                  highlightKey == stringResource(R.string.crossfade) ||
                  highlightKey == stringResource(R.string.automix),
              icon = painterResource(R.drawable.ic_mix_beta),
              title = { Text(stringResource(R.string.transitions)) },
              description = {
                Text(
                  stringResource(
                    if (crossfadeEnabled) R.string.transitions_summary_crossfade_on
                    else R.string.transitions_summary_crossfade_off,
                    if (crossmixStyle == CrossmixStyle.AUTO) stringResource(R.string.transitions_mode_auto)
                    else crossmixStyle.title,
                  )
                )
              },
              onClick = { navController.navigate("settings/player/transitions") },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == "Bit-Perfect USB-DAC"),
              icon = painterResource(R.drawable.volume_up),
              title = { Text("Bit-Perfect USB-DAC Output") },
              description = { Text("Direct UAC1/UAC2 driver bypassing Android OS mixer") },
              trailingContent = {
                SnuggleSwitch(
                  checked = enableBitPerfectUsbDac,
                  onCheckedChange = onEnableBitPerfectUsbDacChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (enableBitPerfectUsbDac) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onEnableBitPerfectUsbDacChange(!enableBitPerfectUsbDac) },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.history_duration)),
              icon = painterResource(R.drawable.history),
              title = { Text(stringResource(R.string.history_duration)) },
              description = {
                Slider(
                  value = historyDuration,
                  onValueChange = { onHistoryDurationChange(it.roundToInt().toFloat()) },
                  valueRange = 1f..100f,
                  steps = 9,
                )
              },
              trailingContent = { Text(text = historyDuration.roundToInt().toString()) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.skip_silence)),
              icon = painterResource(R.drawable.fast_forward),
              title = { Text(stringResource(R.string.skip_silence)) },
              description = { Text(stringResource(R.string.skip_silence_desc)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = skipSilence,
                  onCheckedChange = onSkipSilenceChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (skipSilence) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onSkipSilenceChange(!skipSilence) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.skip_silence_instant)),
              icon = painterResource(R.drawable.skip_next),
              title = { Text(stringResource(R.string.skip_silence_instant)) },
              description = { Text(stringResource(R.string.skip_silence_instant_desc)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = skipSilenceInstant,
                  onCheckedChange = { onSkipSilenceInstantChange(it) },
                  enabled = skipSilence,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (skipSilenceInstant) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { if (skipSilence) onSkipSilenceInstantChange(!skipSilenceInstant) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.audio_normalization)),
              icon = painterResource(R.drawable.volume_up),
              title = { Text(stringResource(R.string.audio_normalization)) },
              description = { Text(stringResource(R.string.audio_normalization_desc)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = audioNormalization,
                  onCheckedChange = onAudioNormalizationChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (audioNormalization) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onAudioNormalizationChange(!audioNormalization) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.varispeed)),
              icon = painterResource(R.drawable.speed),
              title = { Text(stringResource(R.string.varispeed)) },
              description = { Text(stringResource(R.string.varispeed_description)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = varispeed,
                  onCheckedChange = onVarispeedChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(id = if (varispeed) R.drawable.check else R.drawable.close),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onVarispeedChange(!varispeed) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.audio_loudness_preset)),
              icon = painterResource(R.drawable.volume_up),
              title = { Text(stringResource(R.string.audio_loudness_preset)) },
              description = {
                Text(
                  when (audioLoudnessPreset) {
                    snuggle.musix.aberrant.constants.AudioLoudnessPreset.QUIET ->
                      stringResource(R.string.loudness_preset_quiet)
                    snuggle.musix.aberrant.constants.AudioLoudnessPreset.NORMAL ->
                      stringResource(R.string.loudness_preset_normal)
                    snuggle.musix.aberrant.constants.AudioLoudnessPreset.LOUD ->
                      stringResource(R.string.loudness_preset_loud)
                    snuggle.musix.aberrant.constants.AudioLoudnessPreset.AGGRESSIVE ->
                      stringResource(R.string.loudness_preset_aggressive)
                  },
                )
              },
              onClick = { showLoudnessPresetDialog = true },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.spatial_audio)),
              icon = painterResource(R.drawable.spatial_tracking_apple),
              title = { Text(stringResource(R.string.spatial_audio)) },
              description = { Text(stringResource(R.string.spatial_audio_desc)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = spatialAudio,
                  onCheckedChange = onSpatialAudioChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (spatialAudio) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onSpatialAudioChange(!spatialAudio) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.audio_offload)),
              icon = painterResource(R.drawable.discover_tune),
              title = { Text(stringResource(R.string.audio_offload)) },
              description = {
                Text(
                  if (crossfadeEnabled) stringResource(R.string.audio_offload_disabled_by_crossfade)
                  else stringResource(R.string.audio_offload_description),
                )
              },
              trailingContent = {
                SnuggleSwitch(
                  checked = if (crossfadeEnabled) false else audioOffload,
                  onCheckedChange = onAudioOffloadChange,
                  enabled = !crossfadeEnabled,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id =
                            if (!crossfadeEnabled && audioOffload) R.drawable.check
                            else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { if (!crossfadeEnabled) onAudioOffloadChange(!audioOffload) },
            ),
          )

          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == "Preload Next Song"),
              icon = painterResource(R.drawable.skip_next),
              title = { Text("Preload Next Song") },
              description = { Text("Cache the next song for gapless playback") },
              trailingContent = {
                SnuggleSwitch(
                  checked = preloadNextSongEnabled,
                  onCheckedChange = onPreloadNextSongEnabledChange,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (preloadNextSongEnabled) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onPreloadNextSongEnabledChange(!preloadNextSongEnabled) },
            ),
          )

          if (preloadNextSongEnabled) {
            add(
              Material3SettingsItem(
                isHighlighted = (highlightKey == "Preload Limit"),
                icon = painterResource(R.drawable.library_music),
                title = { Text("Preload Limit") },
                description = {
                  Slider(
                    value = preloadNextSongLimit.toFloat(),
                    onValueChange = { onPreloadNextSongLimitChange(it.roundToInt()) },
                    valueRange = 1f..10f,
                    steps = 9,
                  )
                },
                trailingContent = { Text(text = preloadNextSongLimit.toString()) },
              ),
            )

            add(
              Material3SettingsItem(
                isHighlighted = (highlightKey == "Preload Lyrics"),
                icon = painterResource(R.drawable.queue_music),
                title = { Text("Preload Lyrics") },
                description = { Text("Also cache lyrics for the preloaded songs") },
                trailingContent = {
                  SnuggleSwitch(
                    checked = preloadLyricsEnabled,
                    onCheckedChange = onPreloadLyricsEnabledChange,
                    thumbContent = {
                      Icon(
                        painter =
                          painterResource(
                            id = if (preloadLyricsEnabled) R.drawable.check else R.drawable.close,
                          ),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                      )
                    },
                  )
                },
                onClick = { onPreloadLyricsEnabledChange(!preloadLyricsEnabled) },
              ),
            )
          }

          if (BuildConfig.CAST_AVAILABLE) {
            add(
              Material3SettingsItem(
                isHighlighted = (highlightKey == stringResource(R.string.google_cast)),
                icon = painterResource(R.drawable.cast),
                title = { Text(stringResource(R.string.google_cast)) },
                description = { Text(stringResource(R.string.google_cast_description)) },
                trailingContent = {
                  SnuggleSwitch(
                    checked = enableGoogleCast,
                    onCheckedChange = onEnableGoogleCastChange,
                    thumbContent = {
                      Icon(
                        painter =
                          painterResource(
                            id = if (enableGoogleCast) R.drawable.check else R.drawable.close,
                          ),
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                      )
                    },
                  )
                },
                onClick = { onEnableGoogleCastChange(!enableGoogleCast) },
              ),
            )
          }
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.seek_seconds_addup)),
              icon = painterResource(R.drawable.arrow_forward),
              title = { Text(stringResource(R.string.seek_seconds_addup)) },
              description = { Text(stringResource(R.string.seek_seconds_addup_description)) },
              trailingContent = {
                SnuggleSwitch(
                  checked = seekExtraSeconds,
                  onCheckedChange = onSeekExtraSeconds,
                  thumbContent = {
                    Icon(
                      painter =
                        painterResource(
                          id = if (seekExtraSeconds) R.drawable.check else R.drawable.close,
                        ),
                      contentDescription = null,
                      modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                  },
                )
              },
              onClick = { onSeekExtraSeconds(!seekExtraSeconds) },
            ),
          )
          add(
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.echo_equalizer)),
              icon = painterResource(R.drawable.snuggleequlizer),
              title = { Text(stringResource(R.string.echo_equalizer)) },
              description = { Text(stringResource(R.string.echo_equalizer_desc)) },
              onClick = { navController.navigate("settings/equalizer") },
            ),
          )
          add(
            Material3SettingsItem(
              icon = painterResource(R.drawable.ic_audio_lab),
              title = { Text("Audio Lab & Signal Path") },
              description = {
                Text("Progenitor studio reverb, Spatial 8D orbit, and live DSP signal path")
              },
              onClick = { navController.navigate("settings/audio_lab") },
            ),
          )
        },
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = stringResource(R.string.queue),
      items =
        listOf(
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.persistent_queue)),
            icon = painterResource(R.drawable.queue_music),
            title = { Text(stringResource(R.string.persistent_queue)) },
            description = { Text(stringResource(R.string.persistent_queue_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = persistentQueue,
                onCheckedChange = onPersistentQueueChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (persistentQueue) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onPersistentQueueChange(!persistentQueue) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.auto_load_more)),
            icon = painterResource(R.drawable.playlist_add),
            title = { Text(stringResource(R.string.auto_load_more)) },
            description = { Text(stringResource(R.string.auto_load_more_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = autoLoadMore,
                onCheckedChange = onAutoLoadMoreChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (autoLoadMore) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onAutoLoadMoreChange(!autoLoadMore) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.auto_download_on_like)),
            icon = painterResource(R.drawable.download),
            title = { Text(stringResource(R.string.auto_download_on_like)) },
            description = { Text(stringResource(R.string.auto_download_on_like_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = autoDownloadOnLike,
                onCheckedChange = onAutoDownloadOnLikeChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (autoDownloadOnLike) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onAutoDownloadOnLikeChange(!autoDownloadOnLike) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.auto_download_on_listen)),
            icon = painterResource(R.drawable.download),
            title = { Text(stringResource(R.string.auto_download_on_listen)) },
            description = { Text(stringResource(R.string.auto_download_on_listen_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = autoDownloadOnListen,
                onCheckedChange = onAutoDownloadOnListenChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (autoDownloadOnListen) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onAutoDownloadOnListenChange(!autoDownloadOnListen) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.auto_download_limit)),
            icon = painterResource(R.drawable.download),
            title = { Text(stringResource(R.string.auto_download_limit)) },
            description = {
              Text(
                if (autoDownloadLimit == 0) stringResource(R.string.auto_download_limit_unlimited)
                else
                  pluralStringResource(
                    R.plurals.auto_download_limit_songs,
                    autoDownloadLimit,
                    autoDownloadLimit,
                  ),
              )
            },
            onClick = { showAutoDownloadLimitDialog = true },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.enable_similar_content)),
            icon = painterResource(R.drawable.similar),
            title = { Text(stringResource(R.string.enable_similar_content)) },
            description = { Text(stringResource(R.string.similar_content_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = similarContentEnabled,
                onCheckedChange = similarContentEnabledChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (similarContentEnabled) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { similarContentEnabledChange(!similarContentEnabled) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.persistent_shuffle_title)),
            icon = painterResource(R.drawable.shuffle),
            title = { Text(stringResource(R.string.persistent_shuffle_title)) },
            description = { Text(stringResource(R.string.persistent_shuffle_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = persistentShuffleAcrossQueues,
                onCheckedChange = onPersistentShuffleAcrossQueuesChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id =
                          if (persistentShuffleAcrossQueues) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onPersistentShuffleAcrossQueuesChange(!persistentShuffleAcrossQueues) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.remember_shuffle_and_repeat)),
            icon = painterResource(R.drawable.shuffle),
            title = { Text(stringResource(R.string.remember_shuffle_and_repeat)) },
            description = { Text(stringResource(R.string.remember_shuffle_and_repeat_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = rememberShuffleAndRepeat,
                onCheckedChange = onRememberShuffleAndRepeatChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (rememberShuffleAndRepeat) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onRememberShuffleAndRepeatChange(!rememberShuffleAndRepeat) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.shuffle_playlist_first)),
            icon = painterResource(R.drawable.shuffle),
            title = { Text(stringResource(R.string.shuffle_playlist_first)) },
            description = { Text(stringResource(R.string.shuffle_playlist_first_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = shufflePlaylistFirst,
                onCheckedChange = onShufflePlaylistFirstChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (shufflePlaylistFirst) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onShufflePlaylistFirstChange(!shufflePlaylistFirst) },
          ),
          Material3SettingsItem(
            isHighlighted =
              (highlightKey == stringResource(R.string.prevent_duplicate_tracks_in_queue)),
            icon = painterResource(R.drawable.queue_music),
            title = { Text(stringResource(R.string.prevent_duplicate_tracks_in_queue)) },
            description = { Text(stringResource(R.string.prevent_duplicate_tracks_in_queue_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = preventDuplicateTracksInQueue,
                onCheckedChange = onPreventDuplicateTracksInQueueChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id =
                          if (preventDuplicateTracksInQueue) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onPreventDuplicateTracksInQueueChange(!preventDuplicateTracksInQueue) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.auto_skip_next_on_error)),
            icon = painterResource(R.drawable.skip_next),
            title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
            description = { Text(stringResource(R.string.auto_skip_next_on_error_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = autoSkipNextOnError,
                onCheckedChange = onAutoSkipNextOnErrorChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (autoSkipNextOnError) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onAutoSkipNextOnErrorChange(!autoSkipNextOnError) },
          ),
        ),
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
      scrollState = scrollState,
      title = stringResource(R.string.misc),
      items =
        listOf(
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.stop_music_on_task_clear)),
            icon = painterResource(R.drawable.clear_all),
            title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
            description = { Text(stringResource(R.string.stop_music_on_task_clear_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = stopMusicOnTaskClear,
                onCheckedChange = onStopMusicOnTaskClearChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (stopMusicOnTaskClear) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onStopMusicOnTaskClearChange(!stopMusicOnTaskClear) },
          ),
          Material3SettingsItem(
            icon = painterResource(R.drawable.cast_tv),
            title = { Text("Snuggle Connect (LAN Sync)") },
            description = {
              Text(
                "Discover Snuggle Musix Desktop on your Wi-Fi for playback handoff, remote control, and podcast sync",
              )
            },
            trailingContent = {
              SnuggleSwitch(
                checked = lanSyncEnabled,
                onCheckedChange = onLanSyncEnabledChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (lanSyncEnabled) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onLanSyncEnabledChange(!lanSyncEnabled) },
          ),
          Material3SettingsItem(
            isHighlighted =
              (highlightKey == stringResource(R.string.pause_music_when_media_is_muted)),
            icon = painterResource(R.drawable.volume_off_pause),
            title = { Text(stringResource(R.string.pause_music_when_media_is_muted)) },
            description = { Text(stringResource(R.string.pause_music_when_media_is_muted_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = pauseOnMute,
                onCheckedChange = onPauseOnMuteChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(id = if (pauseOnMute) R.drawable.check else R.drawable.close),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onPauseOnMuteChange(!pauseOnMute) },
          ),
          Material3SettingsItem(
            isHighlighted =
              (highlightKey == stringResource(R.string.screen_off_volume_key_controls)),
            icon = painterResource(R.drawable.volume_up),
            title = { Text(stringResource(R.string.screen_off_volume_key_controls)) },
            description = { Text(stringResource(R.string.screen_off_volume_key_controls_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = screenOffVolumeKeyControls,
                onCheckedChange = onScreenOffVolumeKeyControlsChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (screenOffVolumeKeyControls) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onScreenOffVolumeKeyControlsChange(!screenOffVolumeKeyControls) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.resume_on_bluetooth_connect)),
            icon = painterResource(R.drawable.bluetooth),
            title = { Text(stringResource(R.string.resume_on_bluetooth_connect)) },
            description = { Text(stringResource(R.string.resume_on_bluetooth_connect_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = resumeOnBluetoothConnect,
                onCheckedChange = onResumeOnBluetoothConnectChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (resumeOnBluetoothConnect) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onResumeOnBluetoothConnectChange(!resumeOnBluetoothConnect) },
          ),
          Material3SettingsItem(
            isHighlighted =
              (highlightKey == stringResource(R.string.autoplay_on_automotive_connect)),
            icon = painterResource(R.drawable.auto_play),
            title = { Text(stringResource(R.string.autoplay_on_automotive_connect)) },
            description = { Text(stringResource(R.string.autoplay_on_automotive_connect_desc)) },
            trailingContent = {
              SnuggleSwitch(
                checked = autoplayOnAutomotiveConnect,
                onCheckedChange = onAutoplayOnAutomotiveConnectChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id =
                          if (autoplayOnAutomotiveConnect) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onAutoplayOnAutomotiveConnectChange(!autoplayOnAutomotiveConnect) },
          ),
          Material3SettingsItem(
            isHighlighted =
              (highlightKey == stringResource(R.string.keep_screen_on_when_player_is_expanded)),
            icon = painterResource(R.drawable.screenshot),
            title = { Text(stringResource(R.string.keep_screen_on_when_player_is_expanded)) },
            description = {
              Text(stringResource(R.string.keep_screen_on_when_player_is_expanded_desc))
            },
            trailingContent = {
              SnuggleSwitch(
                checked = keepScreenOn,
                onCheckedChange = onKeepScreenOnChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (keepScreenOn) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onKeepScreenOnChange(!keepScreenOn) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.export_desc)),
            icon = painterResource(R.drawable.file_export),
            title = { Text(stringResource(R.string.export_desc)) },
            description = { Text("Show 'Export as MP3' in menus") },
            trailingContent = {
              SnuggleSwitch(
                checked = enableExportAsMp3,
                onCheckedChange = onEnableExportAsMp3Change,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (enableExportAsMp3) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onEnableExportAsMp3Change(!enableExportAsMp3) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.show_best_part)),
            icon = painterResource(R.drawable.music_note),
            title = { Text(stringResource(R.string.show_best_part)) },
            description = { Text(stringResource(R.string.show_best_part_subtitle)) },
            trailingContent = {
              SnuggleSwitch(
                checked = showBestPart,
                onCheckedChange = onShowBestPartChange,
                thumbContent = {
                  Icon(
                    painter =
                      painterResource(
                        id = if (showBestPart) R.drawable.check else R.drawable.close,
                      ),
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                  )
                },
              )
            },
            onClick = { onShowBestPartChange(!showBestPart) },
          ),
        ),
    )
    Spacer(modifier = Modifier.height(16.dp))

    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }

  TopAppBar(
    title = { Text(stringResource(R.string.player_and_audio)) },
    navigationIcon = {
      IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
      }
    },
  )
}
