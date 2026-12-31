package com.ultragraphics.boosterpro

import android.app.Application
import com.ultragraphics.boosterpro.data.db.AppDatabase
import com.ultragraphics.boosterpro.data.prefs.SettingsDataStore
import com.ultragraphics.boosterpro.data.system.GameDetector
import com.ultragraphics.boosterpro.data.system.GpuAnalyzer
import com.ultragraphics.boosterpro.data.system.PerformanceMonitor

class UltraGraphicsApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val gpuAnalyzer: GpuAnalyzer by lazy { GpuAnalyzer(this) }
    val gameDetector: GameDetector by lazy { GameDetector(this) }
    val performanceMonitor: PerformanceMonitor by lazy { PerformanceMonitor(this) }
}
