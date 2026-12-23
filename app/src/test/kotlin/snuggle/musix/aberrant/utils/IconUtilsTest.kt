package snuggle.musix.aberrant.utils

import android.content.ComponentName
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class IconUtilsTest {
  @Test
  fun appIconTypesHaveUniquePersistedValues() {
    val values = AppIconType.entries.map { it.value }
    assertEquals(values.size, values.toSet().size)
    assertEquals(0, AppIconType.DEFAULT.value)
    assertEquals(1, AppIconType.OG_LOGO.value)
  }

  @Test
  fun setIconEnablesOnlySelectedAlias() {
    val context = RuntimeEnvironment.getApplication()
    val pm = context.packageManager

    val defaultComponent = ComponentName(context, "snuggle.musix.aberrant.MainActivityAlias")
    val ogComponent = ComponentName(context, "snuggle.musix.aberrant.MainActivityOg")

    IconUtils.setIcon(context, AppIconType.OG_LOGO)
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      pm.getComponentEnabledSetting(ogComponent),
    )
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
      pm.getComponentEnabledSetting(defaultComponent),
    )

    IconUtils.setIcon(context, AppIconType.DEFAULT)
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      pm.getComponentEnabledSetting(defaultComponent),
    )
    assertEquals(
      PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
      pm.getComponentEnabledSetting(ogComponent),
    )
  }
}
