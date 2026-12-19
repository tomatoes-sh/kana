package app.kana.learn.model

import android.content.Context
import androidx.annotation.DrawableRes

/**
 * Central manifest of every hand-drawn 2D thick-marker animal, zine scene,
 * chapter stamp, and keepsake emblem across kana v3.0.0.
 * Every asset ID is rendered natively at 120fps via MarkerArtRouter (zero raster PNGs).
 */
object KanaAssets {
    // Canonical hand-drawn 2D thick-marker Japanese animal cast
    const val ANIMAL_SHIBA = "animal_shiba"
    const val ANIMAL_KURAMA = "animal_kurama"
    const val ANIMAL_TANUKI = "animal_tanuki"
    const val ANIMAL_MANEKI = "animal_maneki"
    const val ANIMAL_TSURU = "animal_tsuru"

    // Craft study-desk marks
    const val CRAFT_HANKO_MARK = "badge3d_first_hanko"
    const val CRAFT_DARUMA_MARK = "avatar_daruma"
    const val CRAFT_KINTSUGI_MARK = "badge3d_leech_tamer"
    const val CRAFT_ORIGAMI_MARK = "badge3d_katakana_clear"

    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_KOKO_WAVE = ANIMAL_SHIBA
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_KOKO_LISTEN = ANIMAL_TANUKI
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_KOKO_PEEK = ANIMAL_TANUKI
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_KOKO_CHEER = "ill_celebrate_koko"
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_KOKO_SLEEP = "ill_empty_reviews"
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_HACHI_COACH = ANIMAL_SHIBA
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_POKO_LOUPE = ANIMAL_TANUKI
    @Deprecated("Mapped to hand-drawn marker vector art via MarkerArtRouter.")
    const val CAST_MIKAN_TORII = ANIMAL_MANEKI

    // 6 Hand-Drawn Marker Feature Emblems
    const val FEAT_KANJI_BLOCK = "ic3d_feat_kanji_block"
    const val FEAT_GRAMMAR_BRIDGE = "ic3d_feat_grammar_bridge"
    const val FEAT_SPEED_BELL = "ic3d_feat_speed_bell"
    const val FEAT_DECK_BOX = "ic3d_feat_deck_box"
    const val FEAT_LOOKALIKE_MIRROR = "ic3d_feat_lookalike_mirror"
    const val FEAT_AUDIO_BELL = "ic3d_feat_audio_bell"

    // Hand-Drawn Animal & Craft Profile Stamps
    val AVATARS = listOf(
        ANIMAL_SHIBA to "Shiba",
        ANIMAL_KURAMA to "Kurama",
        ANIMAL_TANUKI to "Tanuki",
        ANIMAL_MANEKI to "Maneki",
        ANIMAL_TSURU to "Tsuru",
        "avatar_daruma" to "Daruma",
        "badge3d_first_hanko" to "Hanko",
    )

    // Time-of-day Home Study Desk Heroes
    const val HERO_MORNING = "ill_hero_morning"
    const val HERO_AFTERNOON = "ill_hero_afternoon"
    const val HERO_EVENING = "ill_hero_evening"

    // Spot Illustrations
    const val SPOT_LOOKALIKE = "ill_spot_lookalike"
    const val SPOT_LEECH = "ill_spot_leech"
    const val SPOT_GUIDEBOOK = "ill_spot_guidebook"

    // 3 Pedagogical Onboarding Vignettes
    const val ONBOARD_LOOKALIKE = "ill_onboard_1_lookalike"
    const val ONBOARD_SHUFFLE = "ill_onboard_2_shuffle"
    const val ONBOARD_JOURNEY = "ill_onboard_3_journey"

    // Empty State Illustrations
    const val EMPTY_REVIEWS = "ill_empty_reviews"
    const val EMPTY_SEARCH = "ill_empty_search"
    const val EMPTY_HEATMAP = "ill_empty_heatmap"

    // Error & System State Illustrations
    const val ERR_APKG = "ill_err_apkg"
    const val ERR_STORAGE = "ill_err_storage"
    const val ERR_EMPTY_DECK = "ill_err_empty_deck"

