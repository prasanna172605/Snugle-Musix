@file:OptIn(ExperimentalMaterial3Api::class)

package snuggle.musix.aberrant.ui.settings

import android.app.Activity
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import snuggle.musix.shared.model.SnuggleIconVariant
import snuggle.musix.shared.ui.screens.settings.SharedAppIconSettingsScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.navigation.NavController
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.AppIconTypeKey
import snuggle.musix.aberrant.utils.AppIconType
import snuggle.musix.aberrant.utils.CustomIconShortcut
import snuggle.musix.aberrant.utils.IconUtils
import snuggle.musix.aberrant.utils.rememberEnumPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppIconSettingsScreen(
  navController: NavController,
  activity: Activity,
  snackbarHostState: SnackbarHostState,
) {
  val (appIconType, onAppIconTypeChange) =
    rememberEnumPreference(AppIconTypeKey, defaultValue = AppIconType.DEFAULT)
  val coroutineScope = rememberCoroutineScope()

  // The picture the user picked for a custom home-screen icon, while they are framing it.
  var customIconSource by remember { mutableStateOf<Bitmap?>(null) }
  val pickCustomIcon =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri == null) return@rememberLauncherForActivityResult
      coroutineScope.launch {
        val bitmap = withContext(Dispatchers.IO) { CustomIconShortcut.decode(activity, uri) }
        if (bitmap != null) {
          customIconSource = bitmap
        } else {
          snackbarHostState.showSnackbar(activity.getString(R.string.custom_icon_failed))
        }
      }
    }

  fun startCustomIcon() {
    if (!CustomIconShortcut.isSupported(activity)) {
      coroutineScope.launch {
        snackbarHostState.showSnackbar(activity.getString(R.string.custom_icon_unsupported))
      }
      return
    }
    pickCustomIcon.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  fun addCustomIcon(source: Bitmap, zoom: Float, panX: Float, panY: Float, label: String) {
    coroutineScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          val icon = CustomIconShortcut.render(source, zoom, panX, panY)
          CustomIconShortcut.pin(activity, icon, label)
        }
      val message =
        when (result) {
          CustomIconShortcut.PinResult.REQUESTED -> R.string.custom_icon_confirm
          CustomIconShortcut.PinResult.UPDATED -> R.string.custom_icon_updated
          CustomIconShortcut.PinResult.FAILED -> R.string.custom_icon_failed
        }
      snackbarHostState.showSnackbar(activity.getString(message))
    }
  }

  customIconSource?.let { source ->
    CustomIconEditorDialog(
      source = source,
      defaultLabel = activity.getString(R.string.app_name),
      onDismiss = { customIconSource = null },
      onConfirm = { zoom, panX, panY, label ->
        customIconSource = null
        addCustomIcon(source, zoom, panX, panY, label)
      },
    )
  }

  fun handleIconChange(iconType: AppIconType) {
    if (appIconType == iconType) return
    onAppIconTypeChange(iconType)
    IconUtils.setIcon(activity, iconType)
    coroutineScope.launch {
      val result =
        snackbarHostState.showSnackbar(
          message = "Icon updated, restart to apply",
          actionLabel = "Restart",
        )
      if (result == SnackbarResult.ActionPerformed) {
        val packageManager = activity.packageManager
        val intent = packageManager.getLaunchIntentForPackage(activity.packageName)
        if (intent != null) {
          val componentName = intent.component
          val mainIntent = android.content.Intent.makeRestartActivityTask(componentName)
          activity.startActivity(mainIntent)
          Runtime.getRuntime().exit(0)
        }
      }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        title = { Text("App Icon", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(painter = painterResource(R.drawable.arrow_back), contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    val context = LocalContext.current
    val currentVariant = remember(appIconType) {
      runCatching { SnuggleIconVariant.valueOf(appIconType.name) }.getOrDefault(SnuggleIconVariant.DEFAULT)
    }
    val resByVariant = remember {
      mapOf(
        SnuggleIconVariant.DEFAULT to R.drawable.ic_snuggle_default_preview,
        SnuggleIconVariant.DARK_GLASS to R.drawable.ic_snuggle_dark_preview,
        SnuggleIconVariant.POOKIE_PINK to R.drawable.ic_snuggle_pookie_preview,
        SnuggleIconVariant.PEARL_FROST to R.drawable.ic_snuggle_pearl_preview,
        SnuggleIconVariant.CYBER_TECH to R.drawable.ic_snuggle_cyber_preview,
        SnuggleIconVariant.SUNSET_VIBES to R.drawable.ic_snuggle_sunset_preview,
        SnuggleIconVariant.OG_LOGO to R.drawable.ic_snuggle_og_preview,
      )
    }
    SharedAppIconSettingsScreen(
      selectedVariant = currentVariant,
      onSelectVariant = { variant ->
        val mapped = runCatching { AppIconType.valueOf(variant.name) }.getOrDefault(AppIconType.DEFAULT)
        handleIconChange(mapped)
      },
      onStartCustomIcon = ::startCustomIcon,
      customIconDesc = stringResource(R.string.custom_icon_desc),
      iconBitmapLoader = { variant ->
        val resId = resByVariant[variant] ?: return@SharedAppIconSettingsScreen null
        ContextCompat.getDrawable(context, resId)?.toBitmap(width = 192, height = 192)?.asImageBitmap()
      },
      circularPreview = false,
      bottomPadding = 24.dp,
      modifier = Modifier
        .background(MaterialTheme.colorScheme.surface)
        .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        .padding(innerPadding),
    )
  }
}

data class AppIconOption(
  val type: AppIconType,
  val title: String,
  val description: String,
  val iconRes: Int,
)

@Composable
fun AppIconRow(option: AppIconOption, isSelected: Boolean, onClick: () -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val context = LocalContext.current
    val bitmap =
      remember(option.iconRes) {
        val drawable = ContextCompat.getDrawable(context, option.iconRes)
        drawable?.toBitmap(width = 192, height = 192)?.asImageBitmap()
      }

    Box(
      modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center,
    ) {
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = null,
          modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
        )
      }
    }

    Spacer(modifier = Modifier.width(20.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = option.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = option.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.width(8.dp))
    RadioButton(selected = isSelected, onClick = onClick)
  }
}
