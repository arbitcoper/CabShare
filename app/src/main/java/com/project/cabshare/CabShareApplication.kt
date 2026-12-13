package com.project.cabshare

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.database.FirebaseDatabase
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CabShareApplication : Application() {
    companion object {
        private const val TAG = "CabShareApplication"
    }

    override fun onCreate() {
        super.onCreate()

        try {
            FirebaseApp.initializeApp(this)

            // Install Play Integrity App Check in release; Debug provider in debug builds
            val appCheck = FirebaseAppCheck.getInstance()
            if (BuildConfig.DEBUG) {
                appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
            } else {
                appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
            }

            // Keep RTDB offline by default so Spark's 100 concurrent connection cap is only used inside ChatScreen
            FirebaseDatabase.getInstance().goOffline()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Firebase services", e)
        }
    }
}
