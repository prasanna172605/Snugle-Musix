package com.snuggle.shared.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.snuggle.shared.ui.settings.LocalSettingsPageBottomPadding
import com.snuggle.shared.ui.settings.PlaybackEventLogSection
import com.snuggle.shared.youtube.playback.PlaybackEventLog
import com.snuggle.shared.youtube.playback.previewText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
fun SnugglePlaybackLogsScreen(modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val bottomPadding = LocalSettingsPageBottomPadding.current
    val events by PlaybackEventLog.events.updates.collectAsState(emptyList())
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val formatTimestamp: (Long) -> String = remember {
        { millis ->
            val dt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
            val h = dt.hour.toString().padStart(2, '0')
            val m = dt.minute.toString().padStart(2, '0')
            val s = dt.second.toString().padStart(2, '0')
            "$h:$m:$s"
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(bottom = bottomPadding),
    ) {
        PlaybackEventLogSection(
            formatTimestamp = formatTimestamp,
            onCopy = {
                val text =
                    events.joinToString("\n") {
                        it.previewText(formatTimestamp)
                    }
                clipboard.setText(AnnotatedString(text))
                statusMessage = "Copied playback logs to clipboard"
            },
            onClear = {
                PlaybackEventLog.events.clear()
                statusMessage = "Cleared playback logs"
            },
            statusMessage = statusMessage,
        )
    }
}
