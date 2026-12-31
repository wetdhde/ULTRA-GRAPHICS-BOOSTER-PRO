package com.ultragraphics.boosterpro

import com.ultragraphics.boosterpro.data.model.KnownGameCatalog
import com.ultragraphics.boosterpro.data.system.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatAndCatalogTest {

    @Test
    fun knownGameCatalog_containsAllRequestedTitles() {
        val requiredPackages = listOf(
            "com.activision.callofduty.warzone",
            "com.activision.callofduty.shooter",
            "com.tencent.ig",
            "com.pubg.newstate",
            "com.epicgames.fortnite",
            "com.dts.freefireth",
            "com.mojang.minecraftpe",
            "com.rockstargames.gtasa"
        )
        requiredPackages.forEach { pkg ->
            assertNotNull("Missing required game package: $pkg", KnownGameCatalog.find(pkg))
        }
    }

    @Test
    fun knownGameCatalog_hasNoDuplicatePackages() {
        val packages = KnownGameCatalog.entries.map { it.packageName }
        assertEquals(packages.size, packages.toSet().size)
    }

    @Test
    fun formatUtils_formatsDurationsAndThermalLabels() {
        assertEquals("00:00", FormatUtils.formatDuration(-5))
        assertEquals("02:05", FormatUtils.formatDuration(125))
        assertEquals("01:01:01", FormatUtils.formatDuration(3661))
        assertEquals("Nominal", FormatUtils.thermalStatusLabel(0))
        assertEquals("Moderate", FormatUtils.thermalStatusLabel(2))
        assertEquals("Severe", FormatUtils.thermalStatusLabel(3))
        assertEquals("38.5°C", FormatUtils.formatTemp(38.5f))
        assertEquals("N/A", FormatUtils.formatTemp(0f))
        assertEquals("8.0 GB", FormatUtils.formatRamMb(8192))
        assertEquals("512 MB", FormatUtils.formatRamMb(512))
    }

    @Test
    fun computeFrameStats_calculatesAvgMinOnePercentLowAndDrops() {
        // 99 frames at 16.6ms (~60fps) + 1 hitch at 50ms (20fps)
        val samples = MutableList(99) { 16.6f } + listOf(50.0f)
        val stats = FormatUtils.computeFrameStats(samples, targetRefreshHz = 60f)
        assertTrue(stats.avgFps in 57f..61f)
        assertEquals(20.0f, stats.minFps, 0.2f)
        assertEquals(20.0f, stats.onePercentLowFps, 0.5f)
        assertEquals(1, stats.droppedFrames)
    }
}
