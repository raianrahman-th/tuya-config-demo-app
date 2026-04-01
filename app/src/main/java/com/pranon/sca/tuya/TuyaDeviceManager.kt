package com.pranon.sca.tuya

import com.thingclips.smart.home.sdk.ThingHomeSdk
import com.thingclips.smart.sdk.api.IResultCallback

/**
 * Manages already-paired Tuya devices.
 */
object TuyaDeviceManager {

    /**
     * Remove a device from the Tuya account (unbind).
     */
    fun removeDevice(deviceId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        ThingHomeSdk.newDeviceInstance(deviceId).removeDevice(object : IResultCallback {
            override fun onSuccess() {
                onSuccess()
            }

            override fun onError(code: String?, error: String?) {
                onError(error ?: "Failed to remove device")
            }
        })
    }

    /**
     * Factory reset a device remotely. Requires device to be online.
     */
    fun resetFactory(deviceId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        ThingHomeSdk.newDeviceInstance(deviceId).resetFactory(object : IResultCallback {
            override fun onSuccess() {
                onSuccess()
            }

            override fun onError(code: String?, error: String?) {
                onError(error ?: "Failed to reset device")
            }
        })
    }

    /**
     * Revoke a device: Try resetFactory first, fall back to removeDevice if offline.
     */
    fun revokeDevice(
        deviceId: String,
        onSuccess: (method: String) -> Unit,
        onError: (String) -> Unit
    ) {
        resetFactory(deviceId, {
            onSuccess("resetFactory")
        }, {
            // If resetFactory fails, try removing the device as fallback
            removeDevice(deviceId, {
                onSuccess("removeDevice")
            }, {
                onError(it)
            })
        })
    }
}
