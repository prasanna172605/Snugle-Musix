package com.snuggle.shared.personalization

import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.Foundation.localTimeZone

actual fun detectPlatformRegion(): RegionProfile {
    val locale = NSLocale.currentLocale
    val language = locale.languageCode.lowercase()
    val country = locale.countryCode?.uppercase().orEmpty()
    val tz = NSTimeZone.localTimeZone.name.lowercase()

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
            tz.contains("calcutta")

    return if (isIndia) RegionProfile.TAMIL_NADU else RegionProfile.GLOBAL
}
