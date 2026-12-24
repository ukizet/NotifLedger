package org.notifledger.app.model

enum class DisplayMode {
    Journal,
    Table;

    companion object {
        fun fromValue(s: String): DisplayMode = when (s) {
            "table" -> Table
            else -> Journal
        }

        fun toValue(mode: DisplayMode): String = when (mode) {
            Journal -> "journal"
            Table -> "table"
        }
    }
}
