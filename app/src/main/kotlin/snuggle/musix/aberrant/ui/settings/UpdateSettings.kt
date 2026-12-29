package snuggle.musix.aberrant.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import snuggle.musix.aberrant.BuildConfig
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.snugglemusix.component.UpdateInfoDialog
import snuggle.musix.aberrant.snugglemusix.updater.SnuggleReleasePolicy
import snuggle.musix.aberrant.snugglemusix.updater.WhatsNewDialog
import snuggle.musix.aberrant.snugglemusix.updater.WhatsNewInfo
import snuggle.musix.aberrant.snugglemusix.updater.checkForUpdate
import snuggle.musix.aberrant.snugglemusix.updater.saveUpdateAvailableState
import snuggle.musix.aberrant.snugglemusix.updater.openTimedStream
import snuggle.musix.aberrant.snugglemusix.updater.autoClearOldApks
import snuggle.musix.aberrant.snugglemusix.updater.getAutoUpdateCheckSetting
import snuggle.musix.aberrant.snugglemusix.updater.getBetaUpdatesSetting
import snuggle.musix.aberrant.snugglemusix.updater.getDownloadedApkCount
import snuggle.musix.aberrant.snugglemusix.updater.getUpdateAvailableState
import snuggle.musix.aberrant.snugglemusix.updater.getUpdateNotificationsSetting
import snuggle.musix.aberrant.ui.component.IconButton
import snuggle.musix.aberrant.ui.component.Material3SettingsGroup
import snuggle.musix.aberrant.ui.component.Material3SettingsItem
import snuggle.musix.aberrant.ui.utils.backToMain
import snuggle.musix.aberrant.ui.utils.safeOpenUri
import org.json.JSONObject

/**
 * Settings screen for managing app updates, checking for new releases, and displaying the latest
 * release notes ("What's New").
 *
 * @param navController Navigation controller for screen transitions.
 * @param scrollBehavior Top app bar scroll behavior.
 * @param highlightKey Optional key to highlight a specific settings item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSettings(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val scrollState = androidx.compose.foundation.rememberScrollState()

  val context = LocalContext.current
  var autoUpdateEnabled by remember { mutableStateOf(getAutoUpdateCheckSetting(context)) }
  var updateNotificationsEnabled by remember {
    mutableStateOf(getUpdateNotificationsSetting(context))
  }
  var betaUpdatesEnabled by remember { mutableStateOf(getBetaUpdatesSetting(context)) }
  var isUpdateAvailable by remember { mutableStateOf(false) }
  var apkCount by remember { mutableStateOf(getDownloadedApkCount(context)) }
  var showInfoDialog by remember { mutableStateOf(false) }
  var releaseNotes by remember { mutableStateOf<Pair<String, String>?>(null) }
  var showWhatsNew by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    autoClearOldApks(context)
    apkCount = getDownloadedApkCount(context)

    if (autoUpdateEnabled) {
      checkForUpdate(context, onSuccess = { _, available, _, _, _, _, _, _ ->
        isUpdateAvailable = available
        saveUpdateAvailableState(context, available)
      }, onError = { isUpdateAvailable = false })
    }
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      try {
        val json = openTimedStream(SnuggleReleasePolicy.LATEST_API).bufferedReader().use { it.readText() }
        val targetRelease = JSONObject(json)
        releaseNotes = targetRelease.getString("tag_name") to targetRelease.getString("body")
      } catch (e: Exception) {
        e.printStackTrace()
      }
    }
  }

  if (showWhatsNew) {
    releaseNotes?.let { (version, notes) ->
      WhatsNewDialog(
        version = version,
        info = WhatsNewInfo(emptyList(), notes),
        onDismiss = { showWhatsNew = false },
      )
    }
  }

  if (showInfoDialog) {
    UpdateInfoDialog(onDismiss = { showInfoDialog = false })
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
      title = stringResource(R.string.app_updates_title),
      items =
        listOf(
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.system_update)),
            icon = painterResource(R.drawable.update),
            title = { Text(stringResource(R.string.system_update)) },
            description = {
              if (isUpdateAvailable) {
                Text(
                  text = "New update is available",
                  color = androidx.compose.ui.graphics.Color.Red,
                )
              } else {
                Text(stringResource(R.string.version, BuildConfig.VERSION_NAME))
              }
            },
            onClick = {
              navController.navigate("update")
            },
          ),
        ),
    )

    Text(
      text =
        "Updates and release notes come from the official Snuggle Musix GitHub repository.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    )

    releaseNotes?.let { (version, _) ->
      Material3SettingsGroup(
        scrollState = scrollState,
        items = listOf(
          Material3SettingsItem(
            icon = painterResource(R.drawable.new_release),
            title = { Text(stringResource(R.string.whats_new_title, version.removePrefix("b").removePrefix("v"))) },
            description = { Text(stringResource(R.string.changelog)) },
            onClick = { showWhatsNew = true },
          ),
        ),
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }

  TopAppBar(
    title = { Text(stringResource(R.string.update_settings_title)) },
    navigationIcon = {
      IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
      }
    },
  )
}
