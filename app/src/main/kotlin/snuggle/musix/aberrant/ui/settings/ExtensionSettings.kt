package snuggle.musix.aberrant.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import snuggle.musix.aberrant.extensions.AddonEndpoint
import snuggle.musix.aberrant.extensions.ExtensionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.PreferExtensionAudioKey
import snuggle.musix.aberrant.constants.PreferredAudioAddonIdKey
import snuggle.musix.aberrant.ui.component.SnuggleSwitch
import snuggle.musix.aberrant.ui.component.Material3SettingsGroup
import snuggle.musix.aberrant.ui.component.Material3SettingsItem
import snuggle.musix.aberrant.ui.utils.backToMain
import snuggle.musix.aberrant.utils.rememberPreference
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ExtensionSettingsViewModel
@Inject
constructor(
  private val extensionManager: ExtensionManager,
) : ViewModel() {
  private val _addons = MutableStateFlow<List<AddonEndpoint>>(emptyList())
  val addons: StateFlow<List<AddonEndpoint>> = _addons

  init {
    loadAddons()
  }

  private fun loadAddons() {
    viewModelScope.launch {
      _addons.value = extensionManager.getAddons()
    }
  }

  fun addAddon(name: String, url: String) {
    viewModelScope.launch {
      extensionManager.addAddon(AddonEndpoint(UUID.randomUUID().toString(), name, url))
      loadAddons()
    }
  }

  fun toggleAddon(id: String, enabled: Boolean) {
    viewModelScope.launch {
      extensionManager.toggleAddon(id, enabled)
      loadAddons()
    }
  }

  fun removeAddon(id: String) {
    viewModelScope.launch {
      extensionManager.removeAddon(id)
      loadAddons()
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionSettingsScreen(
  navController: NavController? = null,
  scrollBehavior: TopAppBarScrollBehavior? = null,
  viewModel: ExtensionSettingsViewModel = hiltViewModel(),
) {
  val addons by viewModel.addons.collectAsState()
  var showDialog by remember { mutableStateOf(false) }
  var extensionNamePreset by remember { mutableStateOf("") }
  val (preferExtensionAudio, onPreferExtensionAudioChange) =
    rememberPreference(key = PreferExtensionAudioKey, defaultValue = true)
  val (preferredAddonId, onPreferredAddonIdChange) =
    rememberPreference(key = PreferredAudioAddonIdKey, defaultValue = "")
  var preferredAddonMenuExpanded by remember { mutableStateOf(false) }
  val selectedAddon = addons.firstOrNull { it.id == preferredAddonId && it.enabled }
  val scrollState = rememberScrollState()

  Column(
    Modifier.windowInsetsPadding(
        snuggle.musix.aberrant.LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
      )
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(
      Modifier.windowInsetsPadding(
        snuggle.musix.aberrant.LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
      ),
    )
    Spacer(Modifier.height(16.dp))

    val uriHandler = LocalUriHandler.current

    Material3SettingsGroup(
      title = "Playback Priority",
      items =
        listOf(
          Material3SettingsItem(
            title = { Text("Prefer Extension Audio") },
            description = { Text("Search extensions before YouTube Music") },
            icon = painterResource(R.drawable.extension),
            trailingContent = {
              SnuggleSwitch(
                checked = preferExtensionAudio,
                onCheckedChange = onPreferExtensionAudioChange,
                modifier = Modifier.scale(0.8f),
              )
            },
            onClick = { onPreferExtensionAudioChange(!preferExtensionAudio) },
          ),
          Material3SettingsItem(
            title = { Text("High Quality (320 kbps AAC)") },
            description = { Text("Add your authorized AAC audio server") },
            icon = painterResource(R.drawable.ic_hq),
            onClick = {
              extensionNamePreset = "320 kbps AAC"
              showDialog = true
            },
          ),
          Material3SettingsItem(
            title = { Text("Lossless (FLAC)") },
            description = { Text("Add your authorized lossless audio server") },
            icon = painterResource(R.drawable.ic_hq),
            onClick = {
              extensionNamePreset = "Lossless FLAC"
              showDialog = true
            },
          ),
        ),
    )

    Spacer(Modifier.height(16.dp))

    if (addons.any { it.enabled }) {
      Material3SettingsGroup(
        title = "Audio Source",
        items =
          listOf(
            Material3SettingsItem(
              title = { Text("Preferred Extension") },
              description = {
                Text(
                  selectedAddon?.name ?: "Automatic — use the first available extension",
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              },
              icon = painterResource(R.drawable.extension),
              trailingContent = {
                Box {
                  TextButton(onClick = { preferredAddonMenuExpanded = true }) {
                    Text(selectedAddon?.name ?: "Automatic")
                  }
                  DropdownMenu(
                    expanded = preferredAddonMenuExpanded,
                    onDismissRequest = { preferredAddonMenuExpanded = false },
                  ) {
                    DropdownMenuItem(
                      text = { Text("Automatic") },
                      onClick = {
                        onPreferredAddonIdChange("")
                        preferredAddonMenuExpanded = false
                      },
                    )
                    addons
                      .filter { it.enabled }
                      .forEach { addon ->
                        DropdownMenuItem(
                          text = { Text(addon.name) },
                          onClick = {
                            onPreferredAddonIdChange(addon.id)
                            preferredAddonMenuExpanded = false
                          },
                        )
                      }
                  }
                }
              },
              onClick = { preferredAddonMenuExpanded = true },
            ),
          ),
      )
      Spacer(Modifier.height(16.dp))
    }

    if (addons.isNotEmpty()) {
      Material3SettingsGroup(
        title = "Installed Addons",
        items =
          addons.map { addon ->
            Material3SettingsItem(
              title = {
                Text(
                  addon.name,
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              },
              description = {
                Text(
                  addon.url,
                  maxLines = 1,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
              },
              customIcon = {
                coil3.compose.SubcomposeAsyncImage(
                  model = "${addon.url.removeSuffix("/")}/favicon.ico",
                  contentDescription = null,
                  modifier = Modifier.size(24.dp),
                  loading = {
                    Icon(
                      painter =
                        androidx.compose.ui.res.painterResource(
                          snuggle.musix.aberrant.R.drawable.extension,
                        ),
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  error = {
                    Icon(
                      painter =
                        androidx.compose.ui.res.painterResource(
                          snuggle.musix.aberrant.R.drawable.extension,
                        ),
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                )
              },
              trailingContent = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  SnuggleSwitch(
                    checked = addon.enabled,
                    onCheckedChange = { viewModel.toggleAddon(addon.id, it) },
                    modifier = Modifier.scale(0.8f),
                  )
                  androidx.compose.material3.IconButton(
                    onClick = { viewModel.removeAddon(addon.id) },
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(
                      painterResource(R.drawable.delete),
                      contentDescription = "Remove",
                      modifier = Modifier.size(20.dp),
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              },
              onClick = {},
            )
          },
      )

      Spacer(Modifier.height(16.dp))
    }

    Material3SettingsGroup(
      title = "Add new",
      items =
        listOf(
          Material3SettingsItem(
            title = { Text("Add Custom Server") },
            description = { Text("Configure an authorized custom addon host") },
            icon = painterResource(R.drawable.add),
            onClick = {
              extensionNamePreset = ""
              showDialog = true
            },
          ),
        ),
    )

    Spacer(Modifier.height(32.dp))

    if (showDialog) {
      var name by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(extensionNamePreset)) }
      var url by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue("")) }

      snuggle.musix.aberrant.ui.component.TextFieldDialog(
        title = { Text("Add Extension") },
        textFields = listOf("Name" to name, "Server URL" to url),
        onTextFieldsChange = { index, value ->
          if (index == 0) name = value
          if (index == 1) url = value
        },
        onDismiss = { showDialog = false },
        onDoneMultiple = { inputs ->
          val finalName = inputs.getOrNull(0)?.trim() ?: ""
          val finalUrl = inputs.getOrNull(1)?.trim() ?: ""
          if (finalUrl.isNotBlank()) {
            viewModel.addAddon(finalName, finalUrl)
            showDialog = false
          }
        },
      )
    }
  }
  TopAppBar(
    title = { Text("Extension Sources") },
    navigationIcon = {
      if (navController != null) {
        snuggle.musix.aberrant.ui.component.IconButton(
          onClick = { navController.navigateUp() },
          onLongClick = navController::backToMain,
        ) {
          Icon(
            painterResource(snuggle.musix.aberrant.R.drawable.arrow_back),
            contentDescription = null,
          )
        }
      }
    },
    scrollBehavior = scrollBehavior,
  )
}
