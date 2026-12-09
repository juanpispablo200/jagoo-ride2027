package com.rideapp.passenger

import android.app.Application
import com.google.android.libraries.places.api.Places
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PassengerApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Inicializar Places una única vez al arrancar la app
        if (!Places.isInitialized()) {
            Places.initialize(this, BuildConfig.GOOGLE_MAPS_API_KEY)
        }
    }
}
