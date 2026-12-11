package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GreetingTest {

    @Test
    fun usesTheFirstName() {
        assertEquals("Alex", Greeting.nameFor("Alex"))
        assertEquals("Alex", Greeting.nameFor("  Alex Smith "))
    }

    @Test
    fun noNameWhenNoneIsSetOrItsTooLongForATitle() {
        assertNull(Greeting.nameFor(""))
        assertNull(Greeting.nameFor("   "))
        assertNull(Greeting.nameFor("Bartholomewson")) // 14 letters
        assertEquals("Christopher", Greeting.nameFor("Christopher")) // 11 fits
    }

    @Test
    fun theMascotSignsAndAddressesTheUser() {
        assertEquals("Blobby: Alex, we made it", Greeting.title("Blobby", "Alex", "we made it"))
        assertEquals("Bloomy: I grew a new flower!", Greeting.title("Bloomy", "", "I grew a new flower!"))
    }
}
