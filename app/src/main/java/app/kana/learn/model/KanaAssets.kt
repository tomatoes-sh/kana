package app.kana.learn.model

import androidx.annotation.DrawableRes
import android.content.Context

/**
 * Central manifest of every Blender 3D and Flow 2D asset across all 24 categories.
 * Every drawableName corresponds to res/drawable-nodpi/<drawableName>.png.
 */
object KanaAssets {
    // Cat 4: Locked Mascot Cast poses
    const val CAST_KOKO_WAVE = "cast_koko_wave"
    const val CAST_KOKO_LISTEN = "cast_koko_listen"
    const val CAST_KOKO_PEEK = "cast_koko_peek"
    const val CAST_KOKO_CHEER = "cast_koko_cheer"
    const val CAST_KOKO_SLEEP = "cast_koko_sleep"
    const val CAST_HACHI_COACH = "cast_hachi_coach"
    const val CAST_POKO_LOUPE = "cast_poko_loupe"
    const val CAST_MIKAN_TORII = "cast_mikan_torii"

    // Cat 6: 6 Blender 3D Feature Icons
    const val FEAT_KANJI_BLOCK = "ic3d_feat_kanji_block"
    const val FEAT_GRAMMAR_BRIDGE = "ic3d_feat_grammar_bridge"
    const val FEAT_SPEED_BELL = "ic3d_feat_speed_bell"
    const val FEAT_DECK_BOX = "ic3d_feat_deck_box"
    const val FEAT_LOOKALIKE_MIRROR = "ic3d_feat_lookalike_mirror"
    const val FEAT_AUDIO_BELL = "ic3d_feat_audio_bell"

    // Cat 7: 6 Avatars + Sculpted Daruma Default
    val AVATARS = listOf(
        "avatar_koko" to "Koko",
        "avatar_hachi" to "Hachi",
        "avatar_poko" to "Poko",
        "avatar_mikan" to "Mikan",
        "avatar_crane" to "Tsuru",
        "avatar_fox" to "Kitsune",
        "avatar_daruma" to "Daruma",
    )

    // Cat 9: Time-of-day Home Hero Illustrations
    const val HERO_MORNING = "ill_hero_morning"
    const val HERO_AFTERNOON = "ill_hero_afternoon"
    const val HERO_EVENING = "ill_hero_evening"

    // Cat 10: Spot Illustrations
    const val SPOT_LOOKALIKE = "ill_spot_lookalike"
    const val SPOT_LEECH = "ill_spot_leech"
    const val SPOT_GUIDEBOOK = "ill_spot_guidebook"

    // Cat 11: 3 Onboarding Illustrations
    const val ONBOARD_LOOKALIKE = "ill_onboard_1_lookalike"
    const val ONBOARD_SHUFFLE = "ill_onboard_2_shuffle"
    const val ONBOARD_JOURNEY = "ill_onboard_3_journey"

    // Cat 12: Empty State Illustrations
    const val EMPTY_REVIEWS = "ill_empty_reviews"
    const val EMPTY_SEARCH = "ill_empty_search"
    const val EMPTY_HEATMAP = "ill_empty_heatmap"

    // Cat 13: Error & System State Illustrations
    const val ERR_APKG = "ill_err_apkg"
    const val ERR_STORAGE = "ill_err_storage"
    const val ERR_EMPTY_DECK = "ill_err_empty_deck"

    // Cat 14: Milestone & Stage Unlock Cards
    const val UNLOCK_KATAKANA = "ill_unlock_katakana"
    const val UNLOCK_CROSS = "ill_unlock_cross"
    const val UNLOCK_N4 = "ill_unlock_n4"
    const val UNLOCK_N3 = "ill_unlock_n3"
    const val UNLOCK_N2 = "ill_unlock_n2"

    // Cat 15: 12 Blender 3D Gachapon & Enamel Badges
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
        BadgeSpec("lookalike_sniper", "Lookalike Sniper", "Clear a confusion cluster with zero misses.", "badge3d_lookalike_sniper"),
        BadgeSpec("sub_2s", "Sub-2s Reflex", "Finish a session with median recall under 2.0s.", "badge3d_sub_2s"),
        BadgeSpec("leech_tamer", "Leech Tamer", "Clear a leech contrast drill.", "badge3d_leech_tamer"),
        BadgeSpec("hiragana_gate", "Hiragana Gatekeeper", "Pass the Hiragana gate under 3.0s at 95%+.", "badge3d_hiragana_gate"),
        BadgeSpec("katakana_clear", "Katakana Clear", "Pass the Katakana gate and unlock Cross-Script.", "badge3d_katakana_clear"),
        BadgeSpec("mature_100", "100 Mature Cards", "Reach 21+ day stability on 100 FSRS cards.", "badge3d_mature_100"),
        BadgeSpec("n5_finisher", "N5 Wakaba", "Complete all 16 JLPT N5 units.", "badge3d_n5_finisher"),
        BadgeSpec("n4_n3_finisher", "N4-N3 Wayfarer", "Complete JLPT N4 or N3.", "badge3d_n4_n3_finisher"),
        BadgeSpec("n2_finisher", "N2 Aizome", "Complete all 16 JLPT N2 units.", "badge3d_n2_finisher"),
    )

    // Cat 16: Blender 3D Mastery L0-L5 + Track Emblems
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

    // Cat 18: Illustrated Chapter Banners (8 cycling cleanly across chapters)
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

    // Cat 24: Selective Mascot Celebration Video Loops & 16:9 Studio Posters
    const val VIDEO_CELEBRATE_KOKO = "videos/celebrate_koko.mp4"
    const val VIDEO_CELEBRATE_CAST = "videos/celebrate_cast.mp4"
    const val CELEBRATE_POSTER_KOKO = "ill_celebrate_koko"
    const val CELEBRATE_POSTER_CAST = "ill_celebrate_cast"

    fun bannerForChapter(chapterIndex: Int): String =
        CHAPTER_BANNERS[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_BANNERS.size]

    fun stickerForChapter(chapterIndex: Int): String =
        CHAPTER_STICKERS[(chapterIndex.coerceAtLeast(1) - 1) % CHAPTER_STICKERS.size]

    fun thumbnailForPassage(index: Int): String =
        THUMBNAILS[(index.coerceAtLeast(0)) % THUMBNAILS.size]

    fun companionDrawable(companionId: String): String = when (companionId) {
        "shiba" -> CAST_HACHI_COACH
        "tanuki" -> CAST_POKO_LOUPE
        "cat" -> CAST_MIKAN_TORII
        else -> CAST_KOKO_WAVE
    }

    @DrawableRes
    fun resolveDrawable(context: Context, drawableName: String): Int =
        context.resources.getIdentifier(drawableName, "drawable", context.packageName)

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
