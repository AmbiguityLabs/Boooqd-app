package com.example.openshelf

import com.example.openshelf.auth.NativeGoogleAuthManager
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OpenShelfUnitTest {

    @Test
    fun normalizeWorkerCoverUrl_rewritesLegacyWorkersDevUrls() {
        val legacy = "https://e-bookbdbackend.pasamaraooo49.workers.dev/cover/123e4567-e89b-12d3-a456-426614174000"
        assertEquals(
            "https://api.boooqd.com/cover/123e4567-e89b-12d3-a456-426614174000",
            OpenShelfConfig.normalizeWorkerCoverUrl(legacy),
        )
    }

    @Test
    fun normalizeWorkerCoverUrl_rewritesPluralCoversPathAndHttp() {
        val plural = "http://api.boooqd.com/covers/123e4567-e89b-12d3-a456-426614174000?v=2"
        assertEquals(
            "https://api.boooqd.com/cover/123e4567-e89b-12d3-a456-426614174000?v=2",
            OpenShelfConfig.normalizeWorkerCoverUrl(plural),
        )
    }

    @Test
    fun normalizeWorkerCoverUrl_preservesExternalUrlsAndHandlesBlank() {
        assertNull(OpenShelfConfig.normalizeWorkerCoverUrl(null))
        assertNull(OpenShelfConfig.normalizeWorkerCoverUrl("   "))
        val external = "https://cdn.example.com/covers/book.jpg"
        assertEquals(external, OpenShelfConfig.normalizeWorkerCoverUrl(external))
    }

    @Test
    fun formatters_convertsBengaliDigitsAndCompactNumbers() {
        assertEquals("১২৩৪", Formatters.digits("1234", useBengali = true))
        assertEquals("1234", Formatters.digits("1234", useBengali = false))
        assertEquals("১.৫K", Formatters.number(1500, useBengali = true))
        assertEquals("2.4M", Formatters.number(2_400_000, useBengali = false))
    }

    @Test
    fun formatters_formatsFileSizesAndLanguages() {
        assertEquals("২.৫ MB", Formatters.fileSize((2.5 * 1024 * 1024).toLong(), useBengali = true))
        assertEquals("512 KB", Formatters.fileSize(512L * 1024L, useBengali = false))
        assertEquals("বাংলা", Formatters.langLabel("bn", AppLang.BN))
        assertEquals("Bengali", Formatters.langLabel("bn", AppLang.EN))
    }

    @Test
    fun readingProgress_clampsFractionCorrectly() {
        val prog = ReadingProgress(
            bookId = "b1",
            bookTitle = "Test",
            bookAuthor = "Author",
            coverUrl = null,
            lastPage = 4,
            totalPages = 10,
            updatedAtMillis = 0L,
        )
        assertEquals(0.5f, prog.fraction, 0.001f)
    }

    @Test
    fun coreEngine_bilingualSearchRanksBengaliAndEnglishBooks() {
        val books = listOf(
            Book(id = "b1", title = "হিমু সমগ্র", author = "হুমায়ূন আহমেদ", category = "উপন্যাস", downloadCount = 5000, viewCount = 12000, ratingAvg = 4.9),
            Book(id = "b2", title = "Clean Architecture", author = "Robert C. Martin", category = "Programming", downloadCount = 1800, viewCount = 6000, ratingAvg = 4.7),
            Book(id = "b3", title = "মিসির আলি সমগ্র", author = "হুমায়ূন আহমেদ", category = "রহস্য", downloadCount = 4100, viewCount = 9000, ratingAvg = 4.8),
        )
        val indexed = BoooqdNativeCore.rebuildSearchIndex(books)
        assertEquals(3, indexed)

        val map = books.associateBy { it.id }
        val himuHits = BoooqdNativeCore.instantSearch("হিমু", map)
        assertEquals(listOf("b1"), himuHits.map { it.id })

        val authorHits = BoooqdNativeCore.instantSearch("হুমায়ূন", map)
        assertEquals(2, authorHits.size)
        assertEquals("b1", authorHits.first().id)

        val enHits = BoooqdNativeCore.instantSearch("clean arch", map)
        assertEquals(listOf("b2"), enHits.map { it.id })
    }

    @Test
    fun coreEngine_probesPdfBinaryIntegritySafely() {
        val validPdf = File.createTempFile("boooqd_valid_", ".pdf").apply {
            writeBytes("%PDF-1.7\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF\n".toByteArray())
            deleteOnExit()
        }
        val validProbe = BoooqdNativeCore.probePdfFile(validPdf)
        assertTrue(validProbe.isValidHeader)
        assertTrue(validProbe.hasEofMarker)
        assertFalse(validProbe.isEncrypted)
        assertEquals(1, validProbe.versionMajor)
        assertEquals(7, validProbe.versionMinor)
        assertTrue(validProbe.isReadable)

        val encryptedPdf = File.createTempFile("boooqd_enc_", ".pdf").apply {
            writeBytes("%PDF-1.5\ntrailer << /Encrypt 4 0 R >>\n%%EOF\n".toByteArray())
            deleteOnExit()
        }
        val encProbe = BoooqdNativeCore.probePdfFile(encryptedPdf)
        assertTrue(encProbe.isValidHeader)
        assertTrue(encProbe.isEncrypted)
        assertFalse(encProbe.isReadable)

        val corruptPdf = File.createTempFile("boooqd_bad_", ".pdf").apply {
            writeBytes("<html>404 Not Found</html>".toByteArray())
            deleteOnExit()
        }
        val badProbe = BoooqdNativeCore.probePdfFile(corruptPdf)
        assertFalse(badProbe.isValidHeader)
        assertFalse(badProbe.isReadable)
    }

    @Test
    fun coreEngine_ranksTrendingWithBayesianWeighting() {
        val low = Book(id = "low", title = "Low", author = "A", category = "C", downloadCount = 10, viewCount = 40, ratingAvg = 4.0, ratingCount = 1)
        val high = Book(id = "high", title = "High", author = "B", category = "C", downloadCount = 3000, viewCount = 9000, ratingAvg = 4.8, ratingCount = 150, isFeatured = true)
        val ranked = BoooqdNativeCore.rankTrending(listOf(low, high))
        assertEquals(listOf("high", "low"), ranked.map { it.id })
    }

    @Test
    fun nativeGoogleAuth_generatesUniqueCryptographicNoncesAndValidatesWebClientId() {
        val n1 = NativeGoogleAuthManager.generateRawNonce()
        val n2 = NativeGoogleAuthManager.generateRawNonce()
        assertEquals(64, n1.length)
        assertNotEquals(n1, n2)

        // Known SHA-256 vector for "abc"
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            NativeGoogleAuthManager.sha256Hex("abc"),
        )

        assertFalse(NativeGoogleAuthManager.isWebClientIdConfigured(""))
        assertFalse(NativeGoogleAuthManager.isWebClientIdConfigured("YOUR_GOOGLE_WEB_CLIENT_ID.apps.googleusercontent.com"))
        assertTrue(NativeGoogleAuthManager.isWebClientIdConfigured("1234567890-abcdef123456.apps.googleusercontent.com"))
    }

    @Test
    fun coreEngineV2_singlePassProbeAndHashValidatesAndComputesSha256() {
        val sampleBytes = "%PDF-1.7\n1 0 obj\n<< /Type /Catalog >>\nendobj\n2 0 obj\n<< /Type /Page >>\nendobj\n3 0 obj\n<< /Type /Page >>\nendobj\n%%EOF\n".toByteArray()
        val pdfFile = File.createTempFile("boooqd_v2_", ".pdf").apply {
            writeBytes(sampleBytes)
            deleteOnExit()
        }
        val report = BoooqdNativeCore.probeAndHashPdfFile(pdfFile)
        assertTrue(report.isValidHeader)
        assertTrue(report.hasEofMarker)
        assertFalse(report.isEncrypted)
        assertTrue(report.isReadable)
        assertEquals(2, report.estimatedPages)
        assertEquals(64, report.sha256Hex.length)
        assertEquals(32, report.headHex.length)
        assertEquals("255044462d312e37", report.headHex.take(16))

        val invalidFile = File.createTempFile("boooqd_v2_bad_", ".pdf").apply {
            writeBytes("not a pdf document at all".toByteArray())
            deleteOnExit()
        }
        val badReport = BoooqdNativeCore.probeAndHashPdfFile(invalidFile)
        assertFalse(badReport.isValidHeader)
        assertFalse(badReport.isReadable)
    }

    @Test
    fun coreEngineV2_singlePassAuthorAggregationAndBitsetTopKSearch() {
        val catalog = (1..120).map { i ->
            val author = when {
                i <= 5 -> "হুমায়ূন আহমেদ"
                i <= 8 -> "রবীন্দ্রনাথ ঠাকুর"
                else -> "Author $i"
            }
            Book(
                id = "bk_$i",
                title = if (i == 42) "Rust Systems Mastery" else "Book Title $i",
                author = author,
                category = "Fiction",
                downloadCount = when {
                    i <= 5 -> 500
                    i <= 8 -> 350
                    else -> 20
                },
                viewCount = i * 25,
                ratingAvg = 4.5,
            )
        }

        val authors = BoooqdNativeCore.aggregateAuthors(catalog)
        assertEquals("হুমায়ূন আহমেদ", authors.first().name)
        assertEquals(5, authors.first().bookCount)
        assertEquals(2500, authors.first().totalDownloads)
        assertEquals("রবীন্দ্রনাথ ঠাকুর", authors[1].name)
        assertEquals(3, authors[1].bookCount)
        assertEquals(1050, authors[1].totalDownloads)

        val indexed = BoooqdNativeCore.rebuildSearchIndex(catalog)
        assertEquals(120, indexed)
        val byId = catalog.associateBy { it.id }

        val topHit = BoooqdNativeCore.instantSearch("Rust Systems", byId, limit = 5)
        assertEquals(listOf("bk_42"), topHit.map { it.id })

        val capped = BoooqdNativeCore.instantSearch("Book Title", byId, limit = 10)
        assertEquals(10, capped.size)
    }

    @Test
    fun models_enforceAdminRoleGateAndExactEightMoodPresets() {
        val reader = com.example.openshelf.model.UserProfile(id = "u1", displayName = "Reader", role = "reader")
        val mod = com.example.openshelf.model.UserProfile(id = "u2", displayName = "Mod", role = "moderator")
        val admin = com.example.openshelf.model.UserProfile(id = "u3", displayName = "Admin", role = "admin")

        assertFalse(reader.isAdminOrMod)
        assertTrue(mod.isAdminOrMod)
        assertTrue(admin.isAdminOrMod)
        assertEquals(8, com.example.openshelf.model.BOOOQD_MOOD_PRESETS.size)
    }
}
