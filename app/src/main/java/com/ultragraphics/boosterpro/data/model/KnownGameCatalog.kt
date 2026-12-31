package com.ultragraphics.boosterpro.data.model

/**
 * Verified catalog of popular Android games for richer graphics guidance.
 * Detection is NOT limited to this list — GameDetector also scans ALL installed
 * games via PackageManager (CATEGORY_GAME and legacy FLAG_IS_GAME).
 */
object KnownGameCatalog {

    val entries: List<KnownGameEntry> = listOf(
        KnownGameEntry(
            packageName = "com.activision.callofduty.warzone",
            displayName = "Call of Duty: Warzone Mobile",
            category = "Battle Royale / FPS",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Heavy GPU & RAM title. Use 70-80% render scale on mid-range Mali GPUs to reduce throttling."
        ),
        KnownGameEntry(
            packageName = "com.activision.callofduty.shooter",
            displayName = "Call of Duty: Mobile",
            category = "Shooter / FPS",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Prioritize higher Frame Rate over Very High graphics inside the official Audio & Graphics menu."
        ),
        KnownGameEntry(
            packageName = "com.garena.game.codm",
            displayName = "Call of Duty: Mobile (Garena)",
            category = "Shooter / FPS",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Garena release. Balance Medium graphics with High/Max FPS for consistent frame pacing."
        ),
        KnownGameEntry(
            packageName = "com.tencent.ig",
            displayName = "PUBG Mobile",
            category = "Battle Royale",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Smooth graphics + Extreme/90 FPS delivers lowest input latency on Mali-G57 class GPUs."
        ),
        KnownGameEntry(
            packageName = "com.pubg.krmobile",
            displayName = "PUBG Mobile (KR)",
            category = "Battle Royale",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Korean client. Same official graphics menu behavior as global PUBG Mobile."
        ),
        KnownGameEntry(
            packageName = "com.pubg.imobile",
            displayName = "Battlegrounds Mobile India",
            category = "Battle Royale",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Disable shadows and anti-aliasing in-game when prioritizing sustained FPS."
        ),
        KnownGameEntry(
            packageName = "com.vng.pubgmobile",
            displayName = "PUBG Mobile (VN)",
            category = "Battle Royale",
            maxKnownFps = 90,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Vietnamese client. Prefer Smooth/Balanced presets for long sessions."
        ),
        KnownGameEntry(
            packageName = "com.rekoo.pubgm",
            displayName = "PUBG Mobile (TW)",
            category = "Battle Royale",
            maxKnownFps = 90,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Taiwan client. Monitor battery temperature closely at 90 FPS."
        ),
        KnownGameEntry(
            packageName = "com.pubg.newstate",
            displayName = "PUBG: New State",
            category = "Battle Royale",
            maxKnownFps = 90,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Vulkan backend recommended inside official settings when supported by device drivers."
        ),
        KnownGameEntry(
            packageName = "com.epicgames.fortnite",
            displayName = "Fortnite",
            category = "Battle Royale",
            maxKnownFps = 90,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Use 70-85% 3D Resolution on 2560x1600 displays for smoother GPU throughput."
        ),
        KnownGameEntry(
            packageName = "com.dts.freefireth",
            displayName = "Free Fire",
            category = "Battle Royale",
            maxKnownFps = 60,
            supportsUltraTextures = false,
            supportsHighShadows = true,
            notes = "Lightweight title; runs smoothly at 60 FPS with Standard or Ultra graphics on 8GB RAM devices."
        ),
        KnownGameEntry(
            packageName = "com.dts.freefiremax",
            displayName = "Free Fire MAX",
            category = "Battle Royale",
            maxKnownFps = 90,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Disable High Resolution or Shadows during long sessions if device warms up."
        ),
        KnownGameEntry(
            packageName = "com.mojang.minecraftpe",
            displayName = "Minecraft",
            category = "Sandbox",
            maxKnownFps = 120,
            supportsUltraTextures = false,
            supportsHighShadows = false,
            notes = "Render distance (8-12 chunks) impacts CPU & RAM more than texture resolution."
        ),
        KnownGameEntry(
            packageName = "com.rockstargames.gtasa",
            displayName = "GTA: San Andreas",
            category = "Action / Open World",
            maxKnownFps = 60,
            supportsUltraTextures = false,
            supportsHighShadows = true,
            notes = "Set Resolution to 75-100%, Visual Effects Medium-High, and Reflections Low for stable 60 FPS."
        ),
        KnownGameEntry(
            packageName = "com.netflix.NGP.GTASanAndreas",
            displayName = "GTA: San Andreas (Definitive)",
            category = "Action / Open World",
            maxKnownFps = 60,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Definitive Edition is significantly heavier than classic; reduce resolution slider for stability."
        ),
        KnownGameEntry(
            packageName = "com.miHoYo.GenshinImpact",
            displayName = "Genshin Impact",
            category = "Action RPG",
            maxKnownFps = 60,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Very GPU intensive. Recommend Low-Medium graphics with Motion Blur Off on Mali-G57 MC2."
        ),
        KnownGameEntry(
            packageName = "com.HoYoverse.hkrpgoversea",
            displayName = "Honkai: Star Rail",
            category = "Turn-Based RPG",
            maxKnownFps = 60,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Set Rendering Quality to Medium and Shadow Quality to Low for cool tablet sessions."
        ),
        KnownGameEntry(
            packageName = "com.gameloft.android.ANMP.GloftA9HM",
            displayName = "Asphalt Legends Unite",
            category = "Racing",
            maxKnownFps = 60,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Use Default/Performance visual mode for smooth race frame times."
        ),
        KnownGameEntry(
            packageName = "com.mobile.legends",
            displayName = "Mobile Legends: Bang Bang",
            category = "MOBA",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Medium graphics with High Frame Rate supports competitive team-fight clarity."
        ),
        KnownGameEntry(
            packageName = "com.riotgames.league.wildrift",
            displayName = "League of Legends: Wild Rift",
            category = "MOBA",
            maxKnownFps = 120,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "High/60 FPS or Medium/90 FPS depending on display refresh rate."
        ),
        KnownGameEntry(
            packageName = "com.supercell.brawlstars",
            displayName = "Brawl Stars",
            category = "Arena / Action",
            maxKnownFps = 120,
            supportsUltraTextures = false,
            supportsHighShadows = false,
            notes = "Lightweight title; runs easily at native refresh rate."
        ),
        KnownGameEntry(
            packageName = "com.roblox.client",
            displayName = "Roblox",
            category = "Platform / Sandbox",
            maxKnownFps = 60,
            supportsUltraTextures = false,
            supportsHighShadows = true,
            notes = "Use Manual Graphics Quality (4-6 bars) for predictable stability across experiences."
        ),
        KnownGameEntry(
            packageName = "jp.konami.pesam",
            displayName = "eFootball",
            category = "Sports",
            maxKnownFps = 60,
            supportsUltraTextures = true,
            supportsHighShadows = true,
            notes = "Standard graphics + 60 FPS recommended on mid-range tablets."
        ),
        KnownGameEntry(
            packageName = "com.ea.games.r3_row",
            displayName = "Real Racing 3",
            category = "Racing",
            maxKnownFps = 60,
            supportsUltraTextures = false,
            supportsHighShadows = false,
            notes = "Matches device native resolution cleanly at 60 FPS."
        )
    )

    private val byPackage: Map<String, KnownGameEntry> = entries.associateBy { it.packageName }

    fun find(packageName: String): KnownGameEntry? = byPackage[packageName]

    fun isKnown(packageName: String): Boolean = byPackage.containsKey(packageName)
}
