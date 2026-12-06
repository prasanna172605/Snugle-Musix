@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.shared.ui.equalizer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snuggle.shared.equalizer.AutoEqCatalog
import com.snuggle.shared.equalizer.AutoEqModel
import com.snuggle.shared.equalizer.EqualizerProfile
import com.snuggle.shared.equalizer.EqualizerProfiles
import com.snuggle.shared.equalizer.FilterType
import com.snuggle.shared.equalizer.MAX_AUDIO_BOOST_DB
import com.snuggle.shared.equalizer.MIN_AUDIO_PREAMP_DB
import com.snuggle.shared.equalizer.ParametricEqBand
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.components.BasicAlertDialog
import com.snuggle.shared.ui.components.ModalBottomSheet
import com.snuggle.shared.ui.components.rememberModalSheetState
import com.snuggle.shared.ui.icons.SnuggleIcons
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

private val SNUGGLE_EQ_FREQUENCIES =
    doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)

private const val SNUGGLE_ACTIVE_ID = "snuggle_tuning"

private fun loadSavedBandGains(): FloatArray {
    val raw = Settings.shared.snuggleEqBandGains
    if (raw.isNotBlank()) {
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
        if (parsed.size == 10) return parsed.toFloatArray()
    }
    val active = EqualizerProfiles.activeProfile
    if (active != null && active.bands.size == 10) {
        return FloatArray(10) { i -> (active.bands[i].gain.toFloat() * 50f).coerceIn(-600f, 600f) }
    }
    return FloatArray(10) { 0f }
}

private fun persistAndApplyBands(gains: FloatArray, enabled: Boolean, preampDb: Double) {
    Settings.shared.snuggleEqBandGains = gains.joinToString(",") { it.roundToInt().toString() }
    val bands =
        gains.mapIndexed { index, f ->
            ParametricEqBand(
                frequency = SNUGGLE_EQ_FREQUENCIES[index],
                gain = (f / 50.0).coerceIn(-12.0, 12.0),
                q = 1.41,
                filterType = FilterType.PK,
                enabled = true,
            )
        }
    val profile =
        EqualizerProfile(
            id = SNUGGLE_ACTIVE_ID,
            name = "Snuggle Tuning",
            bands = bands,
            preamp = 0.0,
            source = "snuggle",
            outputGainDb = preampDb.coerceIn(MIN_AUDIO_PREAMP_DB, MAX_AUDIO_BOOST_DB),
        )
    EqualizerProfiles.add(profile, enabled = enabled)
}

private fun formatOneDecimal(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val sign = if (tenths < 0) "-" else ""
    val absTenths = abs(tenths)
    return "$sign${absTenths / 10}.${absTenths % 10}"
}

