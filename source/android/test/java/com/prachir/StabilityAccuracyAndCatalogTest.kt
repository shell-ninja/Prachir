package com.prachir

import com.prachir.data.CatalogCategory
import com.prachir.data.EncryptedBlocklistLoader
import com.prachir.data.PopularAppCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream

class StabilityAccuracyAndCatalogTest {

    private fun openAsset(name: String): File {
        val candidates = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Missing encrypted asset $name in ${File(".").absolutePath}")
    }

    @Test
    fun permissionControllerAndGamesAndStreamingApps_neverClassifiedAsSettings() {
        val nonSettingsApps = listOf(
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.coolgame.settingsui",
            "com.video.settingsplayer",
            "com.freezer.cooking.game",
            "com.lool.arcade.game",
            "com.scorpio.shooter",
            "com.tencent.ig",
            "com.dts.freefireth",
            "com.netflix.mediaclient",
            "org.videolan.vlc"
        )
        for (pkg in nonSettingsApps) {
            assertFalse(
                "$pkg must NOT match isSettingsPackagePure",
                OemPackageResolver.isSettingsPackagePure(pkg)
            )
            assertFalse(
                "$pkg must NOT match isSettingsLockTargetPackage",
                TamperKickDispatcher.isSettingsLockTargetPackage(pkg)
            )
            assertFalse(
                "$pkg must NOT match isFocusLockedSettingsPackagePure",
                SystemExemptions.isFocusLockedSettingsPackagePure(pkg)
            )
        }
    }

    @Test
    fun oemGameTurboAndVideoToolboxOverlays_doNotKickGamesOrVideoStreamingApps() {
        val overlayHosts = listOf(
            "com.miui.securitycenter",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
            "com.transsion.phonemaster"
        )
        val foregroundGamesAndPlayers = listOf(
            "com.tencent.ig",
            "com.dts.freefireth",
            "com.netflix.mediaclient",
            "org.videolan.vlc",
            "com.google.android.youtube"
        )

        for (overlayPkg in overlayHosts) {
            for (fgApp in foregroundGamesAndPlayers) {
                val decision = TamperKickDispatcher.evaluateDualSourceSettingsLockGate(
                    isScreenInteractive = true,
                    isKeyguardLocked = false,
                    isProtectionActive = true,
                    isSettingsLockActive = true,
                    isPhoneLockoutActive = false,
                    eventPackage = overlayPkg,
                    activeRootPackage = fgApp,
                    nowElapsedMs = 100_000L,
                    lastDirectHomeElapsedMs = 0L
                )
                assertFalse(
                    "Overlay $overlayPkg over foreground app $fgApp must NOT kick as Settings app",
                    decision.shouldKickAndConsumeEvent
                )
            }

            // Directly opening the OEM security/settings app itself MUST still kick during Settings Lock
            val directDecision = TamperKickDispatcher.evaluateDualSourceSettingsLockGate(
                isScreenInteractive = true,
                isKeyguardLocked = false,
                isProtectionActive = true,
                isSettingsLockActive = true,
                isPhoneLockoutActive = false,
                eventPackage = overlayPkg,
                activeRootPackage = overlayPkg,
                nowElapsedMs = 100_000L,
                lastDirectHomeElapsedMs = 0L
            )
            assertTrue(
                "Opening $overlayPkg directly during active Settings Lock MUST still kick",
                directDecision.shouldKickAndConsumeEvent
            )
        }
    }

    @Test
    fun keywordPrecision_allowsBenignCamFacialAndNameSubstrings_blocksRealAdultTerms() {
        val blkFile = openAsset("bl_k.enc")
        val rawKeywords = FileInputStream(blkFile).use { EncryptedBlocklistLoader.decryptLinesFromStream(it) }
        val kwSet = rawKeywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

        assertFalse("Standalone 'cam' must not ship in bl_k.enc", "cam" in kwSet)
        assertFalse("Standalone 'facial' must not ship in bl_k.enc", "facial" in kwSet)
        assertTrue("Expected 'nude' in keyword rules", "nude" in kwSet)
        assertTrue("Expected 'cum facial' in keyword rules", "cum facial" in kwSet)
        assertTrue("Expected 'sex cam' in keyword rules", "sex cam" in kwSet)

        // Pass the full live ruleset + test standalone ambiguous tokens as custom keywords too
        val rulesWithLegacyEdge = kwSet + setOf("cam", "facial", "nude")

        // Benign false-positive cases must NEVER block
        val allowedTexts = listOf(
            "cam",
            "open cam now",
            "front cam settings",
            "security cam viewer",
            "facial",
            "facial unlock enabled",
            "facial recognition scan",
            "facial cleanser",
            "nudealy",
            "mr nudealy profile",
            "denude the landscape"
        )
        for (txt in allowedTexts) {
            assertNull(
                "Expected benign text '$txt' to be ALLOWED",
                EncryptedBlocklistLoader.findBlockedKeywordInText(txt.lowercase(), rulesWithLegacyEdge)
            )
        }

        // Benign hostnames must NEVER false-positive on ambiguous roots
        for (host in listOf("nudealy.com", "facialcare.example", "camhub.org")) {
            assertNull(
                "Expected benign host '$host' to be ALLOWED",
                EncryptedBlocklistLoader.findBlockedKeywordInHost(host, rulesWithLegacyEdge)
            )
        }

        // Genuine adult terms MUST remain blocked
        val blockedTexts = listOf(
            "nude",
            "sendnudes",
            "cum facial",
            "facial abuse",
            "sex cam",
            "porn cam",
            "camgirl",
            "pornhub"
        )
        for (txt in blockedTexts) {
            assertNotNull(
                "Expected adult text '$txt' to remain BLOCKED",
                EncryptedBlocklistLoader.findBlockedKeywordInText(txt.lowercase(), rulesWithLegacyEdge)
            )
        }
    }

    @Test
    fun popularAppCatalog_coversGamesAndReelsWithExactIcons() {
        val requiredGames = listOf(
            "com.tencent.ig",
            "com.pubg.imobile",
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.mobile.legends",
            "com.activision.callofduty.shooter",
            "com.roblox.client"
        )
        for (pkg in requiredGames) {
            assertTrue("Expected game package $pkg in catalog", PopularAppCatalog.isGamePackage(pkg))
            assertTrue("Expected non-zero icon for $pkg", PopularAppCatalog.iconResIdForPackage(pkg) != 0)
        }

        val requiredShortVideo = listOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically.go",
            "video.like",
            "video.like.lite",
            "com.kwai.bulldog",
            "com.kwai.video",
            "com.snapchat.android",
            "in.mohalla.video",
            "in.mohalla.sharechat",
            "com.eterno.shortvideos",
            "io.chingari.app",
            "com.xingin.xhs",
            "com.vk.clips"
        )
        for (pkg in requiredShortVideo) {
            assertTrue("Expected short-video package $pkg in catalog", PopularAppCatalog.isShortFormPackage(pkg))
            assertTrue("Expected non-zero icon for $pkg", PopularAppCatalog.iconResIdForPackage(pkg) != 0)
        }

        // Every catalog entry must have a non-blank label and a valid bundled drawable resource ID
        for (entry in PopularAppCatalog.ENTRIES) {
            assertTrue(entry.label.isNotBlank())
            assertTrue(
                "Missing drawable resource for ${entry.packageName} (${entry.iconSlug})",
                PopularAppCatalog.iconResIdForSlug(entry.iconSlug) != 0
            )
            assertEquals(
                entry.category == CatalogCategory.GAME,
                PopularAppCatalog.isGamePackage(entry.packageName)
            )
        }
    }
}
