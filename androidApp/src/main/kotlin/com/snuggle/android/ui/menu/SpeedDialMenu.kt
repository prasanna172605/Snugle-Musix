package com.snuggle.android.ui.menu

import androidx.compose.runtime.Composable
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.model.YTItem
import com.snuggle.shared.ui.menu.SpeedDialToggle
import org.koin.compose.koinInject
import com.snuggle.shared.ui.menu.rememberSpeedDialToggle as rememberSharedSpeedDialToggle

@Composable
internal fun rememberSpeedDialToggle(item: YTItem): SpeedDialToggle = rememberSharedSpeedDialToggle(item, koinInject<MusicDatabase>())
