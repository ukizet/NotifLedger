package org.notifledger.app.log

import java.io.File

data class LogEntry(
    val sequence: Long,
    val timestamp: String,
    val level: LogLevel,
    val tag: String,
    val message: String,
)

enum class LogLevel { INFO, WARN, ERROR }

object AppLogger {

    private const val MAX_ENTRIES = 500
    private const val MAX_LOG_FILE_BYTES = 1_000_000

    private val _entries = mutableListOf<LogEntry>()
    private val listeners = mutableListOf<(List<LogEntry>) -> Unit>()
    private var nextSequence = 0L
    private var logFile: File? = null
    private val lock = Any()
    private val fileLock = Any()

    fun entries(): List<LogEntry> = synchronized(lock) { _entries.toList() }

    fun initLogFile(file: File?) {
        synchronized(lock) { logFile = file }
        if (file == null) return
        tryRotateLogFileIfLarge(file)
    }

    private fun tryRotateLogFileIfLarge(file: File) {
        synchronized(fileLock) {
            runCatching {
                if (file.length() > MAX_LOG_FILE_BYTES) {
                    file.copyTo(File(file.parentFile, "${file.name}.1"), overwrite = true)
                    tryOverwriteLogFile(file, "")
                }
            }
        }
    }

    fun logFile(): File? = synchronized(lock) { logFile }

    fun subscribe(onChange: (List<LogEntry>) -> Unit) {
        val snapshot = synchronized(lock) {
            listeners.add(onChange)
            _entries.toList()
        }
        onChange(snapshot)
    }

    fun unsubscribe(onChange: (List<LogEntry>) -> Unit) {
        synchronized(lock) { listeners.remove(onChange) }
    }

    fun info(tag: String, message: String) = append(LogLevel.INFO, tag, message)

    fun warn(tag: String, message: String) = append(LogLevel.WARN, tag, message)

    fun error(tag: String, message: String) = append(LogLevel.ERROR, tag, message)

    fun clear() {
        val (snapshot, file) = synchronized(lock) {
            _entries.clear()
            _entries.toList() to logFile
        }
        notifyListeners(snapshot)
        if (file != null) {
            tryOverwriteLogFile(file, "")
        }
    }

    private fun append(level: LogLevel, tag: String, message: String) {
        val ts = java.time.LocalDateTime.now()
            .format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val snapshot = synchronized(lock) {
            _entries.add(LogEntry(sequence = nextSequence++, timestamp = ts, level = level, tag = tag, message = message))
            if (_entries.size > MAX_ENTRIES) _entries.removeAt(0)
            _entries.toList()
        }
        notifyListeners(snapshot)
        writeToFile("$ts $level $tag $message\n")
    }

    private fun writeToFile(line: String) {
        val file = synchronized(lock) { logFile } ?: return
        tryAppendToLogFile(file, line)
    }

    private fun tryOverwriteLogFile(file: File, text: String) {
        synchronized(fileLock) { runCatching { file.writeText(text) } }
    }

    private fun tryAppendToLogFile(file: File, text: String) {
        synchronized(fileLock) {
            runCatching { file.appendText(text) }
        }
    }

    private fun notifyListeners(snapshot: List<LogEntry>) {
        val listenersSnapshot = synchronized(lock) { listeners.toList() }
        for (listener in listenersSnapshot) listener(snapshot)
    }
}