    // Milestone & Stage Unlock Cards
    const val UNLOCK_KATAKANA = "ill_unlock_katakana"
    const val UNLOCK_CROSS = "ill_unlock_cross"
    const val UNLOCK_N4 = "ill_unlock_n4"
    const val UNLOCK_N3 = "ill_unlock_n3"
    const val UNLOCK_N2 = "ill_unlock_n2"

    // 12 Distinct Japanese Zine Milestone Keepsakes
    data class BadgeSpec(
        val id: String,
        val title: String,
        val requirement: String,
        val drawableName: String,
    )

    val BADGES = listOf(
        BadgeSpec("first_hanko", "First Hanko", "Finish your first study unit.", "badge3d_first_hanko"),
        BadgeSpec("streak_3", "3-Day Ember", "Study three days in a row.", "badge3d_streak_3"),
        BadgeSpec("streak_7", "7-Day Lantern", "Hold a seven-day streak.", "badge3d_streak_7"),
        BadgeSpec("lookalike_sniper", "Lookalike Loupe", "Clear a confusion cluster with zero misses.", "badge3d_lookalike_sniper"),
        BadgeSpec("sub_2s", "Sub-2s Hourglass", "Finish a session with median recall under 2.0s.", "badge3d_sub_2s"),
        BadgeSpec("leech_tamer", "Kintsugi Cup", "Clear a leech contrast drill.", "badge3d_leech_tamer"),
        BadgeSpec("hiragana_gate", "Hiragana Torii", "Pass the Hiragana gate under 3.0s at 95%+.", "badge3d_hiragana_gate"),
        BadgeSpec("katakana_clear", "Katakana Tsuru", "Pass the Katakana gate and unlock Cross-Script.", "badge3d_katakana_clear"),
        BadgeSpec("mature_100", "100 Mature Ema", "Reach 21+ day stability on 100 FSRS cards.", "badge3d_mature_100"),
        BadgeSpec("n5_finisher", "N5 Wakaba", "Complete all 16 JLPT N5 units.", "badge3d_n5_finisher"),
        BadgeSpec("n4_n3_finisher", "N4-N3 Momiji", "Complete JLPT N4 or N3.", "badge3d_n4_n3_finisher"),
        BadgeSpec("n2_finisher", "N2 Temari", "Complete all 16 JLPT N2 units.", "badge3d_n2_finisher"),
    )

    // Mastery L0-L5 Tokens + JLPT Track Emblems
    val MASTERY_TOKENS = listOf(
        "rank3d_l0_seed",
        "rank3d_l1_sprout",
        "rank3d_l2_wood",
        "rank3d_l3_ceramic",
        "rank3d_l4_gold",
        "rank3d_l5_jade",
    )

    val TRACK_EMBLEMS = mapOf(
        "N5" to "rank3d_track_n5",
        "N4" to "rank3d_track_n4",
        "N3" to "rank3d_track_n3",
        "N2" to "rank3d_track_n2",
    )

    // 16 Collectible Die-Cut Chapter Stickers
    val CHAPTER_STICKERS = (1..16).map { idx ->
        val num = idx.toString().padStart(2, '0')
        "sticker_ch$num"
    }

    // 8 Illustrated Japanese Place Banners
    val CHAPTER_BANNERS = listOf(
        "banner_ch_conbini",
        "banner_ch_train",
        "banner_ch_shrine",
        "banner_ch_festival",
        "banner_ch_kissaten",
        "banner_ch_mountain",
        "banner_ch_izakaya",
        "banner_ch_bookshop",
    )

    // 4 Passage / Drill Thumbnails
    val THUMBNAILS = listOf(
        "thumb_conbini",
        "thumb_station",
        "thumb_clinic",
        "thumb_bookshop",
    )

    // Celebration Stage Legacy Constants (CelebrationStage now renders native 120fps vector art)
    const val VIDEO_CELEBRATE_KOKO = "vector://celebrate_shiba_kurama"
    const val VIDEO_CELEBRATE_CAST = "vector://celebrate_cast"
    const val CELEBRATE_POSTER_KOKO = "ill_celebrate_koko"
    const val CELEBRATE_POSTER_CAST = "ill_celebrate_cast"

