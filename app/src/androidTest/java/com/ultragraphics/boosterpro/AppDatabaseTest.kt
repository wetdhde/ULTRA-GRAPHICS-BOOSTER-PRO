package com.ultragraphics.boosterpro

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ultragraphics.boosterpro.data.db.AppDatabase
import com.ultragraphics.boosterpro.data.model.BenchmarkResult
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.PerformanceSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndRead_profileSessionAndBenchmark() = runBlocking {
        val pId = db.graphicsProfileDao().insert(
            GraphicsProfile(
                name = "Test Profile",
                packageName = "com.tencent.ig",
                preset = GraphicsPreset.MEDIUM,
                resolutionScalePercent = 75,
                targetFps = 60
            )
        )
        val fetched = db.graphicsProfileDao().getById(pId)
        assertEquals("Test Profile", fetched?.name)

        db.performanceSessionDao().insert(
            PerformanceSession(
                gamePackage = "com.tencent.ig",
                gameName = "PUBG Mobile",
                startTimeMs = 1000L,
                endTimeMs = 61000L,
                durationSec = 60L,
                avgFps = 59.2f,
                minFps = 54.0f,
                maxFps = 60.0f,
                avgRamUsedMb = 4200,
                peakRamUsedMb = 4500,
                maxBatteryTempC = 37.5f,
                peakThermalStatus = 0,
                avgCpuLoadPct = null,
                warningCount = 0
            )
        )
        assertEquals(1, db.performanceSessionDao().observeAll().first().size)

        db.benchmarkResultDao().insert(
            BenchmarkResult(
                totalScore = 3200,
                cpuScore = 1500,
                gpuFrameScore = 1700,
                avgFps = 60f,
                minFps = 55f,
                onePercentLowFps = 57f,
                avgFrameTimeMs = 16.6f,
                droppedFrames = 0,
                peakTempC = 36.2f,
                deviceModel = "Redmi Pad 2",
                resolutionLabel = "2560x1600",
                durationMs = 4500L
            )
        )
        assertEquals(1, db.benchmarkResultDao().observeAll().first().size)
    }
}
