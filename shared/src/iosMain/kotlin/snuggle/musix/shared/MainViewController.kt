package snuggle.musix.shared

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import snuggle.musix.shared.state.SnuggleAppController
import snuggle.musix.shared.ui.SnuggleSharedApp

fun MainViewController(): UIViewController = ComposeUIViewController {
  val controller = remember { SnuggleAppController() }
  SnuggleSharedApp(controller = controller)
}