    private val LEGACY_REMAP = mapOf(
        "avatar_koko" to ANIMAL_SHIBA,
        "avatar_hachi" to ANIMAL_SHIBA,
        "avatar_poko" to ANIMAL_TANUKI,
        "avatar_mikan" to ANIMAL_MANEKI,
        "avatar_crane" to ANIMAL_TSURU,
        "avatar_fox" to ANIMAL_KURAMA,
        "cast_koko_wave" to ANIMAL_SHIBA,
        "cast_koko_listen" to ANIMAL_TANUKI,
        "cast_koko_peek" to ANIMAL_TANUKI,
        "cast_koko_cheer" to CELEBRATE_POSTER_KOKO,
        "cast_koko_sleep" to EMPTY_REVIEWS,
        "cast_hachi_coach" to ANIMAL_SHIBA,
        "cast_poko_loupe" to ANIMAL_TANUKI,
        "cast_mikan_torii" to ANIMAL_MANEKI,
    )

    fun canonicalArtKey(drawableName: String): String =
        LEGACY_REMAP[drawableName] ?: drawableName

    fun bannerForChapter(chapterIndex: Int): String =
        CHAPTER_BANNERS[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_BANNERS.size]

    fun stickerForChapter(chapterIndex: Int): String =
        CHAPTER_STICKERS[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_STICKERS.size]

    fun thumbnailForPassage(index: Int): String =
        THUMBNAILS[(index.coerceAtLeast(0)) % THUMBNAILS.size]

    fun companionDrawable(companionId: String): String = when (companionId.lowercase()) {
        "shiba", "hachi", "koko" -> ANIMAL_SHIBA
        "kurama", "fox", "kitsune" -> ANIMAL_KURAMA
        "tanuki", "poko" -> ANIMAL_TANUKI
        "cat", "maneki", "mikan" -> ANIMAL_MANEKI
        "crane", "tsuru" -> ANIMAL_TSURU
        else -> ANIMAL_SHIBA
    }

    @DrawableRes
    fun resolveDrawable(context: Context, drawableName: String): Int {
        val canonical = canonicalArtKey(drawableName)
        return context.resources.getIdentifier(canonical, "drawable", context.packageName)
    }

    @Suppress("DEPRECATION")
    fun allRequiredDrawableNames(): List<String> = buildList {
        addAll(
            listOf(
                ANIMAL_SHIBA, ANIMAL_KURAMA, ANIMAL_TANUKI, ANIMAL_MANEKI, ANIMAL_TSURU,
                FEAT_KANJI_BLOCK, FEAT_GRAMMAR_BRIDGE, FEAT_SPEED_BELL,
                FEAT_DECK_BOX, FEAT_LOOKALIKE_MIRROR, FEAT_AUDIO_BELL,
                HERO_MORNING, HERO_AFTERNOON, HERO_EVENING,
                SPOT_LOOKALIKE, SPOT_LEECH, SPOT_GUIDEBOOK,
                ONBOARD_LOOKALIKE, ONBOARD_SHUFFLE, ONBOARD_JOURNEY,
                EMPTY_REVIEWS, EMPTY_SEARCH, EMPTY_HEATMAP,
                ERR_APKG, ERR_STORAGE, ERR_EMPTY_DECK,
                UNLOCK_KATAKANA, UNLOCK_CROSS, UNLOCK_N4, UNLOCK_N3, UNLOCK_N2,
                CELEBRATE_POSTER_KOKO, CELEBRATE_POSTER_CAST,
            ),
        )
        addAll(AVATARS.map { it.first })
        addAll(BADGES.map { it.drawableName })
        addAll(MASTERY_TOKENS)
        addAll(TRACK_EMBLEMS.values)
        addAll(CHAPTER_STICKERS)
        addAll(CHAPTER_BANNERS)
        addAll(THUMBNAILS)
    }.distinct()
}
