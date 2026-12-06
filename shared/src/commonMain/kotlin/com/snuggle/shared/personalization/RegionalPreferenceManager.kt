package com.snuggle.shared.personalization

import com.snuggle.shared.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

expect fun detectPlatformRegion(): RegionProfile

object RegionalPreferenceManager {
    private val _selectedRegionFlow by lazy {
        MutableStateFlow(getActiveRegion())
    }
    val selectedRegionFlow: StateFlow<RegionProfile>
        get() = _selectedRegionFlow.asStateFlow()

    fun getActiveRegion(): RegionProfile {
        val saved = Settings.shared.regionalPreferenceProfile
        return if (saved.isNotBlank()) RegionProfile.fromCode(saved) else detectPlatformRegion()
    }

    fun setActiveRegion(region: RegionProfile) {
        Settings.shared.regionalPreferenceProfile = region.regionCode
        _selectedRegionFlow.value = region
    }
}
