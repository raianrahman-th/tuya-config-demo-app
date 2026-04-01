package com.pranon.sca.tuya

import android.os.Build
import com.thingclips.smart.android.user.api.ILoginCallback
import com.thingclips.smart.android.user.api.ILogoutCallback
import com.thingclips.smart.android.user.api.IRegisterCallback
import com.thingclips.smart.android.user.bean.User
import com.thingclips.smart.home.sdk.ThingHomeSdk
import com.thingclips.smart.home.sdk.bean.HomeBean
import com.thingclips.smart.home.sdk.callback.IThingGetHomeListCallback
import com.thingclips.smart.home.sdk.callback.IThingHomeResultCallback
import com.pranon.sca.constants.AppConstants

/**
 * Manages Tuya user sessions and Home instances.
 */
object TuyaSessionManager {

    private var currentHomeId: Long = -1L

    /**
     * Check if a Tuya user session is currently active.
     */
    fun isLoggedIn(): Boolean {
        return ThingHomeSdk.getUserInstance().isLogin
    }

    /**
     * Login anonymously using Tourist mode with a stable ID.
     * We use a hash of the device model and manufacturer to keep the user stable across app restarts,
     * which helps avoid hitting the "test user limit" on the Tuya portal.
     */
    fun loginAnonymously(countryCode: String, callback: ILoginCallback) {
        // Create a stable identifier for this device
        val stableId = "${Build.MANUFACTURER}_${Build.MODEL}".filter { it.isLetterOrDigit() }
        val touristName = "sca_${stableId}"
        
        ThingHomeSdk.getUserInstance().touristRegisterAndLogin(
            "1",
            touristName,
            object : IRegisterCallback {
                override fun onSuccess(user: User?) {
                    callback.onSuccess(user)
                }

                override fun onError(code: String?, error: String?) {
                    callback.onError(code, error)
                }
            }
        )
    }

    /**
     * Login with email and password.
     */
    fun login(countryCode: String, email: String, password: String, callback: ILoginCallback) {
        ThingHomeSdk.getUserInstance().loginWithEmail(countryCode, email, password, callback)
    }

    /**
     * Ensure a "Home" exists. Required for device pairing.
     */
    fun ensureHomeExists(onSuccess: (homeId: Long) -> Unit, onError: (String) -> Unit) {
        val user = ThingHomeSdk.getUserInstance().user
        android.util.Log.d("TuyaSessionManager", "Checking homes for User UID: ${user?.uid}")
        
        ThingHomeSdk.getHomeManagerInstance().queryHomeList(object : IThingGetHomeListCallback {
            override fun onSuccess(homeBeans: List<HomeBean>?) {
                if (!homeBeans.isNullOrEmpty()) {
                    currentHomeId = homeBeans[0].homeId
                    onSuccess(currentHomeId)
                } else {
                    // Create a new home if none exist
                    createDefaultHome(onSuccess, onError)
                }
            }

            override fun onError(errorCode: String?, errorMsg: String?) {
                onError(errorMsg ?: "Failed to query home list")
            }
        })
    }

    private fun createDefaultHome(onSuccess: (homeId: Long) -> Unit, onError: (String) -> Unit) {
        ThingHomeSdk.getHomeManagerInstance().createHome(
            AppConstants.DEFAULT_HOME_NAME,
            0.0,
            0.0,
            "Default",
            mutableListOf(),
            object : IThingHomeResultCallback {
                override fun onSuccess(bean: HomeBean?) {
                    if (bean != null) {
                        currentHomeId = bean.homeId
                        onSuccess(currentHomeId)
                    } else {
                        onError("Home created but bean is null")
                    }
                }

                override fun onError(errorCode: String?, errorMsg: String?) {
                    onError(errorMsg ?: "Failed to create home")
                }
            }
        )
    }

    /**
     * Get the current home ID.
     */
    fun getCurrentHomeId(): Long = currentHomeId

    /**
     * Logout and clear session.
     */
    fun logout(callback: ILogoutCallback) {
        ThingHomeSdk.getUserInstance().logout(callback)
    }
}
