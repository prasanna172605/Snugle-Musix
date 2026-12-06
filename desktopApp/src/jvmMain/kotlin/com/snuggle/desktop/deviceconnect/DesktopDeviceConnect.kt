package com.snuggle.desktop.deviceconnect

import com.snuggle.shared.deviceconnect.DeviceConnectDeviceType
import com.snuggle.shared.deviceconnect.DeviceConnectManager

object DesktopDeviceConnect {
    val manager = DeviceConnectManager(localDeviceType = DeviceConnectDeviceType.DESKTOP)
}
