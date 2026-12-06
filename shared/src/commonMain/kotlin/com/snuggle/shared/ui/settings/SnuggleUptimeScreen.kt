package com.snuggle.shared.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snuggle.shared.state.GlobalInnerTube
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.settings.LocalSettingsPageBottomPadding
import io.ktor.client.request.head
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.time.Clock

data class SnuggleServiceStatus(
    val name: String,
    val url: String,
    val fallbackUrls: List<String> = emptyList(),
    val status: Status = Status.CHECKING,
    val latencyMs: Long? = null,
) {
    enum class Status { ONLINE, OFFLINE, CHECKING }
}

@Composable
fun SnuggleUptimeScreen(modifier: Modifier = Modifier) {
    val bottomPadding = LocalSettingsPageBottomPadding.current
    val services =
        remember {
            mutableStateListOf(
                SnuggleServiceStatus("YouTube Music", "https://music.youtube.com"),
                SnuggleServiceStatus("Snuggle Find (Shazam)", "https://amp.shazam.com"),
                SnuggleServiceStatus("JioSaavn Artwork", "https://www.jiosaavn.com"),
                SnuggleServiceStatus("Tidal Canvas", "https://api.tidal.com/v1/"),
                SnuggleServiceStatus("LRCLib", "https://lrclib.net"),
                SnuggleServiceStatus("BetterLyrics", "https://lyrics-api.boidu.dev"),
                SnuggleServiceStatus("Unison", "https://unison.boidu.dev"),
                SnuggleServiceStatus("Paxsenix", "https://lyrics.paxsenix.org"),
                SnuggleServiceStatus("KuGou", "https://lyrics.kugou.com"),
                SnuggleServiceStatus(
                    "YouLyPlus",
                    "https://lyricsplus.prjktla.my.id",
                    fallbackUrls = listOf("https://lyricsplus.atomix.one", "https://lyricsplus.binimum.org"),
                ),
                SnuggleServiceStatus("SimpMusic", "https://api-lyrics.simpmusic.org"),
                SnuggleServiceStatus("Apple Music API", "https://amp-api.music.apple.com"),
            )
        }

    LaunchedEffect(Unit) {
        while (isActive) {
            for (index in services.indices) {
                val item = services[index]
                services[index] = item.copy(status = SnuggleServiceStatus.Status.CHECKING, latencyMs = null)
                var latency: Long? = null
                val ok =
                    withContext(Dispatchers.Default) {
                        val urls = listOf(item.url) + item.fallbackUrls
                        urls.any { target ->
                            runCatching {
                                val start = Clock.System.now().toEpochMilliseconds()
                                val response = GlobalInnerTube.client.head(target)
                                val elapsed = Clock.System.now().toEpochMilliseconds() - start
                                if (response.status.value in 200..405) {
                                    latency = elapsed
                                    true
                                } else {
                                    false
                                }
                            }.getOrDefault(false)
                        }
                    }
                services[index] =
                    item.copy(
                        status = if (ok) SnuggleServiceStatus.Status.ONLINE else SnuggleServiceStatus.Status.OFFLINE,
                        latencyMs = latency,
                    )
            }
            delay(30_000L)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(services, key = { it.name }) { service ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(service.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = service.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedContent(
                        targetState = service.status,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                    ) { st ->
                        when (st) {
                            SnuggleServiceStatus.Status.CHECKING -> {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            }
                            SnuggleServiceStatus.Status.ONLINE -> {
                                Surface(
                                    color = Color(0xFF1B5E20).copy(alpha = 0.2f),
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            SnuggleIcons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF4CAF50),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = service.latencyMs?.let { "${it}ms" } ?: "Online",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF4CAF50),
                                        )
                                    }
                                }
                            }
                            SnuggleServiceStatus.Status.OFFLINE -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
