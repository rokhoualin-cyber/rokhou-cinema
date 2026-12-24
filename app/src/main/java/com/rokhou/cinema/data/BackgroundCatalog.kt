package com.rokhou.cinema.data

import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import com.rokhou.cinema.R
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.model.LocalizedText

data class BackgroundPreset(
    val id: String,
    val section: BackgroundSection,
    val name: LocalizedText,
    val drawableRes: Int,
    val tintColor: Color,
    val glowColor: Color,
    val glowAlignment: Alignment = Alignment.TopEnd,
    val silverBeamAlpha: Float = 0.14f,
    val scrimAlpha: Float = 0.62f,
    val saturation: Float = 0.92f,
)

/**
 * Curated collection of 35 original cinematic backgrounds (5 per section across all 7 themes).
 * Combines 11 compressed 1280x720 original raster drawables with distinct lighting,
 * color grading, volumetric glow angles, and atmospheric silver/gold beam presets.
 */
object BackgroundCatalog {
    const val ROTATION_INTERVAL_MS: Long = 60_000L

    private val bySection: Map<BackgroundSection, List<BackgroundPreset>> = mapOf(
        BackgroundSection.HOME to listOf(
            BackgroundPreset(
                id = "home_royal_lounge",
                section = BackgroundSection.HOME,
                name = LocalizedText("الردهة الملكية", "Salon Royal", "Royal Lounge"),
                drawableRes = R.drawable.img_bg_home_lounge,
                tintColor = Color(0x28E8B44A),
                glowColor = Color(0x38E8B44A),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.56f,
            ),
            BackgroundPreset(
                id = "home_golden_theater",
                section = BackgroundSection.HOME,
                name = LocalizedText("قاعة الذهب", "Salle d'Or", "Golden Hall"),
                drawableRes = R.drawable.img_splash_cinema,
                tintColor = Color(0x28D49A3A),
                glowColor = Color(0x36F6D485),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.60f,
            ),
            BackgroundPreset(
                id = "home_midnight_noir",
                section = BackgroundSection.HOME,
                name = LocalizedText("أضواء نوار", "Lumières Noir", "Noir Skyline"),
                drawableRes = R.drawable.img_hero_noir,
                tintColor = Color(0x301B2942),
                glowColor = Color(0x30C8D0DF),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.18f,
                scrimAlpha = 0.62f,
            ),
            BackgroundPreset(
                id = "home_desert_mirage",
                section = BackgroundSection.HOME,
                name = LocalizedText("سراب الذهب", "Mirage Doré", "Golden Mirage"),
                drawableRes = R.drawable.img_hero_desert,
                tintColor = Color(0x34B87624),
                glowColor = Color(0x34E8B44A),
                glowAlignment = Alignment.BottomEnd,
                silverBeamAlpha = 0.10f,
                scrimAlpha = 0.64f,
            ),
            BackgroundPreset(
                id = "home_orbital_silver",
                section = BackgroundSection.HOME,
                name = LocalizedText("أفق فضي", "Horizon Argent", "Silver Horizon"),
                drawableRes = R.drawable.img_hero_scifi,
                tintColor = Color(0x301A283A),
                glowColor = Color(0x34A7C0E8),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.20f,
                scrimAlpha = 0.62f,
            ),
        ),
        BackgroundSection.LIVE to listOf(
            BackgroundPreset(
                id = "live_broadcast_hub",
                section = BackgroundSection.LIVE,
                name = LocalizedText("استوديو البث", "Studio Direct", "Broadcast Hub"),
                drawableRes = R.drawable.img_bg_live_studio,
                tintColor = Color(0x281D2B48),
                glowColor = Color(0x34E8B44A),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.18f,
                scrimAlpha = 0.64f,
            ),
            BackgroundPreset(
                id = "live_control_silver",
                section = BackgroundSection.LIVE,
                name = LocalizedText("غرفة التحكم", "Régie Argent", "Silver Control"),
                drawableRes = R.drawable.img_bg_live_studio,
                tintColor = Color(0x40122038),
                glowColor = Color(0x32C8D0DF),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.22f,
                scrimAlpha = 0.66f,
                saturation = 0.45f,
            ),
            BackgroundPreset(
                id = "live_newsroom_red",
                section = BackgroundSection.LIVE,
                name = LocalizedText("نبض الأخبار", "Édition Live", "Live Pulse"),
                drawableRes = R.drawable.img_bg_live_studio,
                tintColor = Color(0x304B151D),
                glowColor = Color(0x30E04343),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.12f,
                scrimAlpha = 0.68f,
            ),
            BackgroundPreset(
                id = "live_night_global",
                section = BackgroundSection.LIVE,
                name = LocalizedText("أفق عالمي", "Horizon Mondial", "Global Feed"),
                drawableRes = R.drawable.img_hero_scifi,
                tintColor = Color(0x36111B2E),
                glowColor = Color(0x30E8B44A),
                glowAlignment = Alignment.BottomStart,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.68f,
            ),
            BackgroundPreset(
                id = "live_gold_lounge",
                section = BackgroundSection.LIVE,
                name = LocalizedText("شاشة كبرى", "Grand Écran", "Prime Signal"),
                drawableRes = R.drawable.img_bg_home_lounge,
                tintColor = Color(0x32141E30),
                glowColor = Color(0x2EF6D485),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.70f,
            ),
        ),
        BackgroundSection.MOVIES to listOf(
            BackgroundPreset(
                id = "movies_imax_gold",
                section = BackgroundSection.MOVIES,
                name = LocalizedText("قاعة آيماكس", "Théâtre IMAX", "IMAX Gold"),
                drawableRes = R.drawable.img_bg_movies_theater,
                tintColor = Color(0x28D49E3B),
                glowColor = Color(0x3AF6D485),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.60f,
            ),
            BackgroundPreset(
                id = "movies_velvet_crimson",
                section = BackgroundSection.MOVIES,
                name = LocalizedText("مخمل قرمزي", "Velours Carmin", "Crimson Velvet"),
                drawableRes = R.drawable.img_bg_movies_theater,
                tintColor = Color(0x3C4A121C),
                glowColor = Color(0x32C94444),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.12f,
                scrimAlpha = 0.64f,
            ),
            BackgroundPreset(
                id = "movies_classic_reel",
                section = BackgroundSection.MOVIES,
                name = LocalizedText("شريط كلاسيكي", "Bobine Classique", "Silver Reel"),
                drawableRes = R.drawable.img_splash_cinema,
                tintColor = Color(0x30141720),
                glowColor = Color(0x32C8D0DF),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.20f,
                scrimAlpha = 0.64f,
                saturation = 0.35f,
            ),
            BackgroundPreset(
                id = "movies_desert_epic",
                section = BackgroundSection.MOVIES,
                name = LocalizedText("ملحمة الصحراء", "Épopée Désert", "Desert Epic"),
                drawableRes = R.drawable.img_hero_desert,
                tintColor = Color(0x366B3E14),
                glowColor = Color(0x32E8B44A),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.10f,
                scrimAlpha = 0.66f,
            ),
            BackgroundPreset(
                id = "movies_noir_premiere",
                section = BackgroundSection.MOVIES,
                name = LocalizedText("عرض أول", "Avant-Première", "Noir Premiere"),
                drawableRes = R.drawable.img_hero_noir,
                tintColor = Color(0x34121926),
                glowColor = Color(0x30F6D485),
                glowAlignment = Alignment.BottomEnd,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.66f,
            ),
        ),
        BackgroundSection.SERIES to listOf(
            BackgroundPreset(
                id = "series_rain_balcony",
                section = BackgroundSection.SERIES,
                name = LocalizedText("شرفة المطر", "Balcon de Pluie", "Rainy Balcony"),
                drawableRes = R.drawable.img_bg_series_noir,
                tintColor = Color(0x281B2638),
                glowColor = Color(0x30C8D0DF),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.18f,
                scrimAlpha = 0.62f,
            ),
            BackgroundPreset(
                id = "series_amber_drama",
                section = BackgroundSection.SERIES,
                name = LocalizedText("دراما عنبرية", "Drame Ambré", "Amber Drama"),
                drawableRes = R.drawable.img_bg_series_noir,
                tintColor = Color(0x3C4B3212),
                glowColor = Color(0x38E8B44A),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.12f,
                scrimAlpha = 0.66f,
            ),
            BackgroundPreset(
                id = "series_prestige_noir",
                section = BackgroundSection.SERIES,
                name = LocalizedText("ليل السرد", "Nuit Prestige", "Prestige Night"),
                drawableRes = R.drawable.img_hero_noir,
                tintColor = Color(0x34181E2E),
                glowColor = Color(0x2CE8B44A),
                glowAlignment = Alignment.BottomCenter,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.68f,
            ),
            BackgroundPreset(
                id = "series_silver_mist",
                section = BackgroundSection.SERIES,
                name = LocalizedText("ضباب فضي", "Brume d'Argent", "Silver Mist"),
                drawableRes = R.drawable.img_hero_scifi,
                tintColor = Color(0x3C172233),
                glowColor = Color(0x32C8D0DF),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.22f,
                scrimAlpha = 0.68f,
                saturation = 0.50f,
            ),
            BackgroundPreset(
                id = "series_velvet_salon",
                section = BackgroundSection.SERIES,
                name = LocalizedText("موسم جديد", "Nouvelle Saison", "Season Lounge"),
                drawableRes = R.drawable.img_bg_home_lounge,
                tintColor = Color(0x34281E3A),
                glowColor = Color(0x30A78BFA),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.68f,
            ),
        ),
        BackgroundSection.SPORTS to listOf(
            BackgroundPreset(
                id = "sports_floodlight_arena",
                section = BackgroundSection.SPORTS,
                name = LocalizedText("ملعب الأضواء", "Stade Nocturne", "Floodlight Arena"),
                drawableRes = R.drawable.img_bg_sports_stadium,
                tintColor = Color(0x240F3A26),
                glowColor = Color(0x36E8B44A),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.18f,
                scrimAlpha = 0.62f,
            ),
            BackgroundPreset(
                id = "sports_champions_gold",
                section = BackgroundSection.SPORTS,
                name = LocalizedText("ليلة الأبطال", "Nuit des Champions", "Champions Gold"),
                drawableRes = R.drawable.img_bg_sports_stadium,
                tintColor = Color(0x3C47330E),
                glowColor = Color(0x3CF6D485),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.66f,
            ),
            BackgroundPreset(
                id = "sports_silver_pitch",
                section = BackgroundSection.SPORTS,
                name = LocalizedText("أرضية فضية", "Pelouse Argent", "Silver Pitch"),
                drawableRes = R.drawable.img_bg_sports_stadium,
                tintColor = Color(0x380E1E36),
                glowColor = Color(0x36C8D0DF),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.22f,
                scrimAlpha = 0.66f,
                saturation = 0.45f,
            ),
            BackgroundPreset(
                id = "sports_emerald_derby",
                section = BackgroundSection.SPORTS,
                name = LocalizedText("ديربي الزمرد", "Derby Émeraude", "Emerald Derby"),
                drawableRes = R.drawable.img_bg_sports_stadium,
                tintColor = Color(0x400A4230),
                glowColor = Color(0x3422A06B),
                glowAlignment = Alignment.BottomCenter,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.66f,
            ),
            BackgroundPreset(
                id = "sports_broadcast_deck",
                section = BackgroundSection.SPORTS,
                name = LocalizedText("منصة التعليق", "Plateau Sport", "Sport Desk"),
                drawableRes = R.drawable.img_bg_live_studio,
                tintColor = Color(0x38113426),
                glowColor = Color(0x30E8B44A),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.68f,
            ),
        ),
        BackgroundSection.MUSIC to listOf(
            BackgroundPreset(
                id = "music_gold_symphony",
                section = BackgroundSection.MUSIC,
                name = LocalizedText("أوركسترا الذهب", "Symphonie Or", "Golden Symphony"),
                drawableRes = R.drawable.img_bg_music_concert,
                tintColor = Color(0x28D49E3B),
                glowColor = Color(0x3CF6D485),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.20f,
                scrimAlpha = 0.60f,
            ),
            BackgroundPreset(
                id = "music_silver_stage",
                section = BackgroundSection.MUSIC,
                name = LocalizedText("مسرح فضي", "Scène Argent", "Silver Stage"),
                drawableRes = R.drawable.img_bg_music_concert,
                tintColor = Color(0x3C142038),
                glowColor = Color(0x38C8D0DF),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.24f,
                scrimAlpha = 0.64f,
                saturation = 0.40f,
            ),
            BackgroundPreset(
                id = "music_velvet_jazz",
                section = BackgroundSection.MUSIC,
                name = LocalizedText("مخمل الجاز", "Velours Jazz", "Velvet Jazz"),
                drawableRes = R.drawable.img_bg_music_concert,
                tintColor = Color(0x4038142E),
                glowColor = Color(0x34D4608C),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.66f,
            ),
            BackgroundPreset(
                id = "music_midnight_acoustics",
                section = BackgroundSection.MUSIC,
                name = LocalizedText("صوت الليل", "Acoustique Nuit", "Night Acoustics"),
                drawableRes = R.drawable.img_bg_home_lounge,
                tintColor = Color(0x362C1E42),
                glowColor = Color(0x30E8B44A),
                glowAlignment = Alignment.BottomEnd,
                silverBeamAlpha = 0.14f,
                scrimAlpha = 0.68f,
            ),
            BackgroundPreset(
                id = "music_spotlight_encore",
                section = BackgroundSection.MUSIC,
                name = LocalizedText("إضاءة الختام", "Rappel Lumière", "Spotlight Encore"),
                drawableRes = R.drawable.img_bg_music_concert,
                tintColor = Color(0x38122836),
                glowColor = Color(0x3460A5FA),
                glowAlignment = Alignment.BottomCenter,
                silverBeamAlpha = 0.22f,
                scrimAlpha = 0.66f,
            ),
        ),
        BackgroundSection.SETTINGS to listOf(
            BackgroundPreset(
                id = "settings_obsidian_louvers",
                section = BackgroundSection.SETTINGS,
                name = LocalizedText("معدن أوبسيديان", "Obsidienne", "Obsidian Louvers"),
                drawableRes = R.drawable.img_bg_settings_luxury,
                tintColor = Color(0x20E8B44A),
                glowColor = Color(0x2EE8B44A),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.12f,
                scrimAlpha = 0.68f,
            ),
            BackgroundPreset(
                id = "settings_titanium_minimal",
                section = BackgroundSection.SETTINGS,
                name = LocalizedText("تيتانيوم هادئ", "Titane Minimal", "Titanium Minimal"),
                drawableRes = R.drawable.img_bg_settings_luxury,
                tintColor = Color(0x3C141C2A),
                glowColor = Color(0x2EC8D0DF),
                glowAlignment = Alignment.TopStart,
                silverBeamAlpha = 0.16f,
                scrimAlpha = 0.72f,
                saturation = 0.30f,
            ),
            BackgroundPreset(
                id = "settings_warm_bronze",
                section = BackgroundSection.SETTINGS,
                name = LocalizedText("برونز دافئ", "Bronze Chaud", "Warm Bronze"),
                drawableRes = R.drawable.img_bg_settings_luxury,
                tintColor = Color(0x383A2610),
                glowColor = Color(0x30F6D485),
                glowAlignment = Alignment.BottomEnd,
                silverBeamAlpha = 0.10f,
                scrimAlpha = 0.72f,
            ),
            BackgroundPreset(
                id = "settings_quiet_cinema",
                section = BackgroundSection.SETTINGS,
                name = LocalizedText("سينما هادئة", "Cinéma Calme", "Quiet Cinema"),
                drawableRes = R.drawable.img_bg_movies_theater,
                tintColor = Color(0x420C1018),
                glowColor = Color(0x24C8D0DF),
                glowAlignment = Alignment.TopCenter,
                silverBeamAlpha = 0.10f,
                scrimAlpha = 0.78f,
            ),
            BackgroundPreset(
                id = "settings_night_balcony",
                section = BackgroundSection.SETTINGS,
                name = LocalizedText("شرفة الليل", "Balcon Nocturne", "Night Horizon"),
                drawableRes = R.drawable.img_bg_series_noir,
                tintColor = Color(0x40101624),
                glowColor = Color(0x26E8B44A),
                glowAlignment = Alignment.TopEnd,
                silverBeamAlpha = 0.12f,
                scrimAlpha = 0.76f,
            ),
        ),
    )

