package com.pranon.sca.tuya

import android.util.Log
import com.thingclips.smart.home.sdk.ThingHomeSdk
import com.thingclips.smart.sdk.api.IThingActivatorGetToken
import com.thingclips.smart.sdk.bean.DeviceBean
import com.thingclips.smart.sdk.api.IMultiModeActivator
import com.thingclips.smart.sdk.api.IMultiModeActivatorListener
import com.thingclips.smart.android.ble.api.ScanDeviceBean
import com.pranon.sca.constants.AppConstants
import com.thingclips.smart.sdk.bean.MultiModeActivatorBean

import com.thingclips.smart.home.sdk.builder.ActivatorBuilder
import com.thingclips.smart.sdk.enums.ActivatorModelEnum
import com.thingclips.smart.sdk.api.IThingSmartActivatorListener

/**
 * Handles pairing of discovered Tuya BLE/Wi-Fi devices.
 */
class TuyaDevicePairing {
    companion object {
        private const val TAG = "TuyaDevicePairing"
    }

    private var multiModeActivator: IMultiModeActivator? = null
    private var ezActivator: com.thingclips.smart.sdk.api.IThingActivator? = null

    /**
     * Pair a device using EZ Mode (Wi-Fi 2.4GHz).
     */
    fun pairDeviceEZ(
        context: android.content.Context,
        homeId: Long,
        ssid: String,
        password: String,
        onStep: (String) -> Unit,
        onSuccess: (DeviceBean) -> Unit,
        onFailure: (errorCode: String, errorMsg: String) -> Unit
    ) {
        Log.d(TAG, "Starting EZ Mode pairing... SSID: $ssid")
        onStep("Initializing EZ Mode...")
        
        ThingHomeSdk.getActivatorInstance().getActivatorToken(homeId, object : IThingActivatorGetToken {
            override fun onSuccess(token: String?) {
                onStep("Broadcasting EZ signal...")
                val builder = ActivatorBuilder()
                    .setSsid(ssid)
                    .setContext(context)
                    .setPassword(password)
                    .setActivatorModel(ActivatorModelEnum.THING_EZ)
                    .setTimeOut(100)
                    .setToken(token ?: "")
                    .setListener(object : IThingSmartActivatorListener {
                        override fun onError(errorCode: String?, errorMsg: String?) {
                            Log.e(TAG, "EZ Pairing FAILURE: $errorCode - $errorMsg")
                            onFailure(errorCode ?: "EZ_ERROR", errorMsg ?: "EZ Pairing failed")
                        }

                        override fun onActiveSuccess(deviceBean: DeviceBean?) {
                            Log.d(TAG, "EZ Pairing SUCCESS: ${deviceBean?.devId} online: ${deviceBean?.isOnline}")
                            if (deviceBean != null) onSuccess(deviceBean)
                            else onFailure("DEVICE_NULL", "EZ Pairing succeeded but bean is null")
                        }

                        override fun onStep(step: String?, data: Any?) {
                            Log.d(TAG, "EZ Pairing step: $step | data: $data")
                            onStep(step ?: "Pairing...")
                        }
                    })
                
                ezActivator = ThingHomeSdk.getActivatorInstance().newMultiActivator(builder)
                ezActivator?.start()
            }

            override fun onFailure(errorCode: String?, errorMsg: String?) {
                onFailure(errorCode ?: "TOKEN_ERROR", errorMsg ?: "Failed to get token")
            }
        })
    }

