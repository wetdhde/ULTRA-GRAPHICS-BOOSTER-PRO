package com.ultragraphics.boosterpro

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ultragraphics.boosterpro.data.system.GpuAnalyzer
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GpuAnalyzerTest {

    @Test
    fun analyze_returnsRealSystemMetrics() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = GpuAnalyzer(context).analyze()
        assertTrue(info.androidVersionName.isNotBlank())
        assertTrue(info.cpuCores >= 1)
        assertTrue(info.ramTotalMb > 0L)
        assertTrue(info.displayWidthPx >= 320)
        assertTrue(info.displayHeightPx >= 240)
        assertTrue(info.openglEsVersion.isNotBlank())
        assertTrue(info.supportedRefreshRatesHz.isNotEmpty())
    }
}
