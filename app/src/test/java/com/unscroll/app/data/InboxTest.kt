package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class InboxTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun note(id: Long, time: Long, read: Boolean = false) =
        InboxNote(id, NoteKind.STOPPED, time, "ScrollNah was stopped for a while", "text", read)

    @Test
    fun newNotesGoOnTopAndCountAsUnread() {
        val list = InboxRules.add(listOf(note(1, at(10, 9), read = true)), note(2, at(11, 9)), now = at(11, 9))
        assertEquals(listOf(2L, 1L), list.map { it.id })
        assertEquals(1, InboxRules.unread(list))
    }

    @Test
    fun readingOneOrAllClearsTheDot() {
        val list = listOf(note(2, at(11, 9)), note(1, at(10, 9)))
        val one = InboxRules.markRead(list, 2)
        assertEquals(1, InboxRules.unread(one))
        assertTrue(one.first { it.id == 2L }.read)
        assertEquals(0, InboxRules.unread(InboxRules.markAllRead(list)))
    }

    @Test
    fun keepsAMonthAndAtMostFiftyNotes() {
        val now = at(31, 12)
        val old = note(1, now - InboxRules.KEEP_FOR_MS - 1)
        assertEquals(emptyList<InboxNote>(), InboxRules.tidy(listOf(old), now))
        val many = (1L..60L).map { note(it, now - it * 60_000) }
        val kept = InboxRules.tidy(many, now)
        assertEquals(InboxRules.MAX_NOTES, kept.size)
        assertEquals(1L, kept.first().id) // the newest stay
    }

    @Test
    fun timesReadNaturally() {
        val now = at(11, 18)
        assertEquals("Today 9:30 AM", InboxRules.timeLabel(at(11, 9, 30), now, zone))
        assertEquals("Yesterday 11:40 PM", InboxRules.timeLabel(at(10, 23, 40), now, zone))
        assertEquals("Tue 8:00 AM", InboxRules.timeLabel(at(8, 8), now, zone))
        assertEquals("3 Dec", InboxRules.timeLabel(at(3, 8), now, zone))
    }

    private fun stoppedNote(data: Map<String, String>) =
        InboxNote(1, NoteKind.STOPPED, 0, title = "ScrollNah was stopped for a while", text = "plain words", data = data)

    @Test
    fun theMascotWordsTheNoteWithTheUsersName() {
        val zone = ZoneId.systemDefault()
        val from = LocalDateTime.of(2026, 12, 11, 8, 38).atZone(zone).toInstant().toEpochMilli()
        val until = LocalDateTime.of(2026, 12, 11, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val note = stoppedNote(mapOf("from" to "$from", "until" to "$until", "minutes" to "52", "apps" to "Instagram\nYouTube"))
        val (title, text) = NoteWords.of(note, "Blobby", "Alex", { "$it min" })
        assertEquals("Blobby: Alex, I was asleep for a while", title)
        assertEquals("From 8:38 AM I missed 52 min on Instagram and YouTube, so your limits didn't work then.", text)
        // A new mascot or no name changes the old note too.
        assertEquals("Bloomy: I was asleep for a while", NoteWords.of(note, "Bloomy", "", { "$it min" }).first)
    }

    @Test
    fun aNoteWithoutItsFactsKeepsItsPlainWords() {
        assertEquals("ScrollNah was stopped for a while" to "plain words", NoteWords.of(stoppedNote(emptyMap()), "Blobby", "Alex", { "$it min" }))
    }

    @Test
    fun theBackupNotesSpeakInTheMascotsVoice() {
        val restored = InboxNote(1, NoteKind.RESTORED, 0, title = "Welcome back", text = "plain words")
        assertEquals("Bloomy: Alex, welcome back!", NoteWords.of(restored, "Bloomy", "Alex", { "$it min" }).first)
        assertEquals("Blobby: welcome back!", NoteWords.of(restored, "Blobby", "", { "$it min" }).first)
        val failed = InboxNote(2, NoteKind.AUTO_SAVE_FAILED, 0, title = "I couldn't save your backup", text = "plain words")
        assertEquals("Blobby: I couldn't save your backup", NoteWords.of(failed, "Blobby", "Alex", { "$it min" }).first)
        assertEquals("", NoteWords.fixLine(NoteKind.RESTORED)) // no "Fix it" button on these
    }
}
