package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebsitesTest {

    @Test
    fun websiteTimeNeverGoesPastTheBrowsersOwnTime() {
        val min = 60_000L
        // Plenty of browser time: all of it counts.
        assertEquals(2_000L, Websites.allowedWebMs(2_000L, webMsToday = 10 * min, browserMsToday = 30 * min))
        // Website time has reached the browsers' time (plus the 2-min slack): nothing more counts.
        assertEquals(0L, Websites.allowedWebMs(2_000L, webMsToday = 32 * min, browserMsToday = 30 * min))
        // Right at the edge: only what fits.
        assertEquals(500L, Websites.allowedWebMs(2_000L, webMsToday = 32 * min - 500, browserMsToday = 30 * min))
    }

    @Test
    fun theVideoPartOfEachSiteIsFound() {
        assertEquals(Feature.YOUTUBE_SHORTS, Websites.match("m.youtube.com/shorts/abc")?.feature)
        assertEquals(Feature.INSTAGRAM_REELS, Websites.match("https://www.instagram.com/reels/xyz")?.feature)
        assertEquals(Feature.SNAPCHAT_SPOTLIGHT, Websites.match("www.snapchat.com/spotlight/W7_EDlX")?.feature)
        // The rest of the site counts as the app, not its videos.
        val snapHome = Websites.match("snapchat.com/add/someone")
        assertEquals("com.snapchat.android", snapHome?.appPackage)
        assertNull(snapHome?.feature)
    }

    @Test
    fun aSearchIsNotASite() {
        assertNull(Websites.match("snapchat spotlight"))
    }
}
