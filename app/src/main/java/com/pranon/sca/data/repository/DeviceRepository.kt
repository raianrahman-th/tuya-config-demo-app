package com.pranon.sca.data.repository

import androidx.lifecycle.LiveData
import com.pranon.sca.data.db.DeviceAssignment
import com.pranon.sca.data.db.DeviceAssignmentDao

/**
 * Repository for managing device assignments between Room DB and ViewModels.
 */
class DeviceRepository(private val deviceAssignmentDao: DeviceAssignmentDao) {

    val allActiveDevices: LiveData<List<DeviceAssignment>> = deviceAssignmentDao.getAllActive()

    suspend fun saveAssignment(assignment: DeviceAssignment) {
        deviceAssignmentDao.insert(assignment)
    }

    suspend fun deactivateDevice(deviceId: String) {
        deviceAssignmentDao.deactivate(deviceId)
    }

    suspend fun getAssignmentForIndividual(name: String): DeviceAssignment? {
        return deviceAssignmentDao.getByIndividual(name)
    }

    suspend fun deleteAssignment(deviceId: String) {
        deviceAssignmentDao.delete(deviceId)
    }
}
