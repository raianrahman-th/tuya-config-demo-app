package com.pranon.sca.tuya

import android.util.Log
import com.thingclips.smart.home.sdk.ThingHomeSdk
import com.pranon.sca.constants.AppConstants
import android.os.Handler
import android.os.Looper
import com.thingclips.smart.android.ble.api.LeScanSetting
import com.thingclips.smart.android.ble.api.ScanDeviceBean
import com.thingclips.smart.android.ble.api.ScanType
import com.thingclips.smart.android.ble.api.BleScanResponse

/**
 * Scans for nearby Tuya BLE devices.
 */
class TuyaBleScanner {
    companion object {
        private const val TAG = "TuyaBleScanner"
    }

    private var scanning = false
    private val handler = Handler(Looper.getMainLooper())
    private val foundDevices = mutableSetOf<String>() // To deduplicate by UUID

    /**
     * Start scanning for BLE devices.
     */
    fun startScan(onDeviceFound: (ScanDeviceBean) -> Unit, onScanComplete: () -> Unit) {
        if (scanning) return
        scanning = true
        foundDevices.clear()
        Log.d(TAG, "Starting BLE scan...")

        val scanSetting = LeScanSetting.Builder()
            .setTimeout(AppConstants.BLE_SCAN_TIMEOUT_MS)
            .addScanType(ScanType.SINGLE)
            .build()

        ThingHomeSdk.getBleOperator().startLeScan(scanSetting, object : BleScanResponse {
            override fun onResult(bean: ScanDeviceBean?) {
                val uuid = bean?.uuid
                if (uuid != null && !foundDevices.contains(uuid)) {
                    Log.d(TAG, "Device found: ${bean.uuid}, MAC: ${bean.mac}, ConfigType: ${bean.configType}, DeviceType: ${bean.deviceType}")
                    foundDevices.add(uuid)
                    onDeviceFound(bean)
                }
            }
        })

        // Set a timer to stop scanning and notify the caller
        handler.postDelayed({
            stopScan()
            onScanComplete()
        }, AppConstants.BLE_SCAN_TIMEOUT_MS)
    }

    /**
     * Stop scanning.
     */
    fun stopScan() {
        if (!scanning) return
        scanning = false
        Log.d(TAG, "Stopping BLE scan.")
        ThingHomeSdk.getBleOperator().stopLeScan()
        handler.removeCallbacksAndMessages(null)
    }

    /**
     * Check if currently scanning.
     */
    fun isScanning(): Boolean = scanning
}
