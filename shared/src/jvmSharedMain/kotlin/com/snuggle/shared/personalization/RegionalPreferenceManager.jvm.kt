package com.snuggle.shared.personalization

import java.util.Locale
import java.util.TimeZone

actual fun detectPlatformRegion(): RegionProfile {
    val locale = Locale.getDefault()
    val country = locale.country.uppercase()
    val language = locale.language.lowercase()
    val tz = TimeZone.getDefault().id.lowercase()

    when (language) {
        "ta" -> return RegionProfile.TAMIL_NADU
        "ml" -> return RegionProfile.KERALA
        "te" -> return RegionProfile.ANDHRA_PRADESH
        "kn" -> return RegionProfile.KARNATAKA
        "mr" -> return RegionProfile.MAHARASHTRA
        "bn" -> return RegionProfile.WEST_BENGAL
        "pa" -> return RegionProfile.PUNJAB
        "gu" -> return RegionProfile.GUJARAT
        "hi" -> return RegionProfile.NORTH_INDIA
    }

    val isIndia =
        country == "IN" ||
            tz.contains("kolkata") ||
            tz.contains("calcutta") ||
            tz.contains("ist")

    return if (isIndia) RegionProfile.TAMIL_NADU else RegionProfile.GLOBAL
}
