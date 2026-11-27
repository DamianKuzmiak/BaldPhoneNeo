// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.core.logging

import android.util.Log

import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReferenceArray

import app.baldphone.neo.BuildConfig
import app.baldphone.neo.utils.toFullDateTimeString

/**
 * In-app logging utility, deliberately cheap.
 *
 * Entries kept in the in-memory buffer, dumped on demand.
 * In release builds V/D/I calls are removed entirely.
 */
object AppLogger {
    private const val MAX_LINES = 200
    private const val MAX_TAG_LENGTH = 24
    private const val MAX_ENTRY_LENGTH = 4000

    private val buffer = AtomicReferenceArray<LogEntry>(MAX_LINES)
    private val index = AtomicLong(0)

    inline fun d(tag: String, msg: () -> String) = logIfEnabled(Log.DEBUG, tag, msg)

    inline fun e(tag: String, msg: () -> String) = logIfEnabled(Log.ERROR, tag, msg)

    inline fun e(tag: String, t: Throwable?, msg: () -> String) = logIfEnabled(Log.ERROR, tag, msg, t)

    inline fun i(tag: String, msg: () -> String) = logIfEnabled(Log.INFO, tag, msg)

    inline fun v(tag: String, msg: () -> String) = logIfEnabled(Log.VERBOSE, tag, msg)

    inline fun w(tag: String, msg: () -> String) = logIfEnabled(Log.WARN, tag, msg)

    inline fun w(tag: String, t: Throwable?, msg: () -> String) = logIfEnabled(Log.WARN, tag, msg, t)

    fun dumpRecent(): String {
        val end = index.get()
        val count = end.coerceAtMost(MAX_LINES.toLong())
        val sb = StringBuilder((count * 120).toInt())

        for (n in (end - count) until end) {
            val entry = buffer.get((n % MAX_LINES).toInt()) ?: continue
            val ts = entry.timestamp.toFullDateTimeString(includeMillis = true)
            sb
                .append(ts)
                .append(' ')
                .append(entry.levelChar)
                .append('/')
                .append(entry.tag)
                .append(": ")
                .append(entry.msg)
                .append('\n')
        }
        return sb.toString()
    }

    @PublishedApi
    internal inline fun logIfEnabled(level: Int, tag: String, msg: () -> String, t: Throwable? = null) {
        if (BuildConfig.DEBUG || level >= Log.WARN) {
            add(level, tag, msg(), t)
        }
    }

    @PublishedApi
    internal fun add(level: Int, tag: String, message: String, t: Throwable?) {
        val fullMsg = if (t == null) message else "$message\n${Log.getStackTraceString(t)}"

        Log.println(level, tag, fullMsg)

        val slot = (index.getAndIncrement() % MAX_LINES).toInt()
        buffer.set(
            slot,
            LogEntry(
                System.currentTimeMillis(),
                level,
                tag.truncate(MAX_TAG_LENGTH),
                fullMsg.truncate(MAX_ENTRY_LENGTH)
            )
        )
    }

    private fun String.truncate(maxLength: Int): String =
        if (length <= maxLength) this else substring(0, maxLength) + "…[truncated ${length - maxLength}]"

    private class LogEntry(
        val timestamp: Long,
        val level: Int,
        val tag: String,
        val msg: String
    ) {
        val levelChar: Char
            get() =
                when (level) {
                    Log.VERBOSE -> 'V'
                    Log.DEBUG -> 'D'
                    Log.INFO -> 'I'
                    Log.WARN -> 'W'
                    Log.ERROR -> 'E'
                    else -> '?'
                }
    }
}
