package app.kana.learn.model

import android.content.Context
import androidx.annotation.DrawableRes

/**
 * Central manifest of every tactile Japanese craft asset across the app.
 * Every drawableName corresponds to res/drawable-nodpi/<drawableName>.png.
 */
object KanaAssets {
    // Craft study-desk marks (replacing legacy furry cast stickers; legacy names retained for Wave 1 compile compatibility)
    const val CRAFT_HANKO_MARK = "badge3d_first_hanko"
    const val CRAFT_DARUMA_MARK = "avatar_daruma"
    const val CRAFT_KINTSUGI_MARK = "badge3d_leech_tamer"
    const val CRAFT_ORIGAMI_MARK = "badge3d_katakana_clear"

    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_KOKO_WAVE = "badge3d_first_hanko"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_KOKO_LISTEN = "ic3d_feat_audio_bell"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_KOKO_PEEK = "ic3d_feat_deck_box"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_KOKO_CHEER = "ill_celebrate_koko"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_KOKO_SLEEP = "ill_empty_reviews"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_HACHI_COACH = "ic3d_feat_kanji_block"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_POKO_LOUPE = "ic3d_feat_grammar_bridge"
    @Deprecated("Mapped to tactile Japanese craft drawable for Wave 1 compatibility.")
    const val CAST_MIKAN_TORII = "badge3d_n2_finisher"

    // Cat 6: 6 Tactile Craft Feature Emblems (transparent RGBA)
    const val FEAT_KANJI_BLOCK = "ic3d_feat_kanji_block"
    const val FEAT_GRAMMAR_BRIDGE = "ic3d_feat_grammar_bridge"
    const val FEAT_SPEED_BELL = "ic3d_feat_speed_bell"
    const val FEAT_DECK_BOX = "ic3d_feat_deck_box"
    const val FEAT_LOOKALIKE_MIRROR = "ic3d_feat_lookalike_mirror"
    const val FEAT_AUDIO_BELL = "ic3d_feat_audio_bell"

    // Cat 7: Tactile Japanese Craft Keepsake Marks (retained under AVATARS name for Wave 1 compile compatibility)
    val AVATARS = listOf(
        "avatar_daruma" to "Daruma",
        "badge3d_first_hanko" to "Hanko",
        "badge3d_katakana_clear" to "Tsuru",
        "badge3d_leech_tamer" to "Kintsugi",
        "badge3d_streak_7" to "Chochin",
        "badge3d_n4_n3_finisher" to "Momiji",
        "rank3d_l5_jade" to "Magatama",
    )

    // Cat 9: Time-of-day Home Study Desk Heroes (16:9)
    const val HERO_MORNING = "ill_hero_morning"
    const val HERO_AFTERNOON = "ill_hero_afternoon"
    const val HERO_EVENING = "ill_hero_evening"

    // Cat 10: Craft Spot Illustrations (4:3)
    const val SPOT_LOOKALIKE = "ill_spot_lookalike"
    const val SPOT_LEECH = "ill_spot_leech"
    const val SPOT_GUIDEBOOK = "ill_spot_guidebook"

    // Cat 11: 3 Pedagogical Onboarding Vignettes (4:3)
    const val ONBOARD_LOOKALIKE = "ill_onboard_1_lookalike"
    const val ONBOARD_SHUFFLE = "ill_onboard_2_shuffle"
    const val ONBOARD_JOURNEY = "ill_onboard_3_journey"

    // Cat 12: Empty State Illustrations (4:3)
    const val EMPTY_REVIEWS = "ill_empty_reviews"
    const val EMPTY_SEARCH = "ill_empty_search"
    const val EMPTY_HEATMAP = "ill_empty_heatmap"

    // Cat 13: Error & System State Illustrations (4:3)
    const val ERR_APKG = "ill_err_apkg"
    const val ERR_STORAGE = "ill_err_storage"
    const val ERR_EMPTY_DECK = "ill_err_empty_deck"

