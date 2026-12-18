package de.fabian.intervall.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileNameTest {
    @Test
    fun gueltig() = assertNull(validateProfileName("  Tabata ", listOf("Laufen")))

    @Test
    fun leer() = assertEquals(ProfileNameError.EMPTY, validateProfileName("   ", emptyList()))

    @Test
    fun zuLang() = assertEquals(ProfileNameError.TOO_LONG, validateProfileName("x".repeat(41), emptyList()))

    @Test
    fun genau40() = assertNull(validateProfileName("x".repeat(40), emptyList()))

    @Test
    fun doppeltOhneGrossKlein() =
        assertEquals(ProfileNameError.DUPLICATE, validateProfileName("tabata", listOf("Tabata ")))
}
