package com.pranon.sca

import android.app.Application
import android.util.Log
import com.thingclips.smart.home.sdk.ThingHomeSdk

/**
 * Main Application class for Smart Caregiver App.
 * Handles Tuya SDK initialization.
 */
class SCAApplication : Application() {
    companion object {
        private const val TAG = "SCAApplication"
    }

    override fun onCreate() {
        super.onCreate()
        
        // Initialize Tuya Smart SDK
        try {
            Log.d(TAG, "Initializing ThingHomeSdk with explicit keys...")
            
            // Explicitly providing keys can bypass manifest merging issues on some devices
            ThingHomeSdk.init(this, "w5smsvf5xrh3wsvekwr9", "5kgywp4rgajvwfaakcmneewuuq4cu3as")
            
            // Enable debug mode for development - set to false in production
            ThingHomeSdk.setDebugMode(true)
            Log.d(TAG, "ThingHomeSdk initialized successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ThingHomeSdk: ${e.message}", e)
        }
    }
}
