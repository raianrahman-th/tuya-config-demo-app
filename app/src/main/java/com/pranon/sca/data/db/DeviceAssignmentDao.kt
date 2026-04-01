package com.pranon.sca.data.db

import androidx.lifecycle.LiveData
import androidx.room.*

/**
 * Data Access Object for device assignments.
 */
@Dao
interface DeviceAssignmentDao {

    @Query("SELECT * FROM device_assignments WHERE is_active = 1 ORDER BY paired_at DESC")
    fun getAllActive(): LiveData<List<DeviceAssignment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(assignment: DeviceAssignment)

    @Query("UPDATE device_assignments SET is_active = 0 WHERE device_id = :deviceId")
    suspend fun deactivate(deviceId: String)

    @Query("SELECT * FROM device_assignments WHERE individual_name = :name AND is_active = 1 LIMIT 1")
    suspend fun getByIndividual(name: String): DeviceAssignment?

    @Query("DELETE FROM device_assignments WHERE device_id = :deviceId")
    suspend fun delete(deviceId: String)
}
