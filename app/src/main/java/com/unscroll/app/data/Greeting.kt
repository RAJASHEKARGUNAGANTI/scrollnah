package com.unscroll.app.data

/**
 * The user's name in the mascot's titles (developer, 2026-12-11): "Blobby: Alex, we made it".
 * Only in occasional, friendly notes (the morning flower note, the evening streak nudge, the
 * Sunday week note, the slow-down plan and the notes behind the bell), never in frequent ones like
 * break reminders or limit nudges. The first name only, and none if it's long, because Android
 * cuts titles after about 40 characters. No name set: the title just has none.
 */
object Greeting {
    const val MAX_NAME = 12

    /** "Alex" from "Alex Smith"; null when no name is set or it's too long for a title. */
    fun nameFor(userName: String): String? =
        userName.trim().split(Regex("\\s+")).first().takeIf { it.isNotEmpty() && it.length <= MAX_NAME }

    /** "Blobby: Alex, we made it", or "Blobby: we made it" without a name. */
    fun title(mascotName: String, userName: String, words: String): String =
        nameFor(userName)?.let { "$mascotName: $it, $words" } ?: "$mascotName: $words"
}
