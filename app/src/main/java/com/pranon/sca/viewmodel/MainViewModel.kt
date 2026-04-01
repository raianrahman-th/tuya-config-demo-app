package com.pranon.sca.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.thingclips.smart.android.user.api.ILoginCallback
import com.thingclips.smart.android.user.bean.User
import com.pranon.sca.constants.AppConstants
import com.pranon.sca.tuya.TuyaSessionManager

/**
 * ViewModel for the landing page. Handles SDK initialization and login.
 */
class MainViewModel : ViewModel() {

    private val _isInitialized = MutableLiveData<Boolean>(false)
    val isInitialized: LiveData<Boolean> = _isInitialized

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun initialize() {
        // Simply report initialized so the UI can proceed.
        // Account creation will now happen on-demand in AddDeviceViewModel.
        _isInitialized.postValue(true)
    }

    fun getHomeId(): Long = TuyaSessionManager.getCurrentHomeId()
}
