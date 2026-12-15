package org.crosswire.ksword.book.install.sword

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.URLProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileMetadata
import okio.FileSystem
import okio.Path
import okio.SYSTEM
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.crosswire.common.util.IoUtil
import org.crosswire.common.util.Log
import org.crosswire.common.util.WebResource
import org.crosswire.ksword.book.Book
import org.crosswire.ksword.book.BookException
import org.crosswire.ksword.book.BookMetaData
import org.crosswire.ksword.book.Books
import org.crosswire.ksword.book.install.Installer
import org.crosswire.ksword.book.sword.NullBackend
import org.crosswire.ksword.book.sword.SwordBook
import org.crosswire.ksword.book.sword.SwordBookMetaData
import org.crosswire.ksword.book.sword.SwordBookPath
import org.crosswire.ksword.book.sword.SwordConstants
import org.martin.ktar.TarGzExpander

abstract class AbstractSwordInstaller(val installerUrls: InstallerUrls) : Installer {

    companion object {
        /**
         * The sword index file
         */
        val FILE_LIST_GZ: String = "mods.d.tar.gz"

        // A struggling server can trickle bytes forever; give up so the cached copy is used.
        private const val CATALOG_TIMEOUT_MS = 30_000L

        private const val moduleNameKey = "{NAME}"
        private val tempDownloadPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY
    }

    /**
     * A map of the books in this download area
     */
    private var entries: MutableMap<String, Book> = mutableMapOf()

    /**
     * Do we need to reload the index file
     */
    private var loaded: Boolean = false

    override suspend fun getBooks(): List<Book> {
        if (!loaded) {
            loadBookList()
        }
        return entries.values.toList()
    }

    suspend fun install(book: Book) {
        install(book.initials)
    }

    /**
     * Downloads and installs the book, replacing any installed copy. The old copy is only
     * deleted once the download has succeeded, so a failed download leaves it in place.
     */
    suspend fun install(bookInitials: String) = withContext(Dispatchers.IO) {
        val url = getDownloadUrl(bookInitials)
        val zipFile = getZipFile(bookInitials)
        try {
            if (!WebResource().download(url, zipFile)) throw BookException("Empty response from $url")
            // Unpacking overwrites files but never removes them, so clear the old copy first.
            Books.getBook(bookInitials)?.let { installed ->
                (installed.bookMetaData as? SwordBookMetaData)?.driver?.delete(installed)
            }
            install(zipFile)
        } finally {
            FileSystem.SYSTEM.delete(zipFile)
        }
    }

    suspend fun install(zipFile: Path) = withContext(Dispatchers.IO) {
        IoUtil().unpackZip(
            zipFile,
            SwordBookPath.swordBookPath,
            true,
            SwordConstants.DIR_CONF,
            SwordConstants.DIR_DATA
        )

        Books.refresh()
    }

    private fun getDownloadUrl(bookInitials: String) = "https://${installerUrls.host}${installerUrls.packageDir}/$bookInitials.zip"
    private fun getZipFile(bookInitials: String) = tempDownloadPath.resolve("$bookInitials.zip")

    override suspend fun loadBookList(): Unit = withContext(Dispatchers.IO){
        if (!loaded) {
            val catalogFile = getCatalogDirectory().resolve(FILE_LIST_GZ)
            val metadata = if (FileSystem.SYSTEM.exists(catalogFile)) FileSystem.SYSTEM.metadata(catalogFile) else null
            val fileIsEmptyOrMissing = metadata == null || (metadata.size ?: 0L) == 0L
            if (fileIsEmptyOrMissing) {
                refreshBookListFromServer()
            } else if (isStale(metadata)) {
                // Best-effort refresh: fall back to the (usable) cached copy if we're offline.
                try {
                    refreshBookListFromServer()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("Catalog refresh failed for ${installerUrls.name}, using cached copy: ${e.message}")
                }
            }

            val nullBackend = NullBackend()

            TarGzExpander().handleTarGzContent(catalogFile) { name, content ->
                val sbmd = SwordBookMetaData.createFromSource(content)

                if (sbmd.isSupported) {
                    val book: Book = SwordBook(sbmd, nullBackend)
                    entries[sbmd.initials + sbmd.name] = book
                } else {
                    Log.d("Skipping unsupported book: ${sbmd.initials} ${sbmd.getProperty(SwordBookMetaData.KEY_MOD_DRV)} ${sbmd.getProperty(BookMetaData.KEY_VERSIFICATION)} ${sbmd.getProperty(BookMetaData.KEY_SOURCE_TYPE)}")
                }
            }

            loaded = true
        }
    }

    override suspend fun refreshBookListFromServer(): Unit = withContext(Dispatchers.IO){
        val tarGzdownloadUrl = getRemoteCatalogFile()
        val catalogFile = getCatalogDirectory().resolve(FILE_LIST_GZ)
        val tempFile = getCatalogDirectory().resolve("$FILE_LIST_GZ.tmp")
        try {
            val downloaded = WebResource().download(tarGzdownloadUrl, tempFile, CATALOG_TIMEOUT_MS)
            if (!downloaded) throw BookException("Empty response from $tarGzdownloadUrl")
            FileSystem.SYSTEM.atomicMove(tempFile, catalogFile)
            entries.clear()
            loaded = false
        } catch (e: Exception) {
            if (FileSystem.SYSTEM.exists(tempFile)) {
                FileSystem.SYSTEM.delete(tempFile)
            }
            throw e
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun isStale(metadata: FileMetadata): Boolean {
        val lastModified = metadata.lastModifiedAtMillis ?: return false // unknown age → keep the cache
        return Clock.System.now().toEpochMilliseconds() - lastModified > installerUrls.catalogMaxAgeMs
    }

    private fun getRemoteCatalogFile(): String = HttpRequestBuilder().let { builder ->
        builder.url {
            protocol = URLProtocol.HTTPS
            host = installerUrls.host
            encodedPathSegments = listOf(installerUrls.catalogDir, FILE_LIST_GZ)
        }
        builder.build().url.toString()
    }

    private fun getCatalogDirectory(): Path = SwordBookPath.catalogDir.resolve(installerUrls.name)
}