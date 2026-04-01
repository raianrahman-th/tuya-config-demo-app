package com.pranon.sca.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.thingclips.smart.android.ble.api.ScanDeviceBean
import com.thingclips.smart.sdk.bean.DeviceBean
import com.pranon.sca.data.db.DeviceAssignment
import com.pranon.sca.data.db.SCADatabase
import com.pranon.sca.data.repository.DeviceRepository
import com.pranon.sca.tuya.TuyaBleScanner
import com.pranon.sca.tuya.TuyaDevicePairing
import kotlinx.coroutines.launch

enum class PairingState {
    IDLE,
    SCANNING,
    SCAN_COMPLETE,
    PAIRING,
    SUCCESS,
    FAILED
}

class AddDeviceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DeviceRepository
    private val scanner = TuyaBleScanner()
    private val pairer = TuyaDevicePairing()

    init {
        val dao = SCADatabase.getInstance(application).deviceAssignmentDao()
        repository = DeviceRepository(dao)
    }

    val selectedIndividual = MutableLiveData<String?>()
    val wifiSsid = MutableLiveData<String>()
    val wifiPassword = MutableLiveData<String>()
    
    private val _scannedDevices = MutableLiveData<List<ScanDeviceBean>>()
    val scannedDevices: LiveData<List<ScanDeviceBean>> = _scannedDevices

    val selectedDevice = MutableLiveData<ScanDeviceBean?>()
    
    private val _pairingState = MutableLiveData<PairingState>(PairingState.IDLE)
    val pairingState: LiveData<PairingState> = _pairingState

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _individualWarning = MutableLiveData<Boolean>(false)
    val individualWarning: LiveData<Boolean> = _individualWarning

    fun onIndividualSelected(name: String?) {
        selectedIndividual.value = name
        if (name != null) {
            viewModelScope.launch {
                val existing = repository.getAssignmentForIndividual(name)
                _individualWarning.postValue(existing != null)
            }
        }
    }

    fun startScan() {
        _pairingState.value = PairingState.SCANNING
        _scannedDevices.value = emptyList()
        val devices = mutableListOf<ScanDeviceBean>()
        
        scanner.startScan({ device ->
            devices.add(device)
            _scannedDevices.postValue(devices.toList())
        }, {
            _pairingState.postValue(PairingState.SCAN_COMPLETE)
        })
    }

    fun stopScan() {
        scanner.stopScan()
    }

    fun selectDevice(device: ScanDeviceBean) {
        selectedDevice.value = device
    }

    private val _progressMessage = MutableLiveData<String?>()
    val progressMessage: LiveData<String?> = _progressMessage

    fun startPairing(homeId: Long) {
        val individual = selectedIndividual.value ?: return
        val ssid = wifiSsid.value ?: return
        val password = wifiPassword.value ?: return
        val device = selectedDevice.value ?: return

        _pairingState.value = PairingState.PAIRING
        _progressMessage.postValue("Starting Pairing (Multi-Mode)...")
        
        pairer.pairDevice(homeId, device, ssid, password, { deviceBean ->
            saveAssignment(individual, deviceBean, ssid)
        }, { code, msg ->
            _errorMessage.postValue("Pairing failed ($code): $msg")
            _pairingState.postValue(PairingState.FAILED)
        })
    }

    private fun saveAssignment(individual: String, deviceBean: DeviceBean, ssid: String) {
        viewModelScope.launch {
            val assignment = DeviceAssignment(
                individualName = individual,
                deviceId = deviceBean.devId,
                deviceName = deviceBean.name,
                deviceUuid = deviceBean.uuid,
                productId = deviceBean.productId,
                wifiSsid = ssid
            )
            repository.saveAssignment(assignment)
            _pairingState.postValue(PairingState.SUCCESS)
        }
    }

    fun resetState() {
        _pairingState.value = PairingState.IDLE
        selectedDevice.value = null
        _scannedDevices.value = emptyList()
        _errorMessage.value = null
        _individualWarning.value = false
    }

    override fun onCleared() {
        super.onCleared()
        scanner.stopScan()
        pairer.stopPairing()
    }
}
