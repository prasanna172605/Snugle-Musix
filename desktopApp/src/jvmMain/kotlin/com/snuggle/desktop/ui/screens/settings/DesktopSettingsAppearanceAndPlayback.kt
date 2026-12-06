@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.snuggle.desktop.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snuggle.desktop.state.DesktopLocaleManager
import com.snuggle.desktop.state.content.HomeState
import com.snuggle.desktop.state.content.LibraryContentState
import com.snuggle.desktop.utils.DesktopFontManager
import com.snuggle.shared.equalizer.EqualizerPreset
import com.snuggle.shared.equalizer.EqualizerProfile
import com.snuggle.shared.equalizer.EqualizerProfiles
import com.snuggle.shared.equalizer.FilterType
import com.snuggle.shared.equalizer.MAX_AUDIO_BOOST_DB
import com.snuggle.shared.equalizer.MIN_AUDIO_PREAMP_DB
import com.snuggle.shared.equalizer.ParametricEqBand
import com.snuggle.shared.settings.BlockedContent
import com.snuggle.shared.settings.FontOption
import com.snuggle.shared.settings.LoudnessLevel
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.settings.SliderStyle
import com.snuggle.shared.settings.ThemeMode
import com.snuggle.shared.settings.ThemePaletteStyle
import com.snuggle.shared.state.GlobalYouTube
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.settings.SnuggleExtensionsScreen
import com.snuggle.shared.ui.theme.parseThemeSeedColor
import com.snuggle.shared.ui.theme.themeColorScheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val DesktopEqFrequencies = doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
private val DesktopEqLabels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

private fun paletteTitleAndBlurb(style: ThemePaletteStyle): Pair<String, String> =
    when (style) {
        ThemePaletteStyle.TONAL_SPOT -> "Tonal Spot" to "Calm, balanced Material tones."
        ThemePaletteStyle.VIBRANT -> "Vibrant" to "Rich, saturated highlights."
        ThemePaletteStyle.EXPRESSIVE -> "Expressive" to "Playful contrasting accents."
        ThemePaletteStyle.RAINBOW -> "Rainbow" to "Crisp neutral base with bright ink."
        ThemePaletteStyle.FRUIT_SALAD -> "Fruit Salad" to "Two playful complementary hues."
        ThemePaletteStyle.MONOCHROME -> "Monochrome" to "Pure grayscale elegance."
        ThemePaletteStyle.NEUTRAL -> "Neutral" to "Whisper-soft muted tints."
        ThemePaletteStyle.CONTENT -> "Content" to "Stays true to the source color."
        ThemePaletteStyle.DYNAMIC -> "Dynamic" to "Adapts contrast cleanly."
    }

