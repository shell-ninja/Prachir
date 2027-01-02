package com.prachir.data

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.prachir.R
import java.util.Locale

enum class CatalogCategory {
    GAME,
    SHORT_VIDEO
}

data class CatalogAppEntry(
    val packageName: String,
    val label: String,
    val category: CatalogCategory,
    val iconSlug: String
)

/**
 * Curated catalog of popular games and short-form / Reels apps shown in App Blocker
 * even before they are installed, with bundled exact app icons so users can pre-block
 * specific titles without blocking the entire Play Store.
 */
object PopularAppCatalog {

    val ENTRIES: List<CatalogAppEntry> = listOf(
        // Popular Games
        CatalogAppEntry("com.tencent.ig", "PUBG MOBILE", CatalogCategory.GAME, "pubg_mobile"),
        CatalogAppEntry("com.pubg.imobile", "BGMI", CatalogCategory.GAME, "bgmi"),
        CatalogAppEntry("com.pubg.krmobile", "PUBG MOBILE KR", CatalogCategory.GAME, "pubg_kr"),
        CatalogAppEntry("com.dts.freefireth", "Free Fire", CatalogCategory.GAME, "free_fire"),
        CatalogAppEntry("com.dts.freefiremax", "Free Fire MAX", CatalogCategory.GAME, "free_fire_max"),
        CatalogAppEntry("com.mobile.legends", "Mobile Legends: Bang Bang", CatalogCategory.GAME, "mobile_legends"),
        CatalogAppEntry("com.activision.callofduty.shooter", "Call of Duty: Mobile", CatalogCategory.GAME, "cod_mobile"),
        CatalogAppEntry("com.garena.game.codm", "Call of Duty: Mobile (Garena)", CatalogCategory.GAME, "cod_mobile"),
        CatalogAppEntry("com.roblox.client", "Roblox", CatalogCategory.GAME, "roblox"),
        CatalogAppEntry("com.supercell.brawlstars", "Brawl Stars", CatalogCategory.GAME, "brawl_stars"),
        CatalogAppEntry("com.supercell.clashofclans", "Clash of Clans", CatalogCategory.GAME, "clash_of_clans"),
        CatalogAppEntry("com.supercell.clashroyale", "Clash Royale", CatalogCategory.GAME, "clash_royale"),
        CatalogAppEntry("jp.konami.pesam", "eFootball", CatalogCategory.GAME, "efootball"),
        CatalogAppEntry("com.ea.gp.fifamobile", "EA SPORTS FC Mobile", CatalogCategory.GAME, "fc_mobile"),
        CatalogAppEntry("com.firsttouchgames.dls7", "Dream League Soccer", CatalogCategory.GAME, "dream_league_soccer"),
        CatalogAppEntry("com.miHoYo.GenshinImpact", "Genshin Impact", CatalogCategory.GAME, "genshin_impact"),
        CatalogAppEntry("com.mojang.minecraftpe", "Minecraft", CatalogCategory.GAME, "minecraft"),
        CatalogAppEntry("com.innersloth.spacemafia", "Among Us", CatalogCategory.GAME, "among_us"),
        CatalogAppEntry("com.kiloo.subwaysurf", "Subway Surfers", CatalogCategory.GAME, "subway_surfers"),
        CatalogAppEntry("com.king.candycrushsaga", "Candy Crush Saga", CatalogCategory.GAME, "candy_crush"),
        CatalogAppEntry("com.miniclip.eightballpool", "8 Ball Pool", CatalogCategory.GAME, "eight_ball_pool"),
        CatalogAppEntry("com.miniclip.carrom", "Carrom Pool", CatalogCategory.GAME, "carrom_pool"),
        CatalogAppEntry("com.ludo.king", "Ludo King", CatalogCategory.GAME, "ludo_king"),
        CatalogAppEntry("com.kitkagames.fallbuddies", "Stumble Guys", CatalogCategory.GAME, "stumble_guys"),
        CatalogAppEntry("com.levelinfinite.sgameGlobal", "Honor of Kings", CatalogCategory.GAME, "honor_of_kings"),

        // TikTok, Likee & Short-Form / Reels Apps
        CatalogAppEntry("com.zhiliaoapp.musically", "TikTok", CatalogCategory.SHORT_VIDEO, "tiktok"),
        CatalogAppEntry("com.ss.android.ugc.trill", "TikTok (Asia / Global)", CatalogCategory.SHORT_VIDEO, "tiktok_global"),
        CatalogAppEntry("com.zhiliaoapp.musically.go", "TikTok Lite", CatalogCategory.SHORT_VIDEO, "tiktok_lite"),
        CatalogAppEntry("com.ss.android.ugc.trill.go", "TikTok Lite (Asia)", CatalogCategory.SHORT_VIDEO, "tiktok_lite"),
        CatalogAppEntry("video.like", "Likee", CatalogCategory.SHORT_VIDEO, "likee"),
        CatalogAppEntry("video.like.lite", "Likee Lite", CatalogCategory.SHORT_VIDEO, "likee_lite"),
        CatalogAppEntry("com.kwai.bulldog", "SnackVideo", CatalogCategory.SHORT_VIDEO, "snackvideo"),
        CatalogAppEntry("com.kwai.video", "Kwai", CatalogCategory.SHORT_VIDEO, "kwai"),
        CatalogAppEntry("com.snapchat.android", "Snapchat", CatalogCategory.SHORT_VIDEO, "snapchat"),
        CatalogAppEntry("in.mohalla.video", "Moj", CatalogCategory.SHORT_VIDEO, "moj"),
        CatalogAppEntry("in.mohalla.sharechat", "ShareChat", CatalogCategory.SHORT_VIDEO, "sharechat"),
        CatalogAppEntry("com.eterno.shortvideos", "Josh", CatalogCategory.SHORT_VIDEO, "josh"),
        CatalogAppEntry("io.chingari.app", "Chingari", CatalogCategory.SHORT_VIDEO, "chingari"),
        CatalogAppEntry("com.xingin.xhs", "rednote", CatalogCategory.SHORT_VIDEO, "rednote"),
        CatalogAppEntry("com.vk.clips", "VK Clips", CatalogCategory.SHORT_VIDEO, "vk_clips"),
        CatalogAppEntry("com.instagram.android", "Instagram", CatalogCategory.SHORT_VIDEO, "instagram"),
        CatalogAppEntry("com.instagram.lite", "Instagram Lite", CatalogCategory.SHORT_VIDEO, "instagram_lite"),
        CatalogAppEntry("com.facebook.katana", "Facebook", CatalogCategory.SHORT_VIDEO, "facebook"),
        CatalogAppEntry("com.facebook.lite", "Facebook Lite", CatalogCategory.SHORT_VIDEO, "facebook_lite"),
        CatalogAppEntry("com.google.android.youtube", "YouTube", CatalogCategory.SHORT_VIDEO, "youtube")
    )

