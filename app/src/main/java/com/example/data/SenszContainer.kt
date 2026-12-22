package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SenszContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val gameIdRepository: GameIdRepository by lazy { GameIdRepository(database.gameIdDao()) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val logoStorage: LogoStorage by lazy { LogoStorage(appContext) }

    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    fun setOverlayRunning(running: Boolean) {
        _isOverlayRunning.value = running
    }
}