@Composable
fun DesktopAppearanceSection(colorScheme: ColorScheme) {
    val settings = Settings.shared
    val scope = rememberCoroutineScope()
    var downloadingFont by remember { mutableStateOf<FontOption?>(null) }
    var fontError by remember { mutableStateOf<String?>(null) }
    val systemDark = isSystemInDarkTheme()
    val previewDark =
        when (settings.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.PURE_BLACK -> true
            ThemeMode.AUTO -> systemDark
        }

    DesktopSettingsCard(
        title = "Appearance",
        icon = SnuggleIcons.Outlined.Palette,
        colorScheme = colorScheme,
    ) {
        // Theme segmented pill (System | Light | Dark) matching settingspage.go L429-436
        DesktopSettingRow(
            title = "Theme",
            subtitle = "Follow the desktop, or stay light or dark.",
            colorScheme = colorScheme,
        ) {
            val modeIdx =
                when (settings.themeMode) {
                    ThemeMode.AUTO -> 0
                    ThemeMode.LIGHT -> 1
                    ThemeMode.DARK, ThemeMode.PURE_BLACK -> 2
                }
            DesktopSegmentedButtons(
                options = listOf("System", "Light", "Dark"),
                selectedIndex = modeIdx,
                colorScheme = colorScheme,
            ) { idx ->
                settings.themeMode =
                    when (idx) {
                        0 -> ThemeMode.AUTO
                        1 -> ThemeMode.LIGHT
                        else -> if (settings.autoPureBlack) ThemeMode.PURE_BLACK else ThemeMode.DARK
                    }
            }
        }

        DesktopToggleRow(
            title = "Pure Black AMOLED Dark Mode",
            subtitle = "Use true #000000 background surfaces when dark theme is active.",
            checked = settings.autoPureBlack || settings.themeMode == ThemeMode.PURE_BLACK,
            colorScheme = colorScheme,
            onCheckedChange = { enabled ->
                settings.autoPureBlack = enabled
                if (enabled && settings.themeMode == ThemeMode.DARK) {
                    settings.themeMode = ThemeMode.PURE_BLACK
                } else if (!enabled && settings.themeMode == ThemeMode.PURE_BLACK) {
                    settings.themeMode = ThemeMode.DARK
                }
            },
        )

        // Colour source segmented pill (Fixed | Artwork | Matugen)
        DesktopSettingRow(
            title = "Colour source",
            colorScheme = colorScheme,
        ) {
            val sourceIdx =
                when {
                    settings.matugenTheme -> 2
                    settings.materialYouEnabled || settings.dynamicTheme -> 1
                    else -> 0
                }
            DesktopSegmentedButtons(
                options = listOf("Fixed", "Artwork", "Matugen"),
                selectedIndex = sourceIdx,
                colorScheme = colorScheme,
            ) { idx ->
                when (idx) {
                    0 -> {
                        settings.materialYouEnabled = false
                        settings.dynamicTheme = false
                        settings.matugenTheme = false
                    }
                    1 -> {
                        settings.materialYouEnabled = true
                        settings.dynamicTheme = true
                        settings.matugenTheme = false
                    }
                    else -> {
                        settings.matugenTheme = true
                        settings.materialYouEnabled = false
                        settings.dynamicTheme = false
                    }
                }
            }
        }

        // Fixed accent swatches (exact 12 morphing swatches + Hue bar from settingspage.go L455-477)
        val isFixedSource = !settings.materialYouEnabled && !settings.dynamicTheme && !settings.matugenTheme
        val activeColor = parseThemeSeedColor(settings.selectedThemeColor)
        if (isFixedSource) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Colour", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
                    Text("Every colour in the app grows from this one.", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DesktopSeedSwatches.forEach { (name, argb) ->
                        val c = Color((0xFF000000L or (argb and 0xFFFFFFL)))
                        val selected = activeColor.toArgb() == c.toArgb()
                        DesktopMorphingSwatch(
                            name = name,
                            argb = argb,
                            selected = selected,
                            colorScheme = colorScheme,
                        ) {
                            settings.materialYouEnabled = false
                            settings.dynamicTheme = false
                            settings.matugenTheme = false
                            settings.selectedThemeColor = argb
                        }
                    }
                }
                var hue by remember(settings.selectedThemeColor) { mutableFloatStateOf(hueFromArgbColor(settings.selectedThemeColor)) }
                DesktopHueSlider(
                    hue = hue,
                    colorScheme = colorScheme,
                ) { newHue ->
                    hue = newHue
                    settings.materialYouEnabled = false
                    settings.dynamicTheme = false
                    settings.matugenTheme = false
                    settings.selectedThemeColor = argbFromHue(newHue)
                }
            }
        }

        // Palette style tiles with live Primary / Secondary / Tertiary dots (settingspage.go L479-491 & 744-781)
        if (!settings.matugenTheme) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Palette", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
                    Text("How boldly the colour is used.", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemePaletteStyle.entries.forEach { style ->
                        val preview = remember(activeColor, previewDark, style) {
                            themeColorScheme(activeColor, previewDark, style)
                        }
                        val (title, blurb) = paletteTitleAndBlurb(style)
                        val selected = settings.themePaletteStyle == style
                        val tileShape = RoundedCornerShape(16.dp)
                        Surface(
                            modifier =
                                Modifier
                                    .width(136.dp)
                                    .clip(tileShape)
                                    .clickable { settings.themePaletteStyle = style },
                            shape = tileShape,
                            color = preview.primaryContainer,
                            border =
                                BorderStroke(
                                    width = 2.5.dp,
                                    color = if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.18f),
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(preview.primary, preview.secondary, preview.tertiary).forEach { dot ->
                                        Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(dot))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (selected) {
                                        Icon(
                                            SnuggleIcons.Filled.Check,
                                            contentDescription = null,
                                            tint = preview.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = preview.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = blurb,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = preview.onPrimaryContainer.copy(alpha = 0.8f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wavy progress bar toggle (settingspage.go L495-502)
        DesktopToggleRow(
            title = "Wavy progress bar",
            subtitle = "Draw the position slider as a wave that moves while music plays. Turn it off for a flat bar.",
            checked = settings.sliderStyle == SliderStyle.WAVY || settings.sliderStyle == SliderStyle.LINEAR_WAVY,
            colorScheme = colorScheme,
            onCheckedChange = { wavy ->
                settings.sliderStyle = if (wavy) SliderStyle.WAVY else SliderStyle.SLIM
            },
        )

        DesktopToggleRow(
            title = "Show codec badge on player",
            subtitle = "Display format and bitrate badge inside the playback view.",
            checked = settings.showCodecOnPlayer,
            colorScheme = colorScheme,
            onCheckedChange = { settings.showCodecOnPlayer = it },
        )

        // Zoom inline stepper (settingspage.go L504-526)
        DesktopSettingRow(
            title = "Zoom",
            subtitle = "Make everything larger or smaller.",
            colorScheme = colorScheme,
        ) {
            val zoom = settings.desktopZoomPercent.coerceIn(75, 150)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = { settings.desktopZoomPercent = (zoom - 5).coerceAtLeast(75) },
                    enabled = zoom > 75,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(SnuggleIcons.Filled.Remove, contentDescription = "Zoom out")
                }
                Text(
                    text = "$zoom%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(64.dp),
                )
                IconButton(
                    onClick = { settings.desktopZoomPercent = (zoom + 5).coerceAtMost(150) },
                    enabled = zoom < 150,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(SnuggleIcons.Filled.Add, contentDescription = "Zoom in")
                }
            }
        }
    }

    DesktopSettingsCard(
        title = "Typography",
        icon = SnuggleIcons.Outlined.Edit,
        colorScheme = colorScheme,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                FontOption.SYSTEM to "System Default",
                FontOption.INTER to "Inter",
                FontOption.GOOGLE_SANS to "Google Sans",
                FontOption.MAPLE_MONO to "Maple Mono",
            ).forEach { (option, label) ->
                val busy = downloadingFont == option
                FilterChip(
                    selected = settings.appFont == option,
                    onClick = {
                        if (option == FontOption.SYSTEM) {
                            settings.appFont = FontOption.SYSTEM
                            return@FilterChip
                        }
                        if (DesktopFontManager.loadFontFamily(option) != null) {
                            settings.appFont = option
                        } else if (!busy) {
                            scope.launch {
                                downloadingFont = option
                                fontError = null
                                val res = DesktopFontManager.download(option)
                                downloadingFont = null
                                res.onSuccess { settings.appFont = option }
                                    .onFailure { fontError = it.message ?: "Failed to download font" }
                            }
                        }
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(label)
                            if (busy) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        }
                    },
                )
            }
        }
        fontError?.let { err ->
            Text(err, style = MaterialTheme.typography.bodySmall, color = colorScheme.error)
        }
    }
}

