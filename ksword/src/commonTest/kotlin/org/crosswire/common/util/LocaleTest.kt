package org.crosswire.common.util

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleTest {
    private val saved = Locale.current

    @AfterTest
    fun tearDown() {
        Locale.current = saved
    }

    @Test
    fun findLocale_acceptsTheOtherCodesDevicesReport() {
        assertEquals(Locale.INDONESIAN, Locale.findLocale("in"))
        assertEquals(Locale.HEBREW, Locale.findLocale("iw"))
        assertEquals(Locale.TAGALOG, Locale.findLocale("fil"))
        assertEquals(Locale.NORWEGIAN, Locale.findLocale("no"))
        assertEquals(Locale.TAGALOG, Locale.findLocale("fil-PH"))
    }

    @Test
    fun findLocale_stillFindsTheListedCodes() {
        assertEquals(Locale.INDONESIAN, Locale.findLocale("id"))
        assertEquals(Locale.NORWEGIAN, Locale.findLocale("nb"))
        assertEquals(Locale.UNKNOWN, Locale.findLocale("xx"))
    }

    @Test
    fun setDefaultLocale_doesNotFallBackToEnglishForFilipino() {
        Locale.setDefaultLocale("fil", "PH")

        assertEquals(Locale.TAGALOG, Locale.current)
    }
}