    /**
     * Pair a BLE+Wi-Fi combo device.
     */
    fun pairDevice(
        homeId: Long,
        scanDevice: ScanDeviceBean,
        wifiSsid: String,
        wifiPassword: String,
        onSuccess: (DeviceBean) -> Unit,
        onFailure: (errorCode: String, errorMsg: String) -> Unit
    ) {
        Log.d(TAG, "Starting pairing for device: ${scanDevice.uuid}, homeId: $homeId")
        
        // Ensure any previous pairing attempt is stopped
        stopPairing(scanDevice.uuid)
        
        // Step 1: Obtain a pairing token from Tuya Cloud
        ThingHomeSdk.getActivatorInstance().getActivatorToken(homeId, object : IThingActivatorGetToken {
            override fun onSuccess(token: String?) {
                if (token != null) {
                    Log.d(TAG, "Obtained pairing token successfully.")
                    startMultiModePairing(homeId, token, scanDevice, wifiSsid, wifiPassword, onSuccess, onFailure)
                } else {
                    onFailure("TOKEN_NULL", "Failed to obtain pairing token: token is null")
                }
            }

            override fun onFailure(errorCode: String?, errorMsg: String?) {
                Log.e(TAG, "Failed to obtain pairing token: $errorCode - $errorMsg")
                onFailure(errorCode ?: "TOKEN_ERROR", errorMsg ?: "Failed to obtain pairing token")
            }
        })
    }

    private fun startMultiModePairing(
        homeId: Long,
        token: String,
        scanDevice: ScanDeviceBean,
        wifiSsid: String,
        wifiPassword: String,
        onSuccess: (DeviceBean) -> Unit,
        onFailure: (errorCode: String, errorMsg: String) -> Unit
    ) {
        Log.d(TAG, "Starting multi-mode pairing... SSID: $wifiSsid")
        
        // Use the constructor that takes ScanDeviceBean to ensure BLE metadata is correctly populated.
        val multiModeActivatorBean = MultiModeActivatorBean(scanDevice)
        multiModeActivatorBean.homeId = homeId
        multiModeActivatorBean.ssid = wifiSsid
        multiModeActivatorBean.pwd = wifiPassword
        multiModeActivatorBean.timeout = AppConstants.BLE_SCAN_TIMEOUT_MS
        multiModeActivatorBean.token = token
        
        // FIX: Ensure critical fields are non-null to avoid java.util.concurrent.ConcurrentHashMap.putVal NPE.
        val uuid = scanDevice.uuid ?: ""
        val mac = scanDevice.mac ?: ""
        val address = scanDevice.address ?: ""
        val deviceType = scanDevice.deviceType
        
        multiModeActivatorBean.uuid = uuid
        multiModeActivatorBean.mac = mac
        multiModeActivatorBean.address = address
        multiModeActivatorBean.deviceType = deviceType
        multiModeActivatorBean.countryISOCode = "US"

        // Critical flags for Seago/Combo devices to complete cloud handshake
        multiModeActivatorBean.bleActive = true
        multiModeActivatorBean.needDisconnectAfterActive = true

        Log.d(TAG, "Device details - UUID: $uuid, MAC: $mac, Address: $address, Type: $deviceType, Country: US, bleActive: true")

        
        // Store reference in class property to prevent GC
        multiModeActivator = ThingHomeSdk.getActivator().newMultiModeActivator()
        
        // Some combo devices prefer startBleActivator for the final handshake
        val listener = object : IMultiModeActivatorListener {
                override fun onSuccess(deviceBean: DeviceBean?) {
                    multiModeActivator = null
                    if (deviceBean != null) {
                        Log.d(TAG, "Pairing SUCCESS: ${deviceBean.devId} name: ${deviceBean.name} online: ${deviceBean.isOnline}")
                        onSuccess(deviceBean)
                    } else {
                        Log.e(TAG, "Pairing succeeded but device bean is null")
                        onFailure("DEVICE_NULL", "Pairing succeeded but device bean is null")
                    }
                }

                override fun onFailure(errorCode: Int, errorMsg: String?, data: Any?) {
                    multiModeActivator = null
                    Log.e(TAG, "Pairing FAILURE: $errorCode - $errorMsg")
                    onFailure(errorCode.toString(), errorMsg ?: "Pairing failed")
                }
            }

        Log.d(TAG, "Attempting startActivator...")
        multiModeActivator?.startActivator(multiModeActivatorBean, listener)
    }

    /**
     * Stop ongoing pairing.
     */
    fun stopPairing(uuid: String? = null) {
        if (!uuid.isNullOrBlank()) {
            multiModeActivator?.stopActivator(uuid)
        } else {
            multiModeActivator?.stopActivator("")
        }
        multiModeActivator = null
        
        ezActivator?.stop()
        ezActivator?.onDestroy()
        ezActivator = null
    }
}
