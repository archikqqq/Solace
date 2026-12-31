package com.v2nox.app

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File
import java.io.OutputStream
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
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(timestampMs))
        return "[$time] [$level/$source] $message"
    }
}

/** Four bounded segments, newest first. Only fixed event names and numeric metrics enter this file. */
internal class DiagnosticRing(private val dir: File, private val segmentSize: Int = 768 * 1024) {
    private val files = List(4) { File(dir, "events-$it.log") }

    fun append(line: String) {
        dir.mkdirs()
        val bytes = (line + "\n").toByteArray()
        if (files.first().length() + bytes.size > segmentSize) {
            files.last().delete()
            for (i in files.lastIndex downTo 1) {
                val previous = files[i - 1]
                if (previous.exists()) check(previous.renameTo(files[i]))
            }
        }
        files.first().appendBytes(bytes)
    }

    fun export(output: OutputStream) {
        files.asReversed().filter(File::isFile).forEach { file -> file.inputStream().use { it.copyTo(output) } }
    }

    fun tail(count: Int): List<String> = files.asSequence().filter(File::isFile)
        .flatMap { it.readLines().asReversed() }.take(count).toList().asReversed()

    fun clear() = files.forEach { it.delete() }
}

object SolaceLogBuffer {
    private const val MAX_ENTRIES = 500
    private var ring: DiagnosticRing? = null
    private val mutableEntries = MutableStateFlow<List<SolaceLogEntry>>(emptyList())
    val entries: StateFlow<List<SolaceLogEntry>> = mutableEntries.asStateFlow()

    fun initialize(context: Context) {
        ring = DiagnosticRing(File(context.noBackupFilesDir, "diagnostics"))
    }

    @Synchronized
    internal fun previousExit(context: Context) {
        runCatching {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
            mutableEntries.value = ring?.tail(MAX_ENTRIES).orEmpty().mapNotNull { line ->
                runCatching {
                    val time = requireNotNull(format.parse(line.substring(1, 24))).time
                    val tag = line.substringAfter("] [").substringBefore("] ")
                    SolaceLogEntry(time, tag.substringBefore('/'), tag.substringAfter('/'), line.substringAfter("] [$tag] "))
                }.getOrNull()
            }
        }
        if (Build.VERSION.SDK_INT >= 30) runCatching {
            val last = context.getSystemService(ActivityManager::class.java)
                .getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull()
            if (last != null) append("INFO", "Process",
                "ApplicationExitInfo reason=${last.reason} status=${last.status} time=${last.timestamp}")
        }
        append("INFO", "Process", "start api=${Build.VERSION.SDK_INT}")
    }

    @Synchronized
    internal fun append(level: String, source: String, message: String) {
        val entry = SolaceLogEntry(System.currentTimeMillis(), level, source, message)
        runCatching { ring?.append(entry.formatLine()) }
        mutableEntries.value = mutableEntries.value.takeLast(MAX_ENTRIES - 1) + entry
    }

    @Synchronized
    fun clear() {
        ring?.clear()
        mutableEntries.value = emptyList()
    }

    @Synchronized
    fun snapshot(): ByteArray = java.io.ByteArrayOutputStream().apply { ring?.export(this) }.toByteArray()

    fun dumpText(): String = entries.value.joinToString("\n") { it.formatLine() }
}

internal inline fun <T> timed(stage: String, block: () -> T): T {
    val source = if (stage.startsWith("Xray")) "Xray" else "VPN"
    SolaceLogBuffer.append("INFO", source, "$stage begin")
    val start = System.nanoTime()
    var ok = false
    try {
        return block().also { ok = true }
    } finally {
        val ms = (System.nanoTime() - start) / 1_000_000
        SolaceLogBuffer.append(if (ok) "INFO" else "ERROR", source, "$stage ok=$ok ms=$ms")
    }
}
