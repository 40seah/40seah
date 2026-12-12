package app.fortyseah.data

/** Schema version 1 exactly as it shipped. Never edit: later schemas must migrate from this. */
object SchemaV1 {
    val statements: List<String> =
        listOf(
            """
            CREATE TABLE change_log (
                seq INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                table_name TEXT NOT NULL,
                row_id TEXT NOT NULL,
                hlc TEXT NOT NULL,
                device_id TEXT NOT NULL,
                contents TEXT NOT NULL,
                UNIQUE (table_name, row_id, hlc, device_id)
            )
            """,
            """
            CREATE TABLE entries (
                id TEXT NOT NULL PRIMARY KEY,
                type TEXT NOT NULL,
                effective_epoch INTEGER NOT NULL,
                lat REAL NOT NULL,
                lng REAL NOT NULL,
                elevation_m REAL NOT NULL DEFAULT 0,
                place_label TEXT,
                tz_id TEXT NOT NULL,
                created_epoch INTEGER NOT NULL,
                updated_epoch INTEGER NOT NULL,
                hlc TEXT NOT NULL,
                device_id TEXT NOT NULL,
                author_role TEXT NOT NULL,
                payload TEXT NOT NULL DEFAULT '{}',
                deleted INTEGER NOT NULL DEFAULT 0
            )
            """,
            "CREATE INDEX entries_by_time ON entries(deleted, effective_epoch)",
            """
            CREATE TABLE meta (
                key TEXT NOT NULL PRIMARY KEY,
                value TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE settings (
                key TEXT NOT NULL PRIMARY KEY,
                value TEXT NOT NULL,
                scope TEXT NOT NULL,
                hlc TEXT NOT NULL,
                device_id TEXT NOT NULL,
                deleted INTEGER NOT NULL DEFAULT 0
            )
            """,
        ).map { it.trimIndent() }
}