@Composable
fun DesktopPlaybackSoundSection(
    colorScheme: ColorScheme,
    onOpenFullEqualizer: () -> Unit,
) {
    val settings = Settings.shared
    var feedResetStatus by remember { mutableStateOf<String?>(null) }

    // Playback Card matching settingspage.go L630-650
    DesktopSettingsCard(
        title = "Playback",
        icon = SnuggleIcons.Outlined.MusicNote,
        colorScheme = colorScheme,
    ) {
        DesktopSettingRow(
            title = "Audio quality",
            subtitle = "Choose preferred stream quality for desktop playback.",
            colorScheme = colorScheme,
        ) {
            val idx = listOf("AUTO", "HIGH", "LOW").indexOf(settings.audioQuality).coerceAtLeast(0)
            DesktopSegmentedButtons(
                options = listOf("Auto", "High", "Low"),
                selectedIndex = idx,
                colorScheme = colorScheme,
            ) { picked ->
                settings.audioQuality = listOf("AUTO", "HIGH", "LOW")[picked]
            }
        }
        DesktopToggleRow(
            title = "Play audio as my account",
            subtitle = "Use authenticated session for higher bitrate streams.",
            checked = settings.useLoginForBrowse,
            colorScheme = colorScheme,
            onCheckedChange = { settings.useLoginForBrowse = it },
        )
        DesktopToggleRow(
            title = "Force Opus Audio (itag 251)",
            subtitle = "Prefer WebM/Opus streams for lower latency and faster start.",
            checked = settings.forceOpus,
            colorScheme = colorScheme,
            onCheckedChange = { settings.forceOpus = it },
        )
        DesktopToggleRow(
            title = "Auto-skip unavailable or disliked tracks",
            subtitle = "Advance automatically when a track is blocked or cannot play.",
            checked = settings.autoSkipNextOnError,
            colorScheme = colorScheme,
            onCheckedChange = { settings.autoSkipNextOnError = it },
        )
        DesktopToggleRow(
            title = "Persistent queue",
            subtitle = "Restore your playing queue when reopening Snuggle Musix.",
            checked = settings.persistentQueue,
            colorScheme = colorScheme,
            onCheckedChange = { settings.persistentQueue = it },
        )
        DesktopToggleRow(
            title = "Remember shuffle & repeat",
            checked = settings.rememberShuffleAndRepeat,
            colorScheme = colorScheme,
            onCheckedChange = { settings.rememberShuffleAndRepeat = it },
        )
    }

    // Sound & Equaliser Card matching settingspage.go L570-628
    DesktopSettingsCard(
        title = "Sound",
        icon = SnuggleIcons.Outlined.Equalizer,
        colorScheme = colorScheme,
    ) {
        var eqEnabled by remember { mutableStateOf(settings.equalizerEnabled) }
        var bandGains by remember { mutableStateOf(loadInlineBands()) }
        var preampDb by remember { mutableFloatStateOf(settings.audioBoostDb) }

        DesktopToggleRow(
            title = "Normalize loudness",
            subtitle = "Adjust track gain to keep songs at a more consistent volume (${settings.loudnessLevel.targetLufs.toInt()} LUFS).",
            checked = settings.audioNormalization,
            colorScheme = colorScheme,
            onCheckedChange = { settings.audioNormalization = it },
        )
        var logVolume by remember { mutableStateOf(settings.desktopLogarithmicVolume) }
        DesktopToggleRow(
            title = "Logarithmic volume",
            subtitle = "Give the volume slider finer steps at low volumes.",
            checked = logVolume,
            colorScheme = colorScheme,
            onCheckedChange = {
                logVolume = it
                settings.desktopLogarithmicVolume = it
                com.snuggle.desktop.state.playback.PlayerState.reapplyVolume()
            },
        )
        if (settings.audioNormalization) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LoudnessLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = settings.loudnessLevel == lvl,
                        onClick = { settings.loudnessLevel = lvl },
                        label = { Text(lvl.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    )
                }
            }
        }
        DesktopToggleRow(
            title = "Skip silence",
            subtitle = "Trim quiet intros and pauses between sections.",
            checked = settings.skipSilence,
            colorScheme = colorScheme,
            onCheckedChange = { settings.skipSilence = it },
        )
        DesktopToggleRow(
            title = "Equaliser",
            subtitle = "Shape ten bands of the sound as you adjust them, without restarting the stream.",
            checked = eqEnabled,
            colorScheme = colorScheme,
            onCheckedChange = {
                eqEnabled = it
                settings.equalizerEnabled = it
                EqualizerProfiles.setEnabled(it)
                if (it) saveInlineBands(bandGains, true, preampDb.toDouble())
            },
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EqualizerPreset.entries.forEach { preset ->
                val selected = settings.equalizerActiveProfileId == preset.profileId
                FilledTonalButton(
                    onClick = {
                        eqEnabled = true
                        settings.equalizerEnabled = true
                        EqualizerProfiles.activatePreset(preset, preset.name.lowercase().replaceFirstChar(Char::uppercase))
                        val newGains = FloatArray(10) { idx -> (preset.gains.getOrElse(idx) { 0.0 }.toFloat() * 50f).coerceIn(-600f, 600f) }
                        bandGains = newGains
                        settings.snuggleEqBandGains = newGains.joinToString(",") { it.roundToInt().toString() }
                    },
                    enabled = eqEnabled || !selected,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(preset.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Preamp", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurfaceVariant)
                Text("${((preampDb * 10f).roundToInt() / 10f)} dB", style = MaterialTheme.typography.labelLarge, color = colorScheme.primary)
            }
            Slider(
                value = preampDb,
                onValueChange = { newPre ->
                    preampDb = newPre
                    settings.audioBoostDb = newPre
                    EqualizerProfiles.setPreamp(newPre.toDouble())
                    if (eqEnabled) saveInlineBands(bandGains, true, newPre.toDouble())
                },
                valueRange = MIN_AUDIO_PREAMP_DB.toFloat()..MAX_AUDIO_BOOST_DB.toFloat(),
                enabled = eqEnabled,
            )
        }

        // Vertical 10-band EQ sliders side-by-side matching D:\Snuggle-Musix-Desktop-1.0 settingspage.go soundCard
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            bandGains.forEachIndexed { idx, value ->
                DesktopVerticalEqBandSlider(
                    freqLabel = "${DesktopEqLabels[idx]} Hz",
                    value = value,
                    enabled = eqEnabled,
                    colorScheme = colorScheme,
                    onValueChange = { updated ->
                        val next = bandGains.copyOf()
                        next[idx] = updated.coerceIn(-600f, 600f)
                        bandGains = next
                        saveInlineBands(next, eqEnabled, preampDb.toDouble())
                    },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    val flat = FloatArray(10) { 0f }
                    bandGains = flat
                    preampDb = 0f
                    settings.audioBoostDb = 0f
                    saveInlineBands(flat, eqEnabled, 0.0)
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Reset Flat")
            }
            FilledTonalButton(onClick = onOpenFullEqualizer, shapes = ButtonDefaults.shapes()) {
                Text("Open Full Equalizer & AutoEq")
            }
        }
    }

    // Crossfade Card matching settingspage.go L652-679
    DesktopSettingsCard(
        title = "Crossfade",
        icon = SnuggleIcons.Outlined.Repeat,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            title = "Fade between tracks",
            checked = settings.crossfadeEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.crossfadeEnabled = it },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Duration",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.width(64.dp),
            )
            Slider(
                value = settings.crossfadeDuration.coerceIn(1f, 15f),
                onValueChange = { settings.crossfadeDuration = it.roundToInt().toFloat() },
                valueRange = 1f..15f,
                steps = 13,
                enabled = settings.crossfadeEnabled,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${settings.crossfadeDuration.roundToInt()} s",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier.width(48.dp),
            )
        }
        DesktopToggleRow(
            title = "Gapless crossfade transitions",
            checked = settings.crossfadeGapless,
            enabled = settings.crossfadeEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.crossfadeGapless = it },
        )
    }

    // AI-generated songs & Content Filter Card matching settingspage.go L681-692
    DesktopSettingsCard(
        title = "AI-generated songs & Content",
        icon = SnuggleIcons.Outlined.Language,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            title = "Skip AI-generated songs",
            subtitle = "Skip songs YouTube marks as made with AI. Unlabelled AI music may still play.",
            checked = settings.blockAiSlopArtists,
            colorScheme = colorScheme,
            onCheckedChange = {
                settings.blockAiSlopArtists = it
                BlockedContent.contentFiltersChanged()
            },
        )
        DesktopToggleRow(
            title = "Hide explicit content",
            checked = settings.hideExplicit,
            colorScheme = colorScheme,
            onCheckedChange = {
                settings.hideExplicit = it
                BlockedContent.contentFiltersChanged()
            },
        )
        DesktopToggleRow(
            title = "Hide video songs",
            checked = settings.hideVideoSongs,
            colorScheme = colorScheme,
            onCheckedChange = {
                settings.hideVideoSongs = it
                BlockedContent.contentFiltersChanged()
            },
        )
        DesktopToggleRow(
            title = "SponsorBlock",
            subtitle = "Skip non-music segments on music videos.",
            checked = settings.sponsorBlockEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.sponsorBlockEnabled = it },
        )

        Text("Content Country", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val popularCountries = listOf(GlobalYouTube.SYSTEM, "US", "GB", "IN", "JP", "KR", "DE", "FR", "BR", "CA", "AU")
            popularCountries.forEach { code ->
                val label = if (code == GlobalYouTube.SYSTEM) "System" else code
                FilterChip(
                    selected = settings.contentCountry == code,
                    onClick = {
                        settings.contentCountry = code
                        applyDesktopContentRegion()
                    },
                    label = { Text(label) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FilledTonalButton(
                onClick = {
                    settings.lastHomePageJson = ""
                    settings.visitorData = ""
                    applyDesktopContentRegion()
                    feedResetStatus = "Home feed & recommendations refreshed"
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Reset Feed & Suggestions")
            }
            feedResetStatus?.let { status ->
                Text(status, style = MaterialTheme.typography.bodySmall, color = colorScheme.primary)
            }
        }
    }

    // Audio Extensions Card
    DesktopSettingsCard(
        title = "Ingredients & Add-ons",
        icon = SnuggleIcons.Outlined.Extension,
        colorScheme = colorScheme,
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(420.dp)) {
            SnuggleExtensionsScreen()
        }
    }
}

private fun applyDesktopContentRegion() {
    val locale = DesktopLocaleManager.systemLocale
    GlobalYouTube.applyContentRegion(
        contentCountry = Settings.shared.contentCountry,
        contentLanguage = Settings.shared.contentLanguage,
        systemCountry = locale.country.ifBlank { "US" },
        systemLanguage = locale.toLanguageTag().ifBlank { "en" },
    )
    BlockedContent.contentFiltersChanged()
    HomeState.fetchHomeData()
    LibraryContentState.fetchLibraryData(force = true)
}

private fun loadInlineBands(): FloatArray {
    val raw = Settings.shared.snuggleEqBandGains
    if (raw.isNotBlank()) {
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
        if (parsed.size == 10) return parsed.toFloatArray()
    }
    val active = EqualizerProfiles.activeProfile
    if (active != null && active.bands.size == 10) {
        return FloatArray(10) { idx -> (active.bands[idx].gain.toFloat() * 50f).coerceIn(-600f, 600f) }
    }
    return FloatArray(10) { 0f }
}

private fun saveInlineBands(gains: FloatArray, enabled: Boolean, preampDb: Double) {
    Settings.shared.snuggleEqBandGains = gains.joinToString(",") { it.roundToInt().toString() }
    val bands =
        gains.mapIndexed { idx, value ->
            ParametricEqBand(
                frequency = DesktopEqFrequencies[idx],
                gain = (value / 50.0).coerceIn(-12.0, 12.0),
                q = 1.41,
                filterType = FilterType.PK,
                enabled = true,
            )
        }
    EqualizerProfiles.add(
        EqualizerProfile(
            id = "snuggle_tuning",
            name = "Snuggle Tuning",
            bands = bands,
            preamp = 0.0,
            source = "snuggle",
            outputGainDb = preampDb.coerceIn(MIN_AUDIO_PREAMP_DB, MAX_AUDIO_BOOST_DB),
        ),
        enabled = enabled,
    )
}

@Composable
private fun DesktopVerticalEqBandSlider(
    freqLabel: String,
    value: Float,
    enabled: Boolean,
    colorScheme: ColorScheme,
    onValueChange: (Float) -> Unit,
) {
    val db = ((value / 50f) * 10f).roundToInt() / 10f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(48.dp),
    ) {
        Text(
            text = "${if (db >= 0) "+" else ""}$db",
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            maxLines = 1,
        )
        Box(
            modifier =
                Modifier
                    .width(28.dp)
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectTapGestures { offset ->
                            val frac = (1f - (offset.y / size.height.coerceAtLeast(1).toFloat())).coerceIn(0f, 1f)
                            onValueChange(-600f + frac * 1200f)
                        }
                    }.pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectVerticalDragGestures { change, _ ->
                            change.consume()
                            val frac = (1f - (change.position.y / size.height.coerceAtLeast(1).toFloat())).coerceIn(0f, 1f)
                            onValueChange(-600f + frac * 1200f)
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 6.dp.toPx()
                val centerX = size.width / 2f
                val frac = ((value + 600f) / 1200f).coerceIn(0f, 1f)
                val thumbY = size.height * (1f - frac)
                val midY = size.height / 2f
                val activeColor = if (enabled) colorScheme.primary else colorScheme.outlineVariant
                val trackColor = colorScheme.surfaceContainerHighest
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(centerX - trackW / 2f, 0f),
                    size = Size(trackW, size.height),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
                )
                val top = minOf(midY, thumbY)
                val height = kotlin.math.abs(thumbY - midY).coerceAtLeast(2.dp.toPx())
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(centerX - trackW / 2f, top),
                    size = Size(trackW, height),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
                )
                drawCircle(
                    color = activeColor,
                    radius = 8.dp.toPx(),
                    center = Offset(centerX, thumbY.coerceIn(8.dp.toPx(), size.height - 8.dp.toPx())),
                )
            }
        }
        Text(
            text = freqLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
