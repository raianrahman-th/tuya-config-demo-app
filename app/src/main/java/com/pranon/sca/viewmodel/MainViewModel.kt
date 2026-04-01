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
        if (TuyaSessionManager.isLoggedIn()) {
            ensureHome()
        } else {
            login()
        }
    }

    private fun login() {
        // Using anonymous login to simplify demo setup
        TuyaSessionManager.loginAnonymously(
            AppConstants.TUYA_DEMO_COUNTRY_CODE,
            object : ILoginCallback {
                override fun onSuccess(user: User?) {
                    ensureHome()
                }

                override fun onError(code: String?, error: String?) {
                    _errorMessage.postValue(error ?: "Anonymous login failed")
                }
            }
        )
    }

    private fun ensureHome() {
        TuyaSessionManager.ensureHomeExists({
            _isInitialized.postValue(true)
        }, {
            _errorMessage.postValue(it)
        })
    }

    fun getHomeId(): Long = TuyaSessionManager.getCurrentHomeId()
}
