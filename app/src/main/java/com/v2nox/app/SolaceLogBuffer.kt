package com.v2nox.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SolaceLogEntry(
    val timestampMs: Long,
    val level: String,
    val source: String,
    val message: String,
) {
    fun formatLine(): String {
        val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timestampMs))
        return "[$time] [$level/$source] $message"
    }
}

/** In-memory circular log buffer for live Xray & VPN tunnel diagnostics. */
object SolaceLogBuffer {
    private const val MAX_ENTRIES = 500
    private val lock = Any()
    private val buffer = ArrayDeque<SolaceLogEntry>(MAX_ENTRIES)
    private val mutableEntries = MutableStateFlow<List<SolaceLogEntry>>(emptyList())
    val entries: StateFlow<List<SolaceLogEntry>> = mutableEntries.asStateFlow()

    fun append(level: String, source: String, message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        val entry = SolaceLogEntry(System.currentTimeMillis(), level, source, trimmed)
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) buffer.removeFirst()
            buffer.addLast(entry)
            mutableEntries.value = buffer.toList()
        }
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            mutableEntries.value = emptyList()
        }
    }

    fun dumpText(): String = synchronized(lock) {
        buffer.joinToString("\n") { it.formatLine() }
    }
}
