package com.snuggle.shared.ui.components

import androidx.compose.runtime.Composable
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.menu_repeat_all
import com.snuggle.shared.generated.resources.menu_repeat_off
import com.snuggle.shared.generated.resources.menu_repeat_one
import com.snuggle.shared.generated.resources.repeat_mode_description
import com.snuggle.shared.model.RepeatMode
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun repeatContentDescription(repeatMode: RepeatMode): String =
    stringResource(
        Res.string.repeat_mode_description,
        stringResource(
            when (repeatMode) {
                RepeatMode.OFF -> Res.string.menu_repeat_off
                RepeatMode.ONE -> Res.string.menu_repeat_one
                RepeatMode.ALL -> Res.string.menu_repeat_all
            },
        ),
    )
