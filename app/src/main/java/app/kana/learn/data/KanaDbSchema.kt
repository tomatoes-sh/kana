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

    val SCHEMA_STATEMENTS = listOf(
        "CREATE TABLE IF NOT EXISTS srs_cards (" +
            "id TEXT PRIMARY KEY NOT NULL, " +
            "deck_id TEXT NOT NULL, " +
            "state TEXT NOT NULL, " +
            "due_at INTEGER NOT NULL, " +
            "last_review_at INTEGER, " +
            "is_leech INTEGER NOT NULL DEFAULT 0, " +
            "flag INTEGER NOT NULL DEFAULT 0, " +
            "buried_until_day TEXT, " +
            "suspended INTEGER NOT NULL DEFAULT 0, " +
            "card_json TEXT NOT NULL)",
        "CREATE INDEX IF NOT EXISTS idx_srs_deck_due ON srs_cards (deck_id, due_at)",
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
