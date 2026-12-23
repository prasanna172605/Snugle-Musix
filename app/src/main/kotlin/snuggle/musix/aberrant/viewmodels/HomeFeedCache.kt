package snuggle.musix.aberrant.viewmodels

import com.music.innertube.models.Album
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.BrowseEndpoint
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem
import com.music.innertube.pages.HomePage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal object HomeFeedCache {
  private const val CACHE_FILE_NAME = "home_feed_cache_v1.json"

  fun load(filesDir: File): HomePage? =
    runCatching {
      val file = File(filesDir, CACHE_FILE_NAME)
      if (!file.exists() || file.length() == 0L) return null
      val root = JSONObject(file.readText())
      val chips =
        root.optJSONArray("chips")?.let { arr ->
          List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            HomePage.Chip(
              title = o.getString("title"),
              endpoint = o.optJSONObject("endpoint")?.toBrowseEndpoint(),
              deselectEndPoint = o.optJSONObject("deselect")?.toBrowseEndpoint(),
            )
          }
        }
      val sectionsArr = root.optJSONArray("sections") ?: return null
      val sections =
        List(sectionsArr.length()) { i ->
          val s = sectionsArr.getJSONObject(i)
          val itemsArr = s.optJSONArray("items") ?: JSONArray()
          val items = buildList {
            for (j in 0 until itemsArr.length()) {
              itemsArr.optJSONObject(j)?.toYTItem()?.let(::add)
            }
          }
          HomePage.Section(
            title = s.getString("title"),
            label = s.optString("label").takeIf { it.isNotEmpty() },
            thumbnail = s.optString("thumbnail").takeIf { it.isNotEmpty() },
            endpoint = s.optJSONObject("endpoint")?.toBrowseEndpoint(),
            items = items,
          )
        }.filter { it.items.isNotEmpty() }
      if (sections.isEmpty()) null
      else HomePage(chips = chips, sections = sections, continuation = null)
    }.getOrNull()

  fun save(filesDir: File, page: HomePage) {
    runCatching {
      if (page.sections.isEmpty()) return
      val root = JSONObject()
      page.chips?.let { chips ->
        val chipsArr = JSONArray()
        chips.forEach { chip ->
          chipsArr.put(
            JSONObject().apply {
              put("title", chip.title)
              chip.endpoint?.let { put("endpoint", it.toJson()) }
              chip.deselectEndPoint?.let { put("deselect", it.toJson()) }
            },
          )
        }
        root.put("chips", chipsArr)
      }
      val sectionsArr = JSONArray()
      page.sections.take(12).forEach { section ->
        if (section.items.isEmpty()) return@forEach
        sectionsArr.put(
          JSONObject().apply {
            put("title", section.title)
            section.label?.let { put("label", it) }
            section.thumbnail?.let { put("thumbnail", it) }
            section.endpoint?.let { put("endpoint", it.toJson()) }
            val itemsArr = JSONArray()
            section.items.take(20).forEach { item ->
              item.toJson()?.let(itemsArr::put)
            }
            put("items", itemsArr)
          },
        )
      }
      root.put("sections", sectionsArr)
      val tmp = File(filesDir, "$CACHE_FILE_NAME.tmp")
      tmp.writeText(root.toString())
      tmp.renameTo(File(filesDir, CACHE_FILE_NAME))
    }
  }

  private fun BrowseEndpoint.toJson() =
    JSONObject().apply {
      put("browseId", browseId)
      params?.let { put("params", it) }
    }

  private fun JSONObject.toBrowseEndpoint() =
    BrowseEndpoint(
      browseId = getString("browseId"),
      params = optString("params").takeIf { it.isNotEmpty() },
    )

  private fun WatchEndpoint.toJson() =
    JSONObject().apply {
      videoId?.let { put("videoId", it) }
      playlistId?.let { put("playlistId", it) }
      params?.let { put("params", it) }
    }

  private fun JSONObject.toWatchEndpoint() =
    WatchEndpoint(
      videoId = optString("videoId").takeIf { it.isNotEmpty() },
      playlistId = optString("playlistId").takeIf { it.isNotEmpty() },
      params = optString("params").takeIf { it.isNotEmpty() },
    )

  private fun YTItem.toJson(): JSONObject? =
    when (this) {
      is SongItem ->
        JSONObject().apply {
          put("type", "song")
          put("id", id)
          put("title", title)
          put("thumbnail", thumbnail)
          put("explicit", explicit)
          duration?.let { put("duration", it) }
          put(
            "artists",
            JSONArray().apply {
              artists.forEach { a ->
                put(JSONObject().apply { put("name", a.name); a.id?.let { put("id", it) } })
              }
            },
          )
          album?.let { al ->
            put("album", JSONObject().apply { put("name", al.name); put("id", al.id) })
          }
          endpoint?.let { put("endpoint", it.toJson()) }
        }
      is AlbumItem ->
        JSONObject().apply {
          put("type", "album")
          put("browseId", browseId)
          put("playlistId", playlistId)
          put("title", title)
          put("thumbnail", thumbnail)
          put("explicit", explicit)
          year?.let { put("year", it) }
          artists?.let { list ->
            put(
              "artists",
              JSONArray().apply {
                list.forEach { a ->
                  put(JSONObject().apply { put("name", a.name); a.id?.let { put("id", it) } })
                }
              },
            )
          }
        }
      is PlaylistItem ->
        JSONObject().apply {
          put("type", "playlist")
          put("id", id)
          put("title", title)
          thumbnail?.let { put("thumbnail", it) }
          songCountText?.let { put("songCountText", it) }
          author?.let { a ->
            put("author", JSONObject().apply { put("name", a.name); a.id?.let { put("id", it) } })
          }
          playEndpoint?.let { put("playEndpoint", it.toJson()) }
          shuffleEndpoint?.let { put("shuffleEndpoint", it.toJson()) }
          radioEndpoint?.let { put("radioEndpoint", it.toJson()) }
        }
      is ArtistItem ->
        JSONObject().apply {
          put("type", "artist")
          put("id", id)
          put("title", title)
          thumbnail?.let { put("thumbnail", it) }
          channelId?.let { put("channelId", it) }
          playEndpoint?.let { put("playEndpoint", it.toJson()) }
          shuffleEndpoint?.let { put("shuffleEndpoint", it.toJson()) }
          radioEndpoint?.let { put("radioEndpoint", it.toJson()) }
        }
    }

  private fun JSONObject.toYTItem(): YTItem? =
    when (optString("type")) {
      "song" -> {
        val artistsArr = optJSONArray("artists") ?: JSONArray()
        val artists =
          List(artistsArr.length()) { i ->
            val a = artistsArr.getJSONObject(i)
            Artist(name = a.getString("name"), id = a.optString("id").takeIf { it.isNotEmpty() })
          }
        val alObj = optJSONObject("album")
        SongItem(
          id = getString("id"),
          title = getString("title"),
          artists = artists,
          album = alObj?.let { Album(name = it.getString("name"), id = it.getString("id")) },
          duration = if (has("duration")) optInt("duration") else null,
          thumbnail = getString("thumbnail"),
          explicit = optBoolean("explicit", false),
          endpoint = optJSONObject("endpoint")?.toWatchEndpoint(),
        )
      }
      "album" -> {
        val artists =
          optJSONArray("artists")?.let { arr ->
            List(arr.length()) { i ->
              val a = arr.getJSONObject(i)
              Artist(name = a.getString("name"), id = a.optString("id").takeIf { it.isNotEmpty() })
            }
          }
        AlbumItem(
          browseId = getString("browseId"),
          playlistId = getString("playlistId"),
          title = getString("title"),
          artists = artists,
          year = if (has("year")) optInt("year") else null,
          thumbnail = getString("thumbnail"),
          explicit = optBoolean("explicit", false),
        )
      }
      "playlist" -> {
        val authorObj = optJSONObject("author")
        PlaylistItem(
          id = getString("id"),
          title = getString("title"),
          author =
            authorObj?.let {
              Artist(name = it.getString("name"), id = it.optString("id").takeIf { s -> s.isNotEmpty() })
            },
          songCountText = optString("songCountText").takeIf { it.isNotEmpty() },
          thumbnail = optString("thumbnail").takeIf { it.isNotEmpty() },
          playEndpoint = optJSONObject("playEndpoint")?.toWatchEndpoint(),
          shuffleEndpoint = optJSONObject("shuffleEndpoint")?.toWatchEndpoint(),
          radioEndpoint = optJSONObject("radioEndpoint")?.toWatchEndpoint(),
        )
      }
      "artist" ->
        ArtistItem(
          id = getString("id"),
          title = getString("title"),
          thumbnail = optString("thumbnail").takeIf { it.isNotEmpty() },
          channelId = optString("channelId").takeIf { it.isNotEmpty() },
          playEndpoint = optJSONObject("playEndpoint")?.toWatchEndpoint(),
          shuffleEndpoint = optJSONObject("shuffleEndpoint")?.toWatchEndpoint(),
          radioEndpoint = optJSONObject("radioEndpoint")?.toWatchEndpoint(),
        )
      else -> null
    }
}
