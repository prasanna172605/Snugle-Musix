package com.snuggle.shared.ui.utils

import android.os.Build
import com.snuggle.shared.crash.FileCrashStore
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.diagnostics_android
import com.snuggle.shared.youtube.playback.AndroidContextProvider
import org.jetbrains.compose.resources.getString
import java.io.File

internal actual suspend fun diagnosticDeviceInfo(): DiagnosticDeviceInfo =
    DiagnosticDeviceInfo(
        platform = getString(Res.string.diagnostics_android),
        version = "${Build.VERSION.RELEASE} (${Build.ID})",
        device = Build.MODEL,
        crashes =
            runCatching {
                FileCrashStore(File(AndroidContextProvider.applicationContext.filesDir, "crashes")).count()
            }.getOrNull(),
    )