    // Cat 14: Milestone & Stage Unlock Cards (16:9)
    const val UNLOCK_KATAKANA = "ill_unlock_katakana"
    const val UNLOCK_CROSS = "ill_unlock_cross"
    const val UNLOCK_N4 = "ill_unlock_n4"
    const val UNLOCK_N3 = "ill_unlock_n3"
    const val UNLOCK_N2 = "ill_unlock_n2"

    // Cat 15: 12 Distinct Japanese Craft Milestone Keepsakes (transparent RGBA)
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

    // Cat 16: Mastery L0-L5 Tokens + JLPT Track Emblems (transparent RGBA)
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

    // Cat 17: Collectible Die-Cut Chapter Stickers (16)
    val CHAPTER_STICKERS = (1..16).map { idx ->
        val num = idx.toString().padStart(2, '0')
        "sticker_ch$num"
    }

    // Cat 18: Illustrated Japanese Place Banners (8 cycling cleanly across chapters)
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

    // Cat 19: Passage / Drill Thumbnails
    val THUMBNAILS = listOf(
        "thumb_conbini",
        "thumb_station",
        "thumb_clinic",
        "thumb_bookshop",
    )

    // Cat 24: Celebration Video Loops & 16:9 Studio Craft Posters
    const val VIDEO_CELEBRATE_KOKO = "videos/celebrate_koko.mp4"
    const val VIDEO_CELEBRATE_CAST = "videos/celebrate_cast.mp4"
    const val CELEBRATE_POSTER_KOKO = "ill_celebrate_koko"
    const val CELEBRATE_POSTER_CAST = "ill_celebrate_cast"

    private val LEGACY_REMAP = mapOf(
        "avatar_koko" to "avatar_daruma",
        "avatar_hachi" to "badge3d_first_hanko",
        "avatar_poko" to "badge3d_leech_tamer",
        "avatar_mikan" to "badge3d_n2_finisher",
        "avatar_crane" to "badge3d_katakana_clear",
        "avatar_fox" to "badge3d_n4_n3_finisher",
        "cast_koko_wave" to "badge3d_first_hanko",
        "cast_koko_listen" to "ic3d_feat_audio_bell",
        "cast_koko_peek" to "ic3d_feat_deck_box",
        "cast_koko_cheer" to "ill_celebrate_koko",
        "cast_koko_sleep" to "ill_empty_reviews",
        "cast_hachi_coach" to "ic3d_feat_kanji_block",
        "cast_poko_loupe" to "ic3d_feat_grammar_bridge",
        "cast_mikan_torii" to "badge3d_n2_finisher",
    )

    fun bannerForChapter(chapterIndex: Int): String =
        CHAPTER_BANNERS[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_BANNERS.size]

    fun stickerForChapter(chapterIndex: Int): String =
        CHAPTER_STICKERS[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_STICKERS.size]

    fun thumbnailForPassage(index: Int): String =
        THUMBNAILS[(index.coerceAtLeast(0)) % THUMBNAILS.size]

    fun companionDrawable(companionId: String): String = when (companionId) {
        "shiba" -> FEAT_KANJI_BLOCK
        "tanuki" -> FEAT_GRAMMAR_BRIDGE
        "cat" -> "badge3d_n2_finisher"
        else -> CRAFT_HANKO_MARK
    }

    @DrawableRes
    fun resolveDrawable(context: Context, drawableName: String): Int {
        val canonical = LEGACY_REMAP[drawableName] ?: drawableName
        return context.resources.getIdentifier(canonical, "drawable", context.packageName)
    }

    @Suppress("DEPRECATION")
    fun allRequiredDrawableNames(): List<String> = buildList {
        addAll(
            listOf(
                CAST_KOKO_WAVE, CAST_KOKO_LISTEN, CAST_KOKO_PEEK, CAST_KOKO_CHEER,
                CAST_KOKO_SLEEP, CAST_HACHI_COACH, CAST_POKO_LOUPE, CAST_MIKAN_TORII,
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
    }
}
