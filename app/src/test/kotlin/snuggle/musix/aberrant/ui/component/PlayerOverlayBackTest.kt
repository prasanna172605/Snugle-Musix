package snuggle.musix.aberrant.ui.component

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerOverlayBackTest {
  @Test
  fun pageClosesBeforeMenuAndUnderlyingPlayer() {
    val page = BottomSheetPageState(isVisible = true)
    val menu = MenuState(isVisible = true)
    assertTrue(dismissTopmostPlayerOverlay(page, menu))
    assertFalse(page.isVisible)
    assertTrue(menu.isVisible)
    assertTrue(dismissTopmostPlayerOverlay(page, menu))
    assertFalse(menu.isVisible)
    assertFalse(dismissTopmostPlayerOverlay(page, menu))
  }

  @Test
  fun menuOnlyClosesWithoutCollapse() {
    val page = BottomSheetPageState()
    val menu = MenuState(isVisible = true)
    assertTrue(dismissTopmostPlayerOverlay(page, menu))
    assertFalse(menu.isVisible)
    assertFalse(dismissTopmostPlayerOverlay(page, menu))
  }

  @Test
  fun pageOnlyClosesWithoutCollapse() {
    val page = BottomSheetPageState(isVisible = true)
    val menu = MenuState()
    assertTrue(dismissTopmostPlayerOverlay(page, menu))
    assertFalse(page.isVisible)
    assertFalse(dismissTopmostPlayerOverlay(page, menu))
  }
}