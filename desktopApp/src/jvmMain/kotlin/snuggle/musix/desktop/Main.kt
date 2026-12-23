package snuggle.musix.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.skia.Image
import snuggle.musix.shared.model.SnuggleDestination
import snuggle.musix.shared.model.SnuggleIconVariant
import snuggle.musix.shared.platform.JvmDesktopPlatformHooks
import snuggle.musix.shared.state.SnuggleAppController
import snuggle.musix.shared.ui.SnuggleDesktopTextFocus
import snuggle.musix.shared.ui.SnuggleSharedApp
import java.awt.Dimension
import javax.imageio.ImageIO

private fun loadAwtIcon(variant: SnuggleIconVariant): java.awt.Image? = runCatching {
  val cl = Thread.currentThread().contextClassLoader
  val stream = cl.getResourceAsStream(variant.resourceName)
    ?: cl.getResourceAsStream("snuggle_icon.png")
  stream?.use { ImageIO.read(it) }
}.getOrNull()

fun main() = application {
  val controller = remember { SnuggleAppController() }

  DisposableEffect(Unit) {
    onDispose { controller.release() }
  }

  val uiState by controller.uiState.collectAsState()
  val activeVariant = uiState.settings.iconVariant
  val windowIcon = remember(activeVariant) {
    runCatching {
      val cl = Thread.currentThread().contextClassLoader
      val stream = cl.getResourceAsStream(activeVariant.resourceName)
        ?: cl.getResourceAsStream("icons/default.png")
        ?: cl.getResourceAsStream("snuggle_icon.png")
      stream?.use { BitmapPainter(Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap()) }
    }.getOrNull()
  }

  val windowState = rememberWindowState(width = 1280.dp, height = 800.dp)

  Window(
    onCloseRequest = {
      controller.release()
      exitApplication()
    },
    title = "Snuggle Musix",
    state = windowState,
    icon = windowIcon,
    onPreviewKeyEvent = { event ->
      if (event.type == KeyEventType.KeyDown) {
        val inTextInput = SnuggleDesktopTextFocus.isFocused
        val modalOpen = uiState.showShortcutsDialog
        when {
          event.isCtrlPressed && event.key == Key.F -> {
            if (modalOpen) controller.dismissShortcutsDialog()
            controller.focusSearchScreen()
            true
          }
          event.isCtrlPressed && event.key == Key.S -> {
            if (modalOpen) controller.dismissShortcutsDialog()
            controller.navigate(SnuggleDestination.Settings)
            true
          }
          event.key == Key.Escape -> {
            if (modalOpen) {
              controller.dismissShortcutsDialog()
              true
            } else {
              controller.navigateBack()
            }
          }
          event.key == Key.MediaPlayPause -> {
            controller.togglePlayPause()
            true
          }
          event.key == Key.MediaNext -> {
            controller.skipNext()
            true
          }
          event.key == Key.MediaPrevious -> {
            controller.skipPrevious()
            true
          }
          !inTextInput && !modalOpen && event.key == Key.Spacebar -> {
            controller.togglePlayPause()
            true
          }
          !inTextInput && !modalOpen && event.key == Key.DirectionLeft -> {
            controller.seekBy(-10_000L)
            true
          }
          !inTextInput && !modalOpen && event.key == Key.DirectionRight -> {
            controller.seekBy(10_000L)
            true
          }
          !inTextInput && !modalOpen && event.key == Key.DirectionUp -> {
            controller.adjustVolume(0.05f)
            true
          }
          !inTextInput && !modalOpen && event.key == Key.DirectionDown -> {
            controller.adjustVolume(-0.05f)
            true
          }
          !inTextInput && !modalOpen && event.key == Key.Backspace -> {
            controller.navigateBack()
          }
          else -> false
        }
      } else {
        false
      }
    },
  ) {
    window.minimumSize = Dimension(960, 640)
    DisposableEffect(window) {
      JvmDesktopPlatformHooks.onApplyIconVariant = { variant ->
        val img = loadAwtIcon(variant)
        if (img != null) {
          window.iconImage = img
        }
      }
      onDispose {
        JvmDesktopPlatformHooks.onApplyIconVariant = null
      }
    }
    SnuggleSharedApp(controller = controller)
  }
}
