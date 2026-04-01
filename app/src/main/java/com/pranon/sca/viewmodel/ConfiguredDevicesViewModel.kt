package com.pranon.sca.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.pranon.sca.data.db.DeviceAssignment
import com.pranon.sca.data.db.SCADatabase
import com.pranon.sca.data.repository.DeviceRepository
import com.pranon.sca.tuya.TuyaDeviceManager
import kotlinx.coroutines.launch

data class RevokeResult(
    val success: Boolean,
    val individualName: String,
    val method: String? = null,
    val error: String? = null
)

class ConfiguredDevicesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DeviceRepository
    
    private val _revokeResult = MutableLiveData<RevokeResult?>()
    val revokeResult: LiveData<RevokeResult?> = _revokeResult

    init {
        val dao = SCADatabase.getInstance(application).deviceAssignmentDao()
        repository = DeviceRepository(dao)
    }

    val devices: LiveData<List<DeviceAssignment>> = repository.allActiveDevices

    fun revokeDevice(assignment: DeviceAssignment) {
        TuyaDeviceManager.revokeDevice(assignment.deviceId, { method ->
            viewModelScope.launch {
                repository.deactivateDevice(assignment.deviceId)
                _revokeResult.postValue(RevokeResult(true, assignment.individualName, method))
            }
        }, { error ->
            _revokeResult.postValue(RevokeResult(false, assignment.individualName, error = error))
        })
    }

    fun clearRevokeResult() {
        _revokeResult.value = null
    }
}
