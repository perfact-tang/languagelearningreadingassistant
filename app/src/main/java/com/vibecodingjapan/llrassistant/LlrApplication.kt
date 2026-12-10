package com.vibecodingjapan.llrassistant

import android.app.Application
import com.google.firebase.FirebaseApp

class LlrApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
