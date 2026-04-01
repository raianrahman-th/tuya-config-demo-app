package com.pranon.sca.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a smart device assigned to an individual.
 */
@Entity(tableName = "device_assignments")
data class DeviceAssignment(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    @ColumnInfo(name = "individual_name")
    val individualName: String,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "device_name")
    val deviceName: String? = null,

    @ColumnInfo(name = "device_uuid")
    val deviceUuid: String? = null,

    @ColumnInfo(name = "product_id")
    val productId: String? = null,

    @ColumnInfo(name = "wifi_ssid")
    val wifiSsid: String? = null,

    @ColumnInfo(name = "paired_at")
    val pairedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true
)
