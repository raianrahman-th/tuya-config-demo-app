package com.pranon.sca.constants

/**
 * Global constants for the Smart Caregiver App.
 */
object AppConstants {

    // Hardcoded individuals for demo
    val INDIVIDUALS = listOf(
        "John Doe",
        "Jane Smith",
        "Robert Johnson",
        "Emily Davis",
        "Michael Wilson"
    )

    // BLE scan timeout in milliseconds
    const val BLE_SCAN_TIMEOUT_MS = 60_000L

    // Device pairing timeout in milliseconds
    const val PAIRING_TIMEOUT_MS = 120_000L

    // Tuya Home name (required by SDK to manage devices)
    const val DEFAULT_HOME_NAME = "SCA Group Home"

    // Tuya SDK region configuration
    // Use "1" for Western America (US)
    const val TUYA_DEMO_COUNTRY_CODE = "1"
}
