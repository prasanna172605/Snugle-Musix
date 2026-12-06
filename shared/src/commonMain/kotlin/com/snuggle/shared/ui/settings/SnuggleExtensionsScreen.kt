package com.snuggle.shared.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.settings.LocalSettingsPageBottomPadding
import com.snuggle.shared.extensions.AddonEndpoint
import com.snuggle.shared.extensions.SnuggleExtensionManager
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun SnuggleExtensionsScreen(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val bottomPadding = LocalSettingsPageBottomPadding.current
    val addons by SnuggleExtensionManager.addonsFlow.collectAsState(initial = SnuggleExtensionManager.getAddons())
    val settings = Settings.shared
    val preferExtensionAudio = settings.preferExtensionAudio
    val preferredAddonId = settings.preferredAudioAddonId

    var showDialog by remember { mutableStateOf(false) }
    var editingAddon by remember { mutableStateOf<AddonEndpoint?>(null) }
    var preferredAddonMenuExpanded by remember { mutableStateOf(false) }
    val connectionStatuses = remember { mutableStateMapOf<String, String>() }
    val checkingIds = remember { mutableStateMapOf<String, Boolean>() }

    val selectedAddon = addons.firstOrNull { it.id == preferredAddonId && it.enabled }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ExtensionGroupCard(title = "Playback Priority") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { settings.preferExtensionAudio = !preferExtensionAudio }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = SnuggleIcons.Outlined.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prefer Extension Audio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Search custom extensions before YouTube Music (3500ms timeout)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = preferExtensionAudio,
                    onCheckedChange = { settings.preferExtensionAudio = it },
                    modifier = Modifier.scale(0.85f),
                )
            }
        }

        if (addons.any { it.enabled }) {
            ExtensionGroupCard(title = "Audio Source") {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { preferredAddonMenuExpanded = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = SnuggleIcons.Outlined.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preferred Extension",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = selectedAddon?.name ?: "Automatic — use the first available extension",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(onClick = { preferredAddonMenuExpanded = true }) {
                            Text(selectedAddon?.name ?: "Automatic")
                        }
                    }

                    DropdownMenu(
                        expanded = preferredAddonMenuExpanded,
                        onDismissRequest = { preferredAddonMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Automatic") },
                            onClick = {
                                settings.preferredAudioAddonId = ""
                                preferredAddonMenuExpanded = false
                            },
                        )
                        addons.filter { it.enabled }.forEach { addon ->
                            DropdownMenuItem(
                                text = { Text(addon.name) },
                                onClick = {
                                    settings.preferredAudioAddonId = addon.id
                                    preferredAddonMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        if (addons.isNotEmpty()) {
            ExtensionGroupCard(title = "Installed Addons") {
                addons.forEachIndexed { index, addon ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )
                    }
                    val statusText = connectionStatuses[addon.id]
                    val isChecking = checkingIds[addon.id] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = SnuggleIcons.Outlined.Extension,
                            contentDescription = null,
                            tint = if (addon.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = addon.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = addon.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (statusText != null) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (statusText.startsWith("OK:")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            IconButton(
                                onClick = {
                                    checkingIds[addon.id] = true
                                    scope.launch {
                                        val res = SnuggleExtensionManager.testConnection(addon.url)
                                        connectionStatuses[addon.id] = res.fold(
                                            onSuccess = { "OK: $it" },
                                            onFailure = { "Failed: ${it.message ?: "unreachable"}" },
                                        )
                                        checkingIds[addon.id] = false
                                    }
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = SnuggleIcons.Outlined.Sensors,
                                    contentDescription = "Test connection",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { editingAddon = addon },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = SnuggleIcons.Outlined.Edit,
                                contentDescription = "Edit",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = addon.enabled,
                            onCheckedChange = { SnuggleExtensionManager.toggleAddon(addon.id, it) },
                            modifier = Modifier.scale(0.8f),
                        )
                        IconButton(
                            onClick = { SnuggleExtensionManager.removeAddon(addon.id) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = SnuggleIcons.Outlined.Delete,
                                contentDescription = "Remove",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        ExtensionGroupCard(title = "Add new") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = SnuggleIcons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Custom Server",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Configure a custom BitChord / lossless addon host",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showDialog) {
        ExtensionServerDialog(
            title = "Add Extension",
            initialName = "",
            initialUrl = "",
            onDismiss = { showDialog = false },
            onConfirm = { name, url ->
                scope.launch {
                    val id = "ext_${Random.nextLong().toString(16)}"
                    SnuggleExtensionManager.addAddon(AddonEndpoint(id = id, name = name, url = url))
                    showDialog = false
                }
            },
        )
    }

    editingAddon?.let { target ->
        ExtensionServerDialog(
            title = "Edit Extension",
            initialName = target.name,
            initialUrl = target.url,
            onDismiss = { editingAddon = null },
            onConfirm = { name, url ->
                SnuggleExtensionManager.updateAddon(target.id, name, url)
                connectionStatuses.remove(target.id)
                editingAddon = null
            },
        )
    }
}

@Composable
private fun ExtensionGroupCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun ExtensionServerDialog(
    title: String,
    initialName: String,
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var url by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Server URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (url.isNotBlank()) onConfirm(name, url) },
                enabled = url.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
