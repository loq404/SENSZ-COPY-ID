package com.example

import android.app.Application
import com.example.data.SenszContainer

class SenszApplication : Application() {
    lateinit var container: SenszContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = SenszContainer(this)
    }
}
