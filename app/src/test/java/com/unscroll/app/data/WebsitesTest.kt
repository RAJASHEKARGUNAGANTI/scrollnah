package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebsitesTest {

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
