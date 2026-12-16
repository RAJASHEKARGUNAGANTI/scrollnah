package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdeaAppsTest {

    @Test
    fun callIdeasOpenThePhoneAppByDefault() {
        assertEquals(IdeaApps.PHONE, IdeaApps.defaultFor("Call someone you like"))
        assertEquals(IdeaApps.PHONE, IdeaApps.defaultFor("Talk to someone"))
        assertEquals(IdeaApps.MESSAGES, IdeaApps.defaultFor("Text a friend"))
        // Nothing to open: the home screen, as before.
        assertNull(IdeaApps.defaultFor("Drink a glass of water"))
        // Whole words only.
        assertNull(IdeaApps.defaultFor("Try calligraphy"))
        assertNull(IdeaApps.defaultFor("Put the phone away"))
        assertNull(IdeaApps.defaultFor("Read a textbook"))
    }

    @Test
    fun theUsersOwnChoiceWins() {
        val saved = mapOf("Practice Spanish" to "com.duolingo", "Call someone you like" to IdeaApps.NONE)
        assertEquals("com.duolingo", IdeaApps.choice("Practice Spanish", saved))
        // "Just go home" beats the Phone app default.
        assertNull(IdeaApps.choice("Call someone you like", saved))
        // Nothing saved: the default.
        assertEquals(IdeaApps.PHONE, IdeaApps.choice("Call mom", saved))
        assertNull(IdeaApps.choice("Stretch for one minute", saved))
    }

    @Test
    fun savedAndReadBack() {
        val saved = mapOf("Practice Spanish" to "com.duolingo", "Call someone you like" to IdeaApps.NONE, "Text a friend" to IdeaApps.MESSAGES)
        assertEquals(saved, IdeaApps.parse(IdeaApps.format(saved)))
        assertEquals(emptyMap<String, String>(), IdeaApps.parse(null))
        assertEquals(emptyMap<String, String>(), IdeaApps.parse("no tab here\n\n"))
        assertEquals("a b", IdeaApps.clean("a\tb"))
        // Removed ideas lose their app.
        assertEquals(mapOf("Text a friend" to IdeaApps.MESSAGES), IdeaApps.keepOnly(saved, listOf("Text a friend", "Nap")))
    }

    @Test
    fun neverOpensALimitedApp() {
        val limited = setOf("com.instagram.android")
        assertTrue(IdeaApps.allowed("com.duolingo", limited, paused = "com.google.android.youtube"))
        assertFalse(IdeaApps.allowed("com.instagram.android", limited))
        assertFalse(IdeaApps.allowed("com.google.android.youtube", limited, paused = "com.google.android.youtube"))
        assertFalse(IdeaApps.allowed("", limited))
    }
}
