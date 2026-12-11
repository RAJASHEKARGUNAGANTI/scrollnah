package com.unscroll.app.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A stretch when ScrollNah's blocker wasn't running (the phone stopped it, or a force stop) while
 * limited apps were used, so nothing was paused or nudged. [from] = when the first of them was
 * opened in that stretch, [minutes] = their time together, [apps] = their names, most used first.
 */
data class MissedWatch(val from: Long, val until: Long, val minutes: Int, val apps: List<String>)

/** Spots those stretches when the blocker starts again (then a note goes to the bell on Home; no notification). */
object WatchGap {
    /** Shorter stops are normal restarts (an app update, Android tidying up): not worth a word. */
    const val MIN_GAP_MS = 10 * 60_000L

    /** Less missed time than this isn't worth a note either. */
    const val MIN_MISSED_MINUTES = 5

    /** How far before the stop to read usage, so an app already open when it stopped is counted too. */
    const val READ_BEFORE_MS = 60 * 60_000L

    /**
     * [aliveAt] = the last time the blocker was seen running (0 = never, e.g. just installed),
     * [now] = it's running again, [sessions] = the limited apps' time on screen around then,
     * [names] = package -> app name. What it missed, or null if nothing worth telling.
     */
    fun missed(aliveAt: Long, now: Long, sessions: List<Session>, names: Map<String, String>): MissedWatch? {
        if (aliveAt <= 0L || now - aliveAt < MIN_GAP_MS) return null
        // Only the part of each session inside the stretch.
        val inGap = sessions.mapNotNull { s ->
            val start = maxOf(s.start, aliveAt)
            val end = minOf(s.end, now)
            if (end > start) Session(s.packageName, start, end) else null
        }
        val minutes = (inGap.sumOf { it.end - it.start } / 60_000L).toInt()
        if (minutes < MIN_MISSED_MINUTES) return null
        val apps = inGap.groupBy { it.packageName }
            .mapValues { (_, list) -> list.sumOf { it.end - it.start } }
            .entries.sortedByDescending { it.value }
            .map { names[it.key] ?: it.key }
        return MissedWatch(from = inGap.minOf { it.start }, until = now, minutes = minutes, apps = apps)
    }

    /** "Instagram", "Instagram and YouTube", "Instagram, YouTube and 2 more". */
    fun appList(apps: List<String>): String = when (apps.size) {
        0 -> "your apps"
        1 -> apps[0]
        2 -> "${apps[0]} and ${apps[1]}"
        else -> "${apps[0]}, ${apps[1]} and ${apps.size - 2} more"
    }

    /**
     * When it started, in words that stay true later (the note keeps its own date): "8:05 AM" on
     * the day it was found ([until]), else the weekday, "Tue 11:40 PM".
     */
    fun fromLabel(from: Long, until: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val start = Instant.ofEpochMilli(from).atZone(zone)
        val time = start.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
        val sameDay = start.toLocalDate() == Instant.ofEpochMilli(until).atZone(zone).toLocalDate()
        return if (sameDay) time else start.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)) + " $time"
    }
}
