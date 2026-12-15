package org.crosswire.ksword.book.install.sword

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import org.crosswire.ksword.book.Books
import org.crosswire.ksword.book.TestBooks
import org.crosswire.ksword.book.sword.SwordBookPath
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HttpsSwordInstallerTest {

    private lateinit var httpsSwordInstaller: HttpsSwordInstaller

    private val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("HttpsSwordInstallerTest".toPath())

    @BeforeTest
    fun setUp() {
        httpsSwordInstaller = SwordInstallerFactory().crosswireInstaller
        SwordBookPath.swordBookPath = dir
        FileSystem.SYSTEM.createDirectories(SwordBookPath.swordBookPath)
    }

    @AfterTest
    fun tearDown() {
        TestBooks.reset()
    }

    @Test
    fun loadBookList() = runTest {
        httpsSwordInstaller.loadBookList()
        val catalog = httpsSwordInstaller.getBooks()
        assertTrue(catalog.isNotEmpty())
        val abbott = catalog.find { it.initials == "Abbott" }
        assertTrue(abbott != null)
    }

    @Test
    fun installBook() = runTest {
        val bookInitials = "Abbott"
        httpsSwordInstaller.install(bookInitials)
        assertTrue(Books.getBook(bookInitials)?.initials == bookInitials)
    }

    @Test
    fun failedRefreshKeepsCachedCatalog() = runTest {
        val urls = SwordInstallerFactory.TAP_BIBLE_INSTALLER_URLS.copy(name = "RefreshTest")
        val good = HttpsSwordInstaller(urls)
        good.loadBookList()
        val cachedBooks = good.getBooks().map { it.initials }.sorted()
        assertTrue(cachedBooks.isNotEmpty())

        // Make the cached copy stale so the next load tries the server, which answers 404.
        val catalogFile = SwordBookPath.catalogDir.resolve("RefreshTest").resolve(AbstractSwordInstaller.FILE_LIST_GZ)
        assertTrue(catalogFile.toFile().setLastModified(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000))
        val broken = HttpsSwordInstaller(urls.copy(catalogDir = "/tap-bible-modules/missing"))
        broken.loadBookList()

        assertEquals(cachedBooks, broken.getBooks().map { it.initials }.sorted())
    }

    @Test
    fun cancelledRefreshIsTriedAgainOnTheNextLoad() = runTest {
        val urls = SwordInstallerFactory.TAP_BIBLE_INSTALLER_URLS.copy(name = "CancelTest")
        HttpsSwordInstaller(urls).loadBookList()
        val catalogFile = SwordBookPath.catalogDir.resolve("CancelTest").resolve(AbstractSwordInstaller.FILE_LIST_GZ)
        assertTrue(catalogFile.toFile().setLastModified(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000))

        var refreshes = 0
        val cancelled = object : AbstractSwordInstaller(urls) {
            override suspend fun refreshBookListFromServer() {
                refreshes++
                throw CancellationException("caller went away")
            }
        }
        assertFailsWith<CancellationException> { cancelled.loadBookList() }
        assertFailsWith<CancellationException> { cancelled.loadBookList() }

        assertEquals(2, refreshes)
    }
}