@Composable
fun SnuggleEqScreen(
    rememberProfilePicker: (@Composable (onPicked: (fileName: String, content: String) -> Unit) -> () -> Unit)? = null,
    isAudioProcessingAvailable: Boolean = true,
    initialAutoEqSearch: Boolean = false,
) {
    val settings = Settings.shared
    var enabled by remember { mutableStateOf(settings.equalizerEnabled) }
    var mode by remember { mutableIntStateOf(settings.snuggleEqMode) }
    var bandGains by remember { mutableStateOf(loadSavedBandGains()) }
    var preampDb by remember { mutableFloatStateOf(settings.audioBoostDb) }
    var isDirty by remember { mutableStateOf(false) }
    var showAutoEqSheet by remember { mutableStateOf(initialAutoEqSearch) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var profilesRevision by remember { mutableIntStateOf(0) }

    val customProfiles =
        remember(profilesRevision, EqualizerProfiles.profiles) {
            EqualizerProfiles.profiles.filter {
                it.id != SNUGGLE_ACTIVE_ID && !it.id.startsWith("preset_") && it.bands.size == 10
            }
        }

    fun updateEnabled(newEnabled: Boolean) {
        enabled = newEnabled
        settings.equalizerEnabled = newEnabled
        EqualizerProfiles.setEnabled(newEnabled)
        if (newEnabled) {
            persistAndApplyBands(bandGains, true, preampDb.toDouble())
        }
    }

    fun updateBandGain(index: Int, value: Float) {
        val updated = bandGains.copyOf()
        updated[index] = value.coerceIn(-600f, 600f)
        bandGains = updated
        isDirty = true
        persistAndApplyBands(updated, enabled, preampDb.toDouble())
    }

    fun updateAllBands(gains: FloatArray, fromUser: Boolean) {
        val copy = FloatArray(10) { i -> gains.getOrElse(i) { 0f }.coerceIn(-600f, 600f) }
        bandGains = copy
        isDirty = fromUser
        persistAndApplyBands(copy, enabled, preampDb.toDouble())
    }

    fun updatePreamp(newDb: Float) {
        val clamped = newDb.coerceIn(MIN_AUDIO_PREAMP_DB.toFloat(), MAX_AUDIO_BOOST_DB.toFloat())
        preampDb = clamped
        EqualizerProfiles.setPreamp(clamped.toDouble())
        if (enabled) {
            persistAndApplyBands(bandGains, true, clamped.toDouble())
        }
    }

    val pickFile =
        rememberProfilePicker?.invoke { name, content ->
            runCatching {
                EqualizerProfiles.importText(name, content)
                val imported = EqualizerProfiles.activeProfile
                if (imported != null && imported.bands.isNotEmpty()) {
                    enabled = true
                    settings.equalizerEnabled = true
                    if (imported.bands.size == 10) {
                        bandGains = FloatArray(10) { i -> (imported.bands[i].gain.toFloat() * 50f).coerceIn(-600f, 600f) }
                        settings.snuggleEqBandGains = bandGains.joinToString(",") { it.roundToInt().toString() }
                    }
                    profilesRevision++
                }
            }
        }

    if (showAutoEqSheet) {
        SnuggleAutoEqSheet(
            onDismissRequest = { showAutoEqSheet = false },
            onApplyProfile = { profile ->
                enabled = true
                settings.equalizerEnabled = true
                preampDb = (profile.outputGainDb ?: profile.preamp).toFloat()
                    .coerceIn(MIN_AUDIO_PREAMP_DB.toFloat(), MAX_AUDIO_BOOST_DB.toFloat())
                settings.audioBoostDb = preampDb
                EqualizerProfiles.add(profile, enabled = true)
                if (profile.bands.size == 10) {
                    bandGains = FloatArray(10) { i -> (profile.bands[i].gain.toFloat() * 50f).coerceIn(-600f, 600f) }
                    settings.snuggleEqBandGains = bandGains.joinToString(",") { it.roundToInt().toString() }
                }
                mode = 1
                settings.snuggleEqMode = 1
                isDirty = false
                profilesRevision++
                showAutoEqSheet = false
            },
        )
    }

    if (showSaveDialog) {
        SavePresetDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                val bands =
                    bandGains.mapIndexed { index, f ->
                        ParametricEqBand(
                            frequency = SNUGGLE_EQ_FREQUENCIES[index],
                            gain = (f / 50.0).coerceIn(-12.0, 12.0),
                            q = 1.41,
                            filterType = FilterType.PK,
                            enabled = true,
                        )
                    }
                val saved =
                    EqualizerProfile(
                        id = "custom_${Uuid.random()}",
                        name = name.trim(),
                        bands = bands,
                        source = "custom",
                        outputGainDb = preampDb.toDouble(),
                    )
                EqualizerProfiles.add(saved, enabled = enabled)
                isDirty = false
                profilesRevision++
                showSaveDialog = false
            },
        )
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))

        if (!isAudioProcessingAvailable) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Audio processing is unavailable for the current output stream.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Enable Equalizer Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { updateEnabled(!enabled) },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = SnuggleIcons.Outlined.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Enable Equalizer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Customize audio frequencies and presets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { updateEnabled(it) },
                    thumbContent = {
                        Icon(
                            imageVector = if (enabled) SnuggleIcons.Default.Check else SnuggleIcons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    },
                )
            }
        }

        // AutoEq Profiles Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showAutoEqSheet = true },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = SnuggleIcons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AutoEq Profiles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Find optimal EQ for your headphones",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pickFile != null) {
                    TextButton(onClick = pickFile) {
                        Text("Import")
                    }
                }
            }
        }

        // Simple / Advanced Mode Selector
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            ToggleButton(
                checked = mode == 0,
                onCheckedChange = {
                    mode = 0
                    settings.snuggleEqMode = 0
                },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            ) {
                Text("Simple")
            }
            ToggleButton(
                checked = mode == 1,
                onCheckedChange = {
                    mode = 1
                    settings.snuggleEqMode = 1
                },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            ) {
                Text("Advanced")
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn().togetherWith(fadeOut()).using(SizeTransform(clip = false)) },
            label = "snuggleEqMode",
        ) { currentMode ->
            when (currentMode) {
                0 ->
                    SimpleEqMode(
                        bandGains = bandGains,
                        enabled = enabled,
                        customProfiles = customProfiles,
                        isDirty = isDirty,
                        onBandsChange = { gains, fromUser -> updateAllBands(gains, fromUser) },
                        onSaveClick = { showSaveDialog = true },
                        onDeleteCustomProfiles = { ids ->
                            ids.forEach { EqualizerProfiles.delete(it) }
                            profilesRevision++
                        },
                    )
                else ->
                    AdvancedEqMode(
                        bandGains = bandGains,
                        preampDb = preampDb,
                        enabled = enabled,
                        onBandChange = { band, value -> updateBandGain(band, value) },
                        onPreampChange = { updatePreamp(it) },
                        onReset = {
                            updatePreamp(0f)
                            updateAllBands(FloatArray(10) { 0f }, fromUser = false)
                        },
                    )
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SimpleEqMode(
    bandGains: FloatArray,
    enabled: Boolean,
    customProfiles: List<EqualizerProfile>,
    isDirty: Boolean,
    onBandsChange: (FloatArray, Boolean) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteCustomProfiles: (List<String>) -> Unit,
) {
    var bass by remember { mutableFloatStateOf(0f) }
    var mid by remember { mutableFloatStateOf(0f) }
    var treble by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(bandGains) {
        bass = bandGains[1] / 50f
        mid = (bandGains[4] + bandGains[5]) / 2f / 50f
        treble = bandGains[8] / 50f
    }

    fun applyTriangle() {
        val bv = (bass * 50f).coerceIn(-600f, 600f)
        val mv = (mid * 50f).coerceIn(-600f, 600f)
        val tv = (treble * 50f).coerceIn(-600f, 600f)
        val newGains = FloatArray(10)
        newGains[0] = bv * 1.1f
        newGains[1] = bv * 1.0f
        newGains[2] = bv * 0.7f + mv * 0.3f
        newGains[3] = bv * 0.2f + mv * 0.8f
        newGains[4] = mv * 1.0f
        newGains[5] = mv * 1.0f
        newGains[6] = mv * 0.8f + tv * 0.2f
        newGains[7] = mv * 0.3f + tv * 0.7f
        newGains[8] = tv * 1.0f
        newGains[9] = tv * 1.15f
        onBandsChange(newGains, true)
    }

    val snugglePresets =
        remember {
            listOf(
                "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
                "Snuggle" to floatArrayOf(150f, 100f, 50f, 0f, -20f, 0f, 80f, 150f, 200f, 150f),
                "Acoustic" to floatArrayOf(150f, 150f, 50f, 75f, 100f, 75f, 125f, 175f, 150f, 75f),
                "Bass Boost" to floatArrayOf(500f, 400f, 250f, 100f, 0f, -50f, 0f, 100f, 200f, 300f),
                "Clarity" to floatArrayOf(-100f, -50f, 0f, 50f, 150f, 250f, 300f, 250f, 150f, 100f),
                "Soft Bass" to floatArrayOf(200f, 180f, 140f, 80f, 30f, 20f, 60f, 90f, 110f, 130f),
                "Electronic" to floatArrayOf(350f, 280f, 120f, -50f, -150f, 50f, 180f, 300f, 400f, 500f),
                "Rock" to floatArrayOf(300f, 220f, 150f, 50f, -100f, 120f, 200f, 250f, 320f, 380f),
                "Pop" to floatArrayOf(-150f, 0f, 100f, 180f, 250f, 220f, 150f, 80f, -50f, -120f),
                "Jazz" to floatArrayOf(150f, 100f, 60f, 140f, 200f, 180f, 120f, 180f, 220f, 200f),
                "Voice" to floatArrayOf(-250f, -150f, 0f, 200f, 400f, 380f, 200f, 120f, 0f, -120f),
            )
        }

    val dolbyPresets =
        remember {
            listOf(
                "Dolby Open" to floatArrayOf(150f, 180f, 220f, 180f, 160f, 210f, 250f, 280f, 180f, 80f),
                "Dolby Rich" to floatArrayOf(100f, 160f, 200f, 220f, 280f, 260f, 240f, 200f, 150f, 50f),
                "Dolby Focus" to floatArrayOf(-300f, -50f, 130f, 180f, 220f, 120f, 140f, 100f, -50f, -300f),
            )
        }

    val diracPresets =
        remember {
            listOf(
                "Dirac Music" to floatArrayOf(200f, 140f, 80f, 0f, 30f, 80f, 140f, 200f, 280f, 350f),
                "Dirac Movie" to floatArrayOf(300f, 250f, 150f, 0f, 70f, 120f, 180f, 250f, 320f, 400f),
                "Dirac Game" to floatArrayOf(150f, 250f, 200f, 0f, 80f, 150f, 300f, 450f, 400f, 280f),
            )
        }

    var showManageDialog by remember { mutableStateOf(false) }

    if (showManageDialog) {
        ManagePresetsDialog(
            customProfiles = customProfiles,
            onDismiss = { showManageDialog = false },
            onDeleteSelected = { ids ->
                onDeleteCustomProfiles(ids)
                showManageDialog = false
            },
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularEqControl(
            bass = bass,
            mid = mid,
            treble = treble,
            enabled = enabled,
            onBassChange = {
                bass = it
                applyTriangle()
            },
            onMidChange = {
                mid = it
                applyTriangle()
            },
            onTrebleChange = {
                treble = it
                applyTriangle()
            },
            modifier = Modifier.fillMaxWidth(0.9f).widthIn(max = 340.dp).padding(horizontal = 8.dp).aspectRatio(1f),
        )

        AnimatedVisibility(
            visible = isDirty && enabled,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            OutlinedButton(
                onClick = onSaveClick,
                modifier = Modifier.padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = SnuggleIcons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(text = "Save Preset", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (customProfiles.isNotEmpty()) {
            PresetSection(
                title = "Custom",
                presets = customProfiles.map { it.name to it.bands.map { b -> b.gain.toFloat() * 50f }.toFloatArray() },
                enabled = enabled,
                bandGains = bandGains,
                onSelect = { onBandsChange(it, false) },
                onEditClick = { showManageDialog = true },
            )
        }

        snugglePresets.chunked(4).forEachIndexed { idx, chunk ->
            PresetSection(
                title = if (idx == 0) "Snuggle Presets" else "",
                presets = chunk,
                enabled = enabled,
                bandGains = bandGains,
                onSelect = { onBandsChange(it, false) },
            )
        }

        PresetSection(
            title = "Dolby",
            presets = dolbyPresets,
            enabled = enabled,
            bandGains = bandGains,
            onSelect = { onBandsChange(it, false) },
        )

        PresetSection(
            title = "Dirac",
            presets = diracPresets,
            enabled = enabled,
            bandGains = bandGains,
            onSelect = { onBandsChange(it, false) },
        )
    }
}

@Composable
private fun PresetSection(
    title: String,
    presets: List<Pair<String, FloatArray>>,
    enabled: Boolean,
    bandGains: FloatArray,
    onSelect: (FloatArray) -> Unit,
    onEditClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (title.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                )
                if (onEditClick != null && enabled) {
                    IconButton(onClick = onEditClick, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = SnuggleIcons.Outlined.Edit,
                            contentDescription = "Manage custom presets",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            presets.forEachIndexed { index, (name, bands) ->
                val isSelected =
                    remember(bandGains, bands) {
                        bandGains.size == bands.size && bandGains.zip(bands).all { (g, b) -> abs(g - b) < 10f }
                    }
                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { if (enabled) onSelect(bands) },
                    enabled = enabled,
                    shapes =
                        when {
                            presets.size == 1 || index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            index == presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                    modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdvancedEqMode(
    bandGains: FloatArray,
    preampDb: Float,
    enabled: Boolean,
    onBandChange: (Int, Float) -> Unit,
    onPreampChange: (Float) -> Unit,
    onReset: () -> Unit,
) {
    val bandLabels = remember { arrayOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (band in 0..9) {
                    EqBandSlider(
                        label = bandLabels[band],
                        value = bandGains[band],
                        enabled = enabled,
                        onValueChange = { onBandChange(band, it) },
                    )
                }
            }
        }

        // Preamp / Output Boost control
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Preamp Gain",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "${if (preampDb >= 0f) "+" else ""}${formatOneDecimal(preampDb)} dB",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                }
                Slider(
                    value = preampDb,
                    onValueChange = onPreampChange,
                    valueRange = MIN_AUDIO_PREAMP_DB.toFloat()..MAX_AUDIO_BOOST_DB.toFloat(),
                    enabled = enabled,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            OutlinedButton(onClick = onReset, enabled = enabled) {
                Icon(SnuggleIcons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset Equalizer")
            }
        }
    }
}

@Composable
private fun EqBandSlider(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier.width(56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val db = value / 50f
        Text(
            text = "${if (db >= 0f) "+" else ""}${formatOneDecimal(db)}",
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier.height(200.dp),
            contentAlignment = Alignment.Center,
        ) {
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = -600f..600f,
                enabled = enabled,
                modifier =
                    Modifier
                        .width(200.dp)
                        .layout { measurable, constraints ->
                            val placeable =
                                measurable.measure(
                                    constraints.copy(
                                        minWidth = constraints.minHeight,
                                        maxWidth = constraints.maxHeight,
                                    ),
                                )
                            layout(placeable.height, placeable.width) {
                                placeable.place(
                                    -placeable.width / 2 + placeable.height / 2,
                                    placeable.width / 2 - placeable.height / 2,
                                )
                            }
                        }
                        .graphicsLayer { rotationZ = -90f },
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SavePresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 320.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Save Custom Preset",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = { if (name.isNotBlank()) onSave(name) },
                        enabled = name.isNotBlank(),
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagePresetsDialog(
    customProfiles: List<EqualizerProfile>,
    onDismiss: () -> Unit,
    onDeleteSelected: (List<String>) -> Unit,
) {
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 340.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Manage Custom Presets",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(customProfiles, key = { it.id }) { profile ->
                        val checked = profile.id in selectedIds
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - profile.id else selectedIds + profile.id
                                    }
                                    .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedIds = if (checked) selectedIds - profile.id else selectedIds + profile.id
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(profile.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = { onDeleteSelected(selectedIds.toList()) },
                        enabled = selectedIds.isNotEmpty(),
                    ) {
                        Text("Delete (${selectedIds.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun SnuggleAutoEqSheet(
    onDismissRequest: () -> Unit,
    onApplyProfile: (EqualizerProfile) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var models by remember { mutableStateOf<List<AutoEqModel>>(emptyList()) }
    var loadingIndex by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        loadingIndex = true
        runCatching { AutoEqCatalog.models() }
            .onSuccess {
                models = it
                loadingIndex = false
            }
            .onFailure {
                errorMsg = "Could not load AutoEq catalog"
                loadingIndex = false
            }
    }

    val filteredModels =
        remember(query, models) {
            if (query.isBlank()) models.take(80)
            else models.filter { it.name.contains(query, ignoreCase = true) }.take(80)
        }

    val sheetState = rememberModalSheetState()
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(horizontal = 16.dp),
        ) {
            Text(
                text = "AutoEq Profiles",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search your headphones...") },
                leadingIcon = { Icon(SnuggleIcons.Outlined.Search, contentDescription = null) },
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            when {
                loadingIndex || applying -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                errorMsg != null -> {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                else -> {
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        items(filteredModels, key = { it.name }) { model ->
                            val primaryEntry = model.entries.firstOrNull()
                            ListItem(
                                headlineContent = { Text(model.name) },
                                supportingContent = {
                                    Text(
                                        primaryEntry?.let { "${it.source} • ${it.form}" }.orEmpty(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier =
                                    Modifier.clickable(enabled = primaryEntry != null) {
                                        if (primaryEntry != null) {
                                            applying = true
                                            scope.launch {
                                                runCatching { AutoEqCatalog.load(primaryEntry) }
                                                    .onSuccess { profile -> onApplyProfile(profile) }
                                                    .onFailure {
                                                        applying = false
                                                        errorMsg = "Failed to load ${model.name}"
                                                    }
                                            }
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
