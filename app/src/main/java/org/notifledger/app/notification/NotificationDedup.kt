package org.notifledger.app.notification

object NotificationDedup {

    const val MAX_ENTRIES = 200

    fun notificationId(postTime: Long, key: String): String = "$postTime|$key"

    fun add(raw: String, id: String, maxEntries: Int = MAX_ENTRIES): String? {
        require(maxEntries > 0) { "maxEntries must be positive" }
        val entries = decode(raw)
        if (id in entries) return null
        return encode(keepNewest(entries + id, maxEntries))
    }

    private fun decode(raw: String): List<String> =
        raw.lines().map { it.trim() }.filter { it.isNotBlank() }

    private fun keepNewest(entries: List<String>, maxEntries: Int): List<String> {
        if (entries.size <= maxEntries) return entries
        return entries.takeLast(maxEntries)
    }

    private fun encode(entries: List<String>): String = entries.joinToString("\n")
}
