package dev.downlevel.firedns.dns

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateBlocklistTest {

    @Test
    fun `matches listed domains and their subdomains only`() {
        assertTrue(UpdateBlocklist.matches("softwareupdates.amazon.com"))
        assertTrue(UpdateBlocklist.matches("eu.softwareupdates.amazon.com"))
        assertFalse(UpdateBlocklist.matches("amazon.com"))
        assertFalse(UpdateBlocklist.matches("www.amazon.com"))
        assertFalse(UpdateBlocklist.matches("notupdates.amazon.com"))
        assertFalse(UpdateBlocklist.matches("updates.amazon.com.example.com"))
    }
}