    private val byPackageLower: Map<String, CatalogAppEntry> =
        ENTRIES.associateBy { it.packageName.lowercase(Locale.ROOT) }

    fun findByPackage(rawPkg: String?): CatalogAppEntry? {
        val clean = rawPkg?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return if (clean.isEmpty()) null else byPackageLower[clean]
    }

    fun findLabel(rawPkg: String?): String? = findByPackage(rawPkg)?.label

    fun isGamePackage(rawPkg: String?): Boolean = findByPackage(rawPkg)?.category == CatalogCategory.GAME

    fun isShortFormPackage(rawPkg: String?): Boolean = findByPackage(rawPkg)?.category == CatalogCategory.SHORT_VIDEO

    fun iconResIdForSlug(slug: String): Int = when (slug) {
        "pubg_mobile" -> R.drawable.ic_catalog_pubg_mobile
        "bgmi" -> R.drawable.ic_catalog_bgmi
        "pubg_kr" -> R.drawable.ic_catalog_pubg_kr
        "free_fire" -> R.drawable.ic_catalog_free_fire
        "free_fire_max" -> R.drawable.ic_catalog_free_fire_max
        "mobile_legends" -> R.drawable.ic_catalog_mobile_legends
        "cod_mobile" -> R.drawable.ic_catalog_cod_mobile
        "roblox" -> R.drawable.ic_catalog_roblox
        "brawl_stars" -> R.drawable.ic_catalog_brawl_stars
        "clash_of_clans" -> R.drawable.ic_catalog_clash_of_clans
        "clash_royale" -> R.drawable.ic_catalog_clash_royale
        "efootball" -> R.drawable.ic_catalog_efootball
        "fc_mobile" -> R.drawable.ic_catalog_fc_mobile
        "dream_league_soccer" -> R.drawable.ic_catalog_dream_league_soccer
        "genshin_impact" -> R.drawable.ic_catalog_genshin_impact
        "minecraft" -> R.drawable.ic_catalog_minecraft
        "among_us" -> R.drawable.ic_catalog_among_us
        "subway_surfers" -> R.drawable.ic_catalog_subway_surfers
        "candy_crush" -> R.drawable.ic_catalog_candy_crush
        "eight_ball_pool" -> R.drawable.ic_catalog_eight_ball_pool
        "carrom_pool" -> R.drawable.ic_catalog_carrom_pool
        "ludo_king" -> R.drawable.ic_catalog_ludo_king
        "stumble_guys" -> R.drawable.ic_catalog_stumble_guys
        "honor_of_kings" -> R.drawable.ic_catalog_honor_of_kings
        "tiktok" -> R.drawable.ic_catalog_tiktok
        "tiktok_global" -> R.drawable.ic_catalog_tiktok_global
        "tiktok_lite" -> R.drawable.ic_catalog_tiktok_lite
        "likee" -> R.drawable.ic_catalog_likee
        "likee_lite" -> R.drawable.ic_catalog_likee_lite
        "snackvideo" -> R.drawable.ic_catalog_snackvideo
        "kwai" -> R.drawable.ic_catalog_kwai
        "snapchat" -> R.drawable.ic_catalog_snapchat
        "moj" -> R.drawable.ic_catalog_moj
        "sharechat" -> R.drawable.ic_catalog_sharechat
        "josh" -> R.drawable.ic_catalog_josh
        "chingari" -> R.drawable.ic_catalog_chingari
        "rednote" -> R.drawable.ic_catalog_rednote
        "vk_clips" -> R.drawable.ic_catalog_vk_clips
        "instagram" -> R.drawable.ic_catalog_instagram
        "instagram_lite" -> R.drawable.ic_catalog_instagram_lite
        "facebook" -> R.drawable.ic_catalog_facebook
        "facebook_lite" -> R.drawable.ic_catalog_facebook_lite
        "youtube" -> R.drawable.ic_catalog_youtube
        else -> 0
    }

    fun iconResIdForPackage(rawPkg: String?): Int {
        val entry = findByPackage(rawPkg) ?: return 0
        return iconResIdForSlug(entry.iconSlug)
    }

    fun loadDrawable(context: Context, iconResId: Int): Drawable? {
        if (iconResId == 0) return null
        return runCatching { ContextCompat.getDrawable(context, iconResId) }.getOrNull()
    }
}
