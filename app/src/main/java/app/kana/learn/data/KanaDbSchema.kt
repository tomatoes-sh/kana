package app.kana.learn.data

internal object KanaDbSchema {
    val ALL_TABLES = listOf(
        "srs_cards",
        "mastery_records",
        "confusion_matrix",
        "unit_progress",
        "unlocked_badges",
        "unlocked_stickers",
        "custom_decks",
        "review_log",
        "user_settings",
    )

    const val SRS_CARD_COLUMNS =
        "id, deck_id, note_id, card_ord, queue_ord, state, step_index, " +
            "stability, difficulty, elapsed_days, scheduled_days, reps, lapses, " +
            "due_at, last_review_at, introduced_day, buried_until_day, suspended, is_leech, flag, " +
            "front_text, reading_text, back_text, example_jp, example_reading, example_en, word_audio, sentence_audio"

    const val CREATE_SRS_CARDS_SQL =
        "CREATE TABLE IF NOT EXISTS srs_cards (" +
            "id TEXT PRIMARY KEY NOT NULL, " +
            "deck_id TEXT NOT NULL, " +
            "note_id TEXT NOT NULL DEFAULT '', " +
            "card_ord INTEGER NOT NULL DEFAULT 0, " +
            "queue_ord INTEGER NOT NULL DEFAULT 0, " +
            "state TEXT NOT NULL, " +
            "step_index INTEGER NOT NULL DEFAULT 0, " +
            "stability REAL NOT NULL DEFAULT 0.0, " +
            "difficulty REAL NOT NULL DEFAULT 5.0, " +
            "elapsed_days REAL NOT NULL DEFAULT 0.0, " +
            "scheduled_days REAL NOT NULL DEFAULT 0.0, " +
            "reps INTEGER NOT NULL DEFAULT 0, " +
            "lapses INTEGER NOT NULL DEFAULT 0, " +
            "due_at INTEGER NOT NULL, " +
            "last_review_at INTEGER, " +
            "introduced_day TEXT, " +
            "buried_until_day TEXT, " +
            "suspended INTEGER NOT NULL DEFAULT 0, " +
            "is_leech INTEGER NOT NULL DEFAULT 0, " +
            "flag INTEGER NOT NULL DEFAULT 0, " +
            "front_text TEXT NOT NULL DEFAULT '', " +
            "reading_text TEXT NOT NULL DEFAULT '', " +
            "back_text TEXT NOT NULL DEFAULT '', " +
            "example_jp TEXT NOT NULL DEFAULT '', " +
            "example_reading TEXT NOT NULL DEFAULT '', " +
            "example_en TEXT NOT NULL DEFAULT '', " +
            "word_audio TEXT NOT NULL DEFAULT '', " +
            "sentence_audio TEXT NOT NULL DEFAULT '')"

    val SRS_INDEX_STATEMENTS = listOf(
        "CREATE INDEX IF NOT EXISTS idx_srs_deck_state_due ON srs_cards (deck_id, suspended, state, due_at)",
        "CREATE INDEX IF NOT EXISTS idx_srs_deck_intro ON srs_cards (deck_id, introduced_day)",
        "CREATE INDEX IF NOT EXISTS idx_srs_note ON srs_cards (note_id)",
        "CREATE INDEX IF NOT EXISTS idx_srs_new_ord ON srs_cards (deck_id, state, queue_ord)",
    )

    val SCHEMA_STATEMENTS = listOf(
        CREATE_SRS_CARDS_SQL,
    ) + SRS_INDEX_STATEMENTS + listOf(
        "CREATE TABLE IF NOT EXISTS mastery_records (" +
            "char_id TEXT PRIMARY KEY NOT NULL, " +
            "level INTEGER NOT NULL DEFAULT 0, " +
            "record_json TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS confusion_matrix (" +
            "shown_id TEXT NOT NULL, " +
            "picked_id TEXT NOT NULL, " +
            "count INTEGER NOT NULL DEFAULT 1, " +
            "last_at INTEGER NOT NULL, " +
            "PRIMARY KEY (shown_id, picked_id))",
        "CREATE TABLE IF NOT EXISTS unit_progress (unit_id TEXT PRIMARY KEY NOT NULL, completed_at INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS unlocked_badges (badge_id TEXT PRIMARY KEY NOT NULL, unlocked_at INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS unlocked_stickers (sticker_id TEXT PRIMARY KEY NOT NULL, unlocked_at INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS custom_decks (" +
            "id TEXT PRIMARY KEY NOT NULL, " +
            "name TEXT NOT NULL, " +
            "card_count INTEGER NOT NULL, " +
            "imported_at INTEGER NOT NULL, " +
            "source_file TEXT NOT NULL DEFAULT '')",
        "CREATE TABLE IF NOT EXISTS review_log (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "card_id TEXT NOT NULL, " +
            "deck_id TEXT NOT NULL, " +
            "grade INTEGER NOT NULL, " +
            "response_ms INTEGER NOT NULL, " +
            "reviewed_at INTEGER NOT NULL, " +
            "day_key TEXT NOT NULL, " +
            "prev_card_json TEXT NOT NULL DEFAULT '')",
        "CREATE INDEX IF NOT EXISTS idx_review_log_day ON review_log (day_key)",
        "CREATE INDEX IF NOT EXISTS idx_review_log_time ON review_log (reviewed_at)",
        "CREATE TABLE IF NOT EXISTS user_settings (id INTEGER PRIMARY KEY CHECK (id = 1), settings_json TEXT NOT NULL)",
    )
}
