package com.example.studentappgpm.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A device-local display name has to win over the server value without disturbing the
 * existing fallbacks. The server's `first_name` was backfilled from the surname-first
 * roster by a rule that guesses, which is why a student may be greeted as "AGRAWAL".
 */
class ResolveDisplayNameTest {

    private val rosterName = "AGRAWAL AMAN RAJESH"

    @Test
    fun `a chosen name wins over the roster first name`() {
        assertEquals("Aman", resolveDisplayName("Aman", "AGRAWAL", rosterName))
    }

    @Test
    fun `a chosen nickname wins too`() {
        assertEquals("Amu", resolveDisplayName("Amu", "AGRAWAL", rosterName))
    }

    @Test
    fun `without a local name the server value is used`() {
        // The behaviour before this feature existed, unchanged.
        assertEquals("AGRAWAL", resolveDisplayName(null, "AGRAWAL", rosterName))
        assertEquals("AMAN", resolveDisplayName(null, "AMAN", rosterName))
    }

    @Test
    fun `a blank local name falls through instead of greeting nobody`() {
        assertEquals("AMAN", resolveDisplayName("   ", "AMAN", rosterName))
        assertEquals("AMAN", resolveDisplayName("", "AMAN", rosterName))
    }

    @Test
    fun `with neither a local nor a server name it falls back to the full name`() {
        assertEquals("AGRAWAL", resolveDisplayName(null, null, rosterName))
        assertEquals("AGRAWAL", resolveDisplayName("  ", null, rosterName))
    }

    @Test
    fun `a local name is trimmed`() {
        assertEquals("Aman", resolveDisplayName("  Aman  ", "AGRAWAL", rosterName))
    }

    @Test
    fun `an entirely empty record still yields a usable greeting`() {
        assertEquals("Student", resolveDisplayName(null, null, "   "))
        assertEquals("Student", resolveDisplayName("  ", "  ", ""))
    }
}