package org.crosswire.ksword.passage

import org.crosswire.common.util.Locale
import org.crosswire.ksword.versification.BibleBook
import org.crosswire.ksword.versification.system.Versifications
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class VerseNameTest {

    private val v11n = Versifications.getVersification("KJV")

    @BeforeTest
    fun readInEnglish() = Locale.setDefaultLocale("en", null)

    @AfterTest
    fun resetLocale() = Locale.setDefaultLocale("en", null)

    @Test
    fun verse0IsLeftOutOfTheName() {
        assertEquals("Exodus 2", Verse(v11n, BibleBook.EXOD, 2, 0).getName())
        assertEquals("Exodus 2:1", Verse(v11n, BibleBook.EXOD, 2, 1).getName())
    }

    @Test
    fun verse0OfAOneChapterBookIsJustTheBook() {
        assertEquals("Philemon", Verse(v11n, BibleBook.PHLM, 1, 0).getName())
        assertEquals("Philemon 1", Verse(v11n, BibleBook.PHLM, 1, 1).getName())
        assertEquals("Jude", Verse(v11n, BibleBook.JUDE, 1, 0).getName())
    }
}
