package snuggle.musix.aberrant.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import snuggle.musix.aberrant.ui.theme.isNothingTheme
import snuggle.musix.aberrant.ui.theme.nothing

val LocalMenuState = compositionLocalOf { MenuState() }

@Stable
class MenuState(
  isVisible: Boolean = false,
  content: @Composable ColumnScope.() -> Unit = {},
) {
  var isVisible by mutableStateOf(isVisible)
  var content by mutableStateOf(content)

  fun show(content: @Composable ColumnScope.() -> Unit) {
    isVisible = true
    this.content = content
  }

  fun dismiss() {
    isVisible = false
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedBottomSheet(
  isVisible: Boolean,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
  sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
  shape: Shape = BottomSheetDefaults.ExpandedShape,
  containerColor: Color = BottomSheetDefaults.ContainerColor,
  contentColor: Color = contentColorFor(containerColor),
  tonalElevation: Dp = 0.dp,
  scrimColor: Color = BottomSheetDefaults.ScrimColor,
  dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
  contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
  properties: ModalBottomSheetProperties = ModalBottomSheetDefaults.properties,
  content: @Composable ColumnScope.() -> Unit,
) {
  var lastContent by remember { mutableStateOf(content) }

  LaunchedEffect(content) {
    if (isVisible) {
      lastContent = content
    }
  }

  LaunchedEffect(isVisible) {
    if (isVisible) {
      sheetState.show()
    } else {
      sheetState.hide()
    }
  }

  if (!sheetState.isVisible && !isVisible) {
    return
  }

  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    sheetState = sheetState,
    sheetMaxWidth = sheetMaxWidth,
    shape = shape,
    containerColor = containerColor,
    contentColor = contentColor,
    tonalElevation = tonalElevation,
    scrimColor = scrimColor,
    dragHandle = dragHandle,
    contentWindowInsets = contentWindowInsets,
    properties = properties,
    content = lastContent,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetMenu(
  modifier: Modifier = Modifier,
  state: MenuState,
  background: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
  val focusManager = LocalFocusManager.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val glassEnabled = !isNothing && LocalGlassEffectConfig.current.globalEnabled
  val resolvedBackground = if (isNothing) tokens.surface1 else background
  val sheetShape =
    if (isNothing) RoundedCornerShape(topStart = tokens.sheetRadius, topEnd = tokens.sheetRadius)
    else RoundedCornerShape(28.dp)

  val pageState = LocalBottomSheetPageState.current
  BackHandler(enabled = state.isVisible && !pageState.isVisible) {
    focusManager.clearFocus()
    state.dismiss()
  }

  if (glassEnabled) {
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.80f).dp
    Box(modifier = Modifier.fillMaxSize()) {
      AnimatedVisibility(
        visible = state.isVisible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
      ) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = 0.42f))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                  focusManager.clearFocus()
                  state.isVisible = false
                },
              ),
        )
      }

      AnimatedVisibility(
        visible = state.isVisible,
        enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(140)),
        modifier = Modifier.align(Alignment.BottomCenter),
      ) {
        val sheetTint =
          if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xD8F8FAFC)
          else Color(0xA60E1218)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 12.dp)
              .imePadding()
              .navigationBarsPadding()
              .heightIn(max = maxSheetHeight)
              .snuggleGlassSurface(
                shape = sheetShape,
                fallbackColor = resolvedBackground.copy(alpha = 0.92f),
                interactive = false,
                backdrop = LocalMenuBackdrop.current,
                disableChromaticAberration = true,
                customTintColor = sheetTint,
                blurRadiusDp = 24f,
              )
              .border(
                0.75.dp,
                Color.White.copy(alpha = 0.14f),
                sheetShape,
              )
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
              ),
        ) {
          Box(
            modifier =
              Modifier.padding(vertical = 10.dp)
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
          )
          CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
              state.content(this)
            }
          }
        }
      }
    }
    return
  }

  AnimatedBottomSheet(
    isVisible = state.isVisible,
    onDismissRequest = {
      focusManager.clearFocus()
      state.isVisible = false
    },
    sheetState = sheetState,
    shape = sheetShape,
    containerColor = resolvedBackground,
    contentColor = if (isNothing) tokens.textPrimary else MaterialTheme.colorScheme.onSurface,
    dragHandle = {
      Box(
        modifier =
          Modifier.padding(vertical = 12.dp)
            .size(width = 40.dp, height = 4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
              if (isNothing) tokens.textMuted
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            ),
      )
    },
    modifier = modifier.fillMaxHeight(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { state.content(this) }
  }
}