    fun presetsFor(section: BackgroundSection): List<BackgroundPreset> =
        bySection[section] ?: bySection.getValue(BackgroundSection.HOME)

    fun sectionLabel(section: BackgroundSection): LocalizedText = when (section) {
        BackgroundSection.HOME -> LocalizedText("الرئيسية", "Accueil", "Home")
        BackgroundSection.LIVE -> LocalizedText("البث المباشر", "Live TV", "Live TV")
        BackgroundSection.MOVIES -> LocalizedText("الأفلام", "Films", "Movies")
        BackgroundSection.SERIES -> LocalizedText("المسلسلات", "Séries", "Series")
        BackgroundSection.SPORTS -> LocalizedText("الرياضة", "Sport", "Sports")
        BackgroundSection.MUSIC -> LocalizedText("الموسيقى", "Musique", "Music")
        BackgroundSection.SETTINGS -> LocalizedText("الإعدادات", "Paramètres", "Settings")
    }

    /**
     * Picks a guaranteed non-repeating next index whenever size > 1.
     */
    fun nextIndex(currentIndex: Int, size: Int): Int {
        if (size <= 1) return 0
        return (currentIndex.coerceAtLeast(0) + 1) % size
    }

    fun resolvePreset(
        section: BackgroundSection,
        manualId: String?,
        autoIndex: Int,
    ): BackgroundPreset {
        val list = presetsFor(section)
        if (!manualId.isNullOrBlank()) {
            list.firstOrNull { it.id == manualId }?.let { return it }
        }
        val safeIdx = ((autoIndex % list.size) + list.size) % list.size
        return list[safeIdx]
    }

    fun nextPresetForPreload(
        section: BackgroundSection,
        manualId: String?,
        autoIndex: Int,
    ): BackgroundPreset? {
        if (!manualId.isNullOrBlank()) return null
        val list = presetsFor(section)
        if (list.size <= 1) return null
        return list[nextIndex(autoIndex, list.size)]
    }
}
