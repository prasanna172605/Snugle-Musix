package com.snuggle.android.onboarding

import android.content.Context
import androidx.core.content.edit

class OnboardingManager(
    context: Context,
    hasLegacyInstallation: Boolean,
) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    init {
        // Only require legacy migration onboarding if this install has not already completed onboarding.
        if (hasLegacyInstallation && !preferences.getBoolean(KEY_COMPLETE, false)) {
            preferences.edit(commit = true) { putBoolean(KEY_COMPLETE, false) }
        }
    }

    val isComplete: Boolean
        get() = preferences.getBoolean(KEY_COMPLETE, false)

    fun complete() {
        preferences.edit(commit = true) { putBoolean(KEY_COMPLETE, true) }
    }

    companion object {
        private const val PREFERENCES_NAME = "metrolist_onboarding"
        private const val KEY_COMPLETE = "completed_v1"
    }
}
