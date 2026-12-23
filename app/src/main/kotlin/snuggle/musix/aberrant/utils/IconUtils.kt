package snuggle.musix.aberrant.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppIconType(val value: Int) {
  DEFAULT(0),
  OG_LOGO(1),
  DARK_GLASS(2),
  POOKIE_PINK(3),
  PEARL_FROST(4),
  CYBER_TECH(5),
  SUNSET_VIBES(6),
}

object IconUtils {
  private val aliasMap =
    mapOf(
      AppIconType.DEFAULT to "snuggle.musix.aberrant.MainActivityAlias",
      AppIconType.OG_LOGO to "snuggle.musix.aberrant.MainActivityOg",
      AppIconType.DARK_GLASS to "snuggle.musix.aberrant.MainActivityDark",
      AppIconType.POOKIE_PINK to "snuggle.musix.aberrant.MainActivityPookie",
      AppIconType.PEARL_FROST to "snuggle.musix.aberrant.MainActivityPearl",
      AppIconType.CYBER_TECH to "snuggle.musix.aberrant.MainActivityCyber",
      AppIconType.SUNSET_VIBES to "snuggle.musix.aberrant.MainActivitySunset",
    )

  fun setIcon(context: Context, iconType: AppIconType) {
    val pm = context.packageManager
    aliasMap.forEach { (type, className) ->
      pm.setComponentEnabledSetting(
        ComponentName(context, className),
        if (type == iconType) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
      )
    }
  }
}
