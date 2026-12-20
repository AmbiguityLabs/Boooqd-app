package com.example.openshelf

import com.example.openshelf.auth.NativeGoogleAuthManager
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.data.OpenShelfApiClient
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.PdfTicket
import com.example.openshelf.model.ReadingProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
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

        // Priority: explicit override > remote backend > built-in public default
        assertEquals(
            OpenShelfConfig.DEFAULT_GOOGLE_WEB_CLIENT_ID,
            NativeGoogleAuthManager.resolveWebClientId(overrideClientId = "", remoteClientId = null),
        )
        assertEquals(
            "999-remote.apps.googleusercontent.com",
            NativeGoogleAuthManager.resolveWebClientId(
                overrideClientId = "YOUR_GOOGLE_WEB_CLIENT_ID.apps.googleusercontent.com",
                remoteClientId = "999-remote.apps.googleusercontent.com",
            ),
        )
        assertEquals(
            "111-override.apps.googleusercontent.com",
            NativeGoogleAuthManager.resolveWebClientId(
                overrideClientId = "111-override.apps.googleusercontent.com",
                remoteClientId = "999-remote.apps.googleusercontent.com",
            ),
        )

        val verifier = NativeGoogleAuthManager.generatePkceVerifier()
        assertEquals(64, verifier.length)
        val challenge = NativeGoogleAuthManager.pkceCodeChallengeS256(verifier)
        assertTrue(challenge.isNotBlank() && !challenge.contains("="))
        val oauthUrl = NativeGoogleAuthManager.buildSupabaseGoogleOAuthUrl(challenge)
        assertTrue(oauthUrl.contains("provider=google"))
        assertTrue(oauthUrl.contains("code_challenge_method=s256"))
        assertTrue(oauthUrl.contains("com.boooqd.app"))

        assertTrue(NativeGoogleAuthManager.validateEmailPassword("bad-email", "123456", isBn = false) != null)
        assertTrue(NativeGoogleAuthManager.validateEmailPassword("reader@boooqd.com", "123", isBn = true) != null)
        assertNull(NativeGoogleAuthManager.validateEmailPassword("reader@boooqd.com", "secret123", isBn = false))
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
    fun coreEngineV2_pdfWithLeadingBomSlicesHeadHexAtMagicOffset() {
        val bomAndPdf = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x0A) +
            "%PDF-1.7\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF\n".toByteArray()
        val pdfFile = File.createTempFile("boooqd_bom_", ".pdf").apply {
            writeBytes(bomAndPdf)
            deleteOnExit()
        }
        val probed = BoooqdNativeCore.probePdfFile(pdfFile)
        val hashed = BoooqdNativeCore.probeAndHashPdfFile(pdfFile)
        assertTrue(probed.isValidHeader)
        assertTrue(hashed.isValidHeader)
        assertEquals("255044462d312e37", probed.headHex.take(16))
        assertEquals("255044462d312e37", hashed.headHex.take(16))
        assertEquals(32, hashed.headHex.length)
    }

    @Test
    fun hashtagUtils_preservesBengaliMatrasAndCombiningMarks() {
        assertEquals("আগের_বছরের_প্রশ্ন", com.example.openshelf.core.HashtagUtils.normalizeTagName("#আগের_বছরের_প্রশ্ন"))
        assertEquals("মডেল_টেস্ট", com.example.openshelf.core.HashtagUtils.normalizeTagName("মডেল টেস্ট"))
        assertEquals("সাজেশন", com.example.openshelf.core.HashtagUtils.normalizeTagName("#সাজেশন"))

        val extracted = com.example.openshelf.core.HashtagUtils.extractHashtags(
            "বইয়ের নোট\n\n#আগের_বছরের_প্রশ্ন #মডেল_টেস্ট #সাজেশন",
        )
        assertEquals(listOf("আগের_বছরের_প্রশ্ন", "মডেল_টেস্ট", "সাজেশন"), extracted)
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

    @Test
    fun notebookGeometry_simplifiesPointsAndDetectsSmartLineAndCircle() {
        val linePoints = (0..12).map { i ->
            com.example.openshelf.model.PageMarkPoint(0.1f + i * 0.06f, 0.25f + (if (i % 2 == 0) 0.0004f else -0.0004f))
        }
        val simplified = com.example.openshelf.core.NotebookGeometry.simplifyPoints(linePoints, tolerance = 0.002f)
        assertTrue(simplified.size <= 3)

        val snappedLine = com.example.openshelf.core.NotebookGeometry.detectSmartShape(linePoints)
        assertEquals(com.example.openshelf.model.MarkShapeKind.LINE, snappedLine?.shapeKind)

        val circlePoints = (0..36).map { idx ->
            val th = (idx / 36.0) * (2.0 * Math.PI)
            com.example.openshelf.model.PageMarkPoint(
                (0.5 + 0.18 * kotlin.math.cos(th)).toFloat(),
                (0.5 + 0.18 * kotlin.math.sin(th)).toFloat(),
            )
        }
        val snappedCircle = com.example.openshelf.core.NotebookGeometry.detectSmartShape(circlePoints)
        assertEquals(com.example.openshelf.model.MarkShapeKind.CIRCLE, snappedCircle?.shapeKind)
    }

    @Test
    fun notebookGeometry_partialEraserSplitsInkStrokeIntoTwoCleanSegments() {
        val horizontalStroke = com.example.openshelf.model.PageMark(
            id = "stroke_1",
            pageIndex = 0,
            scope = "notebook",
            kind = com.example.openshelf.model.PageMarkKind.INK,
            strokeWidth = 0.004f,
            points = (0..20).map { i ->
                com.example.openshelf.model.PageMarkPoint(0.1f + i * 0.04f, 0.5f)
            },
        )
        val otherPageStroke = horizontalStroke.copy(id = "stroke_other", pageIndex = 1)

        val res = com.example.openshelf.core.NotebookGeometry.computeEraseStep(
            marks = listOf(horizontalStroke, otherPageStroke),
            pageIndex = 0,
            scope = "notebook",
            ePrev = com.example.openshelf.model.PageMarkPoint(0.50f, 0.45f),
            eCurr = com.example.openshelf.model.PageMarkPoint(0.50f, 0.55f),
            radius = 0.05f,
        )

        assertTrue(res.changed)
        val page0Marks = res.marks.filter { it.pageIndex == 0 }
        assertEquals(2, page0Marks.size)
        assertTrue(page0Marks[0].points.last().x < 0.48f)
        assertTrue(page0Marks[1].points.first().x > 0.52f)
        assertEquals(1, res.marks.count { it.pageIndex == 1 })
    }

    @Test
    fun notebookGeometry_parsesTogglesChecklistsAndBuildsMarkdownGuide() {
        val raw = "Lesson Summary\n- [ ] Review Chapter 1\n- [x] Solve Problems"
        val parsed = com.example.openshelf.core.NotebookGeometry.parseNoteLines(raw)
        assertEquals(3, parsed.size)
        val toggled = com.example.openshelf.core.NotebookGeometry.toggleChecklistLine(raw, 1)
        assertTrue(toggled.contains("- [x] Review Chapter 1"))

        val md = com.example.openshelf.core.NotebookGeometry.buildNotebookMarkdown(
            bookTitle = "Physics 101",
            bookAuthor = "Dr. Rahman",
            marks = listOf(
                com.example.openshelf.model.PageMark(
                    id = "n1",
                    pageIndex = 2,
                    scope = "notebook",
                    kind = com.example.openshelf.model.PageMarkKind.STICKY,
                    text = "E = mc^2",
                    keyCard = true,
                ),
            ),
        )
        assertTrue(md.contains("# Physics 101"))
        assertTrue(md.contains("## Page 3"))
        assertTrue(md.contains("**[KEY]** E = mc^2"))
    }

    @Test
    fun pdfInspector_searchesUncompressedPdfTextStreams() {
        val streamBody = "BT /F1 12 Tf 72 720 Td (Hello Quantum Mechanics World) Tj ET"
        val pdfBytes = (
            "%PDF-1.4\n" +
                "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n" +
                "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n" +
                "3 0 obj\n<< /Type /Page /Parent 2 0 R /Contents 4 0 R >>\nendobj\n" +
                "4 0 obj\n<< /Length ${streamBody.length} >>\nstream\n$streamBody\nendstream\nendobj\n" +
                "%%EOF\n"
            ).toByteArray(Charsets.ISO_8859_1)

        val pdfFile = File.createTempFile("inspect_search_", ".pdf").apply {
            writeBytes(pdfBytes)
            deleteOnExit()
        }
        val hits = com.example.openshelf.core.PdfDocumentInspector.searchPdfStreams(pdfFile, "quantum", pageCount = 1)
        assertEquals(1, hits.size)
        assertEquals(0, hits.first().pageIndex)
        assertEquals(1, hits.first().matchCount)
    }

    @Test
    fun apiClient_detectsJwtExpirationWithinBufferAndRejectsMalformedTokens() {
        fun encodeBase64Url(raw: String): String {
            val std = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(Charsets.UTF_8))
            return std
        }
        val header = encodeBase64Url("""{"alg":"HS256","typ":"JWT"}""")
        val now = 1_750_000_000L

        val expiredJwt = "$header.${encodeBase64Url("""{"sub":"u1","exp":${now - 10}}""")}.sig"
        val soonExpiringJwt = "$header.${encodeBase64Url("""{"sub":"u1","exp":${now + 30}}""")}.sig"
        val freshJwt = "$header.${encodeBase64Url("""{"sub":"u1","exp":${now + 3600}}""")}.sig"

        assertTrue(OpenShelfApiClient.isJwtExpiringSoon(expiredJwt, bufferSec = 60L, nowEpochSec = now))
        assertTrue(OpenShelfApiClient.isJwtExpiringSoon(soonExpiringJwt, bufferSec = 60L, nowEpochSec = now))
        assertFalse(OpenShelfApiClient.isJwtExpiringSoon(freshJwt, bufferSec = 60L, nowEpochSec = now))
        assertTrue(OpenShelfApiClient.isJwtExpiringSoon("", bufferSec = 60L, nowEpochSec = now))
        assertTrue(OpenShelfApiClient.isJwtExpiringSoon("not-a-jwt", bufferSec = 60L, nowEpochSec = now))
    }

    @Test
    fun apiClient_identifiesPrivateFileUrlsExtractsTicketHeaderAndParsesContentRange() {
        assertTrue(
            OpenShelfApiClient.isProtectedOrPrivateFileUrl(
                "https://huggingface.co/datasets/mdmahbub2024/e-bookBd/resolve/main/books/test.pdf",
            ),
        )
        assertTrue(
            OpenShelfApiClient.isProtectedOrPrivateFileUrl(
                "https://api.boooqd.com/file/123e4567-e89b-12d3-a456-426614174000?t=abc",
            ),
        )
        assertFalse(OpenShelfApiClient.isProtectedOrPrivateFileUrl("https://cdn.example.com/open/sample.pdf"))
        assertFalse(OpenShelfApiClient.isProtectedOrPrivateFileUrl(""))

        val extracted = OpenShelfApiClient.extractCleanTicketRequest(
            "https://api.boooqd.com/file/123e4567-e89b-12d3-a456-426614174000?t=signed_tok_123&dl=1",
        )
        assertEquals(
            "https://api.boooqd.com/file/123e4567-e89b-12d3-a456-426614174000?dl=1",
            extracted.cleanUrl,
        )
        assertEquals("signed_tok_123", extracted.ticketToken)

        val plain = OpenShelfApiClient.extractCleanTicketRequest("https://cdn.example.com/open/sample.pdf")
        assertEquals("https://cdn.example.com/open/sample.pdf", plain.cleanUrl)
        assertNull(plain.ticketToken)

        assertEquals(1234567L, OpenShelfApiClient.parseContentRangeTotal("bytes 0-524287/1234567"))
        assertNull(OpenShelfApiClient.parseContentRangeTotal("bytes 0-524287/*"))
        assertNull(OpenShelfApiClient.parseContentRangeTotal(null))
    }

    @Test
    fun pdfInspector_extractsOutlinesStreamingWhileSkippingLargeBinaryStreams() = kotlinx.coroutines.runBlocking {
        val dummyBinaryPayload = ByteArray(256 * 1024) { (it % 251).toByte() }
        val pdfBytes = buildString {
            append("%PDF-1.6\n")
            append("1 0 obj\n<< /Type /Catalog /Pages 2 0 R /Outlines 10 0 R >>\nendobj\n")
            append("2 0 obj\n<< /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >>\nendobj\n")
            append("3 0 obj\n<< /Type /Page /Parent 2 0 R /Contents 5 0 R >>\nendobj\n")
            append("4 0 obj\n<< /Type/Page /Parent 2 0 R /Contents 6 0 R >>\nendobj\n")
            append("5 0 obj\n<< /Length ${dummyBinaryPayload.size} /Subtype /Image /Filter /DCTDecode >>\nstream\n")
        }.toByteArray(Charsets.ISO_8859_1) + dummyBinaryPayload + buildString {
            append("\nendstream\nendobj\n")
            append("6 0 obj\n<< /Length 44 >>\nstream\nBT (Physics Chapter Two) Tj ET\nendstream\nendobj\n")
            append("10 0 obj\n<< /Type /Outlines /First 11 0 R /Last 12 0 R >>\nendobj\n")
            append("11 0 obj\n<< /Title (Introduction) /Parent 10 0 R /Next 12 0 R /Dest [3 0 R /Fit] >>\nendobj\n")
            append("12 0 obj\n<< /Title (Chapter 2 \\(Stream\\)) /Parent 10 0 R /Dest [4 0 R /Fit] >>\nendobj\n")
            append("%%EOF\n")
        }.toByteArray(Charsets.ISO_8859_1)

        val pdfFile = File.createTempFile("inspect_outlines_", ".pdf").apply {
            writeBytes(pdfBytes)
            deleteOnExit()
        }

        val outlines = com.example.openshelf.core.PdfDocumentInspector.extractOutlines(pdfFile, pageCount = 2)
        assertEquals(2, outlines.size)
        assertEquals("Introduction", outlines[0].title)
        assertEquals(0, outlines[0].pageIndex)
        assertEquals("Chapter 2 (Stream)", outlines[1].title)
        assertEquals(1, outlines[1].pageIndex)

        val hits = com.example.openshelf.core.PdfDocumentInspector.searchPdfStreams(pdfFile, "physics", pageCount = 2)
        assertEquals(1, hits.size)
        assertEquals(1, hits.first().pageIndex)
    }

    @Test
    fun apiClient_validatesCachedPdfTicketAgainstExpirationAndBlankUrl() {
        val now = 1_750_000_000L
        val validTicket = PdfTicket(
            url = "https://api.boooqd.com/file/123e4567-e89b-12d3-a456-426614174000?t=tok",
            scope = "read",
            bookId = "123e4567-e89b-12d3-a456-426614174000",
            exp = now + 600L,
        )
        assertTrue(
            OpenShelfApiClient.isTicketStillValid(
                ticket = validTicket,
                cachedAtEpochSec = now,
                nowEpochSec = now,
            ),
        )

        val expiringSoonTicket = validTicket.copy(exp = now + 30L)
        assertFalse(
            OpenShelfApiClient.isTicketStillValid(
                ticket = expiringSoonTicket,
                cachedAtEpochSec = now,
                nowEpochSec = now,
            ),
        )

        val expiredTicket = validTicket.copy(exp = now - 10L)
        assertFalse(
            OpenShelfApiClient.isTicketStillValid(
                ticket = expiredTicket,
                cachedAtEpochSec = now - 300L,
                nowEpochSec = now,
            ),
        )

        val fallbackFreshTicket = validTicket.copy(exp = 0L)
        assertTrue(
            OpenShelfApiClient.isTicketStillValid(
                ticket = fallbackFreshTicket,
                cachedAtEpochSec = now - 100L,
                nowEpochSec = now,
            ),
        )
        assertFalse(
            OpenShelfApiClient.isTicketStillValid(
                ticket = fallbackFreshTicket,
                cachedAtEpochSec = now - 1000L,
                nowEpochSec = now,
            ),
        )

        val blankUrlTicket = validTicket.copy(url = "   ")
        assertFalse(
            OpenShelfApiClient.isTicketStillValid(
                ticket = blankUrlTicket,
                cachedAtEpochSec = now,
                nowEpochSec = now,
            ),
        )
    }

    @Test
    fun apiClient_resolvesRelativeTicketUrlsExtractsClaimsAndChecksWorkerDomain() {
        val relative = OpenShelfApiClient.extractCleanTicketRequest("/file/book-123?t=tok_xyz")
        assertEquals("https://api.boooqd.com/file/book-123", relative.cleanUrl)
        assertEquals("tok_xyz", relative.ticketToken)

        val separateToken = OpenShelfApiClient.extractCleanTicketRequest(
            rawUrl = "https://api.boooqd.com/file/book-123",
            explicitToken = "separate_tok",
        )
        assertEquals("https://api.boooqd.com/file/book-123", separateToken.cleanUrl)
        assertEquals("separate_tok", separateToken.ticketToken)

        assertTrue(OpenShelfApiClient.isWorkerDomainUrl("https://api.boooqd.com/file/book-123?t=1"))
        assertTrue(OpenShelfApiClient.isWorkerDomainUrl("/file/book-123"))
        assertFalse(OpenShelfApiClient.isWorkerDomainUrl("https://huggingface.co/datasets/x/y/z.pdf"))

        fun encodeB64(raw: String): String =
            java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(Charsets.UTF_8))

        val header = encodeB64("""{"alg":"HS256","typ":"JWT"}""")
        val payload = encodeB64("""{"sub":"uid-42","email":"reader@example.com","role":"authenticated"}""")
        val jwt = "$header.$payload.sig"
        assertEquals("uid-42", OpenShelfApiClient.extractJwtClaim(jwt, "sub"))
        assertEquals("reader@example.com", OpenShelfApiClient.extractJwtClaim(jwt, "email"))
        assertNull(OpenShelfApiClient.extractJwtClaim("invalid", "sub"))
    }

    @Test
    fun apiClient_attachesWorkerOriginAndRefererHeadersOnlyForWorkerHosts() {
        val workerReq = okhttp3.Request.Builder()
            .url("https://api.boooqd.com/download/ticket")
            .build()
        val decoratedWorker = OpenShelfApiClient.applyWorkerHeadersIfNeeded(workerReq)
        assertEquals(OpenShelfConfig.WEB_BASE_URL, decoratedWorker.header("Origin"))
        assertEquals("${OpenShelfConfig.WEB_BASE_URL}/", decoratedWorker.header("Referer"))

        val legacyWorkerReq = okhttp3.Request.Builder()
            .url("https://e-bookbdbackend.pasamaraooo49.workers.dev/me/quota")
            .build()
        val decoratedLegacy = OpenShelfApiClient.applyWorkerHeadersIfNeeded(legacyWorkerReq)
        assertEquals(OpenShelfConfig.WEB_BASE_URL, decoratedLegacy.header("Origin"))
        assertEquals("${OpenShelfConfig.WEB_BASE_URL}/", decoratedLegacy.header("Referer"))

        val supabaseReq = okhttp3.Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/books")
            .build()
        val untouchedSupabase = OpenShelfApiClient.applyWorkerHeadersIfNeeded(supabaseReq)
        assertNull(untouchedSupabase.header("Origin"))
        assertNull(untouchedSupabase.header("Referer"))

        val hfReq = okhttp3.Request.Builder()
            .url("https://cdn-lfs.huggingface.co/datasets/x/y/z.pdf")
            .build()
        val untouchedHf = OpenShelfApiClient.applyWorkerHeadersIfNeeded(hfReq)
        assertNull(untouchedHf.header("Origin"))
        assertNull(untouchedHf.header("Referer"))
        assertNull(untouchedHf.header("X-App-Key"))

        val keyedWorker = OpenShelfApiClient.applyWorkerHeadersIfNeeded(workerReq, nativeAppKey = "secret-key-123")
        assertEquals("secret-key-123", keyedWorker.header("X-App-Key"))
        val untouchedKeyedSupabase = OpenShelfApiClient.applyWorkerHeadersIfNeeded(supabaseReq, nativeAppKey = "secret-key-123")
        assertNull(untouchedKeyedSupabase.header("X-App-Key"))
    }

    @Test
    fun pdfPageCacheEngine_usesArgb8888RequiredByAndroidPdfRenderer() {
        assertEquals(
            android.graphics.Bitmap.Config.ARGB_8888,
            com.example.openshelf.core.PdfPageCacheEngine.RENDER_BITMAP_CONFIG,
        )
    }

    @Test
    fun resolveAppLang_defaultsToEnglishFollowsSystemBnAndRespectsExplicitChoice() {
        assertEquals(AppLang.EN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.SYSTEM, "en"))
        assertEquals(AppLang.EN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.SYSTEM, "fr"))
        assertEquals(AppLang.EN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.SYSTEM, ""))
        assertEquals(AppLang.BN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.SYSTEM, "bn"))
        assertEquals(AppLang.BN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.SYSTEM, "BN"))
        assertEquals(AppLang.EN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.EN, "bn"))
        assertEquals(AppLang.BN, com.example.openshelf.model.resolveAppLang(com.example.openshelf.model.AppLangSetting.BN, "en"))
    }

    @Test
    fun authorShowcasePrefs_defaultsAndCustomSectionsPreserveTopTenCap() {
        val defaults = com.example.openshelf.model.AuthorShowcasePrefs()
        assertEquals(
            listOf(
                com.example.openshelf.model.ShowcaseSection.TOP_TEN,
                com.example.openshelf.model.ShowcaseSection.BOOKS,
                com.example.openshelf.model.ShowcaseSection.BOOKLISTS,
            ),
            defaults.sectionOrder,
        )
        assertTrue(defaults.top10BookIds.isEmpty())

        val custom = com.example.openshelf.model.AuthorShowcasePrefs(
            customTagline = "Curated Fiction",
            sectionOrder = listOf(
                com.example.openshelf.model.ShowcaseSection.BOOKLISTS,
                com.example.openshelf.model.ShowcaseSection.BOOKS,
                com.example.openshelf.model.ShowcaseSection.TOP_TEN,
            ),
            top10BookIds = (1..12).map { "b$it" }.take(10),
        )
        assertEquals(10, custom.top10BookIds.size)
        assertEquals(com.example.openshelf.model.ShowcaseSection.BOOKLISTS, custom.sectionOrder.first())
    }

    @Test
    fun feedPreferences_normalizesOrderAndPreventsHidingAllSections() {
        val rawOrder = listOf(
            com.example.openshelf.model.HomeFeedSectionId.TOP_TEN,
            com.example.openshelf.model.HomeFeedSectionId.TOP_TEN,
        )
        val normalized = com.example.openshelf.model.FeedPreferences.normalizeOrder(
            raw = rawOrder,
            all = com.example.openshelf.model.HomeFeedSectionId.entries,
        )
        assertEquals(
            listOf(
                com.example.openshelf.model.HomeFeedSectionId.TOP_TEN,
                com.example.openshelf.model.HomeFeedSectionId.HERO_POSTER,
                com.example.openshelf.model.HomeFeedSectionId.CONTINUE_READING,
            ),
            normalized,
        )

        val allHidden = com.example.openshelf.model.HomeFeedSectionId.entries.toSet()
        val safeHidden = com.example.openshelf.model.FeedPreferences.normalizeHidden(allHidden, normalized)
        assertFalse(com.example.openshelf.model.HomeFeedSectionId.TOP_TEN in safeHidden)
        assertEquals(2, safeHidden.size)

        val libPrefs = com.example.openshelf.model.FeedPreferences(
            libraryOrder = listOf(
                com.example.openshelf.model.LibraryFeedId.BOOKMARKS,
                com.example.openshelf.model.LibraryFeedId.READING,
                com.example.openshelf.model.LibraryFeedId.BOOKLISTS,
                com.example.openshelf.model.LibraryFeedId.HISTORY,
                com.example.openshelf.model.LibraryFeedId.UPLOADS,
            ),
            libraryHidden = setOf(com.example.openshelf.model.LibraryFeedId.BOOKMARKS),
        )
        assertEquals(com.example.openshelf.model.LibraryFeedId.READING, libPrefs.defaultLibraryFeed)
        assertEquals(4, libPrefs.visibleLibraryFeeds.size)
    }

    @Test
    fun menuShortcuts_normalizesOrderAndRespectsVisibleShortcuts() {
        val defaultPrefs = com.example.openshelf.model.FeedPreferences()
        assertTrue(com.example.openshelf.model.MenuShortcutId.TOGGLE_THEME in defaultPrefs.visibleMenuShortcuts)
        assertTrue(com.example.openshelf.model.MenuShortcutId.CONTINUE_READING in defaultPrefs.visibleMenuShortcuts)
        assertFalse(com.example.openshelf.model.MenuShortcutId.HOME in defaultPrefs.visibleMenuShortcuts)

        val customOrder = com.example.openshelf.model.FeedPreferences.normalizeOrder(
            raw = listOf(
                com.example.openshelf.model.MenuShortcutId.SETTINGS,
                com.example.openshelf.model.MenuShortcutId.TOGGLE_THEME,
                com.example.openshelf.model.MenuShortcutId.SETTINGS,
            ),
            all = com.example.openshelf.model.MenuShortcutId.entries,
        )
        assertEquals(com.example.openshelf.model.MenuShortcutId.entries.size, customOrder.size)
        assertEquals(com.example.openshelf.model.MenuShortcutId.SETTINGS, customOrder.first())

        val allHidden = com.example.openshelf.model.MenuShortcutId.entries.toSet()
        val safeHidden = com.example.openshelf.model.FeedPreferences.normalizeHidden(allHidden, customOrder)
        assertFalse(com.example.openshelf.model.MenuShortcutId.SETTINGS in safeHidden)

        val customPrefs = com.example.openshelf.model.FeedPreferences(
            menuOrder = customOrder,
            menuHidden = safeHidden,
        )
        assertEquals(listOf(com.example.openshelf.model.MenuShortcutId.SETTINGS), customPrefs.visibleMenuShortcuts)
    }

    @Test
    fun pdfRangeStream_clampsBlockSizeComputesAlignedRangesAndAssemblesCrossBlockReads() {
        // Respects PDFGate max_chunk_bytes cap while defaulting to 512 KB
        assertEquals(512 * 1024, com.example.openshelf.core.PdfGateRangeStreamSource.chooseBlockSize(1024L * 1024L))
        assertEquals(128 * 1024, com.example.openshelf.core.PdfGateRangeStreamSource.chooseBlockSize(128L * 1024L))
        assertEquals(64 * 1024, com.example.openshelf.core.PdfGateRangeStreamSource.chooseBlockSize(16L * 1024L))
        assertEquals(512 * 1024, com.example.openshelf.core.PdfGateRangeStreamSource.chooseBlockSize(null))

        // Aligned HTTP Range bounds + EOF clamping
        assertEquals(0L to 262143L, com.example.openshelf.core.PdfGateRangeStreamSource.computeBlockRange(0, 262144, null))
        assertEquals(262144L to 399999L, com.example.openshelf.core.PdfGateRangeStreamSource.computeBlockRange(1, 262144, 400000L))

        // Cross-block read assembly & EOF truncation
        val fullPayload = ByteArray(100) { i -> (i + 1).toByte() }
        val blockSize = 32
        val loadedBlocks = mutableListOf<Int>()
        val dest = ByteArray(50)
        val bytesRead = com.example.openshelf.core.PdfGateRangeStreamSource.readRangeIntoBuffer(
            offset = 20L,
            size = 50,
            dest = dest,
            totalSize = fullPayload.size.toLong(),
            blockSize = blockSize,
            loadBlock = { idx ->
                loadedBlocks.add(idx)
                val s = idx * blockSize
                val e = minOf(s + blockSize, fullPayload.size)
                fullPayload.copyOfRange(s, e)
            },
        )
        assertEquals(50, bytesRead)
        assertEquals(listOf(0, 1, 2), loadedBlocks)
        for (i in 0 until 50) {
            assertEquals((20 + i + 1).toByte(), dest[i])
        }

        // EOF clamp at end of file
        val tailBuf = ByteArray(30)
        val tailRead = com.example.openshelf.core.PdfGateRangeStreamSource.readRangeIntoBuffer(
            offset = 90L,
            size = 30,
            dest = tailBuf,
            totalSize = fullPayload.size.toLong(),
            blockSize = blockSize,
            loadBlock = { idx ->
                val s = idx * blockSize
                val e = minOf(s + blockSize, fullPayload.size)
                fullPayload.copyOfRange(s, e)
            },
        )
        assertEquals(10, tailRead)
        assertEquals(91.toByte(), tailBuf[0])
        assertEquals(100.toByte(), tailBuf[9])

        // Header verification
        assertTrue(com.example.openshelf.core.PdfGateRangeStreamSource.hasValidPdfHeader("%PDF-1.7\n...".toByteArray()))
        assertFalse(com.example.openshelf.core.PdfGateRangeStreamSource.hasValidPdfHeader("<html>403 Forbidden</html>".toByteArray()))
    }

    @Test
    fun pdfColorFilters_smartInversionDarkensWhitePreservesHuesAndNeverForcesInversionWhenOff() {
        val smart = com.example.openshelf.core.PdfColorFilters.buildColorMatrixValues(
            theme = com.example.openshelf.model.ReaderTheme.PAPER,
            invertMode = com.example.openshelf.model.PdfInvertMode.SMART,
        )!!

        // White page background -> deep OLED charcoal (< 25)
        val (wR, wG, wB) = com.example.openshelf.core.PdfColorFilters.applyMatrixToRgb(smart, 255f, 255f, 255f)
        assertTrue("Expected dark white-inversion R=$wR", wR < 25f)
        assertTrue("Expected dark white-inversion G=$wG", wG < 25f)
        assertTrue("Expected dark white-inversion B=$wB", wB < 25f)

        // Black text -> crisp off-white (> 220)
        val (bR, bG, bB) = com.example.openshelf.core.PdfColorFilters.applyMatrixToRgb(smart, 0f, 0f, 0f)
        assertTrue("Expected light black-inversion R=$bR", bR > 220f)
        assertTrue("Expected light black-inversion G=$bG", bG > 220f)
        assertTrue("Expected light black-inversion B=$bB", bB > 220f)

        // Pure red photo/heading MUST stay red-dominant (not flip to cyan!)
        val (redR, redG, redB) = com.example.openshelf.core.PdfColorFilters.applyMatrixToRgb(smart, 220f, 30f, 30f)
        assertTrue("Expected red to remain red-dominant: ($redR, $redG, $redB)", redR > redG && redR > redB)

        // Pure blue photo/heading MUST stay blue-dominant (not flip to yellow!)
        val (blueR, blueG, blueB) = com.example.openshelf.core.PdfColorFilters.applyMatrixToRgb(smart, 30f, 60f, 220f)
        assertTrue("Expected blue to remain blue-dominant: ($blueR, $blueG, $blueB)", blueB > blueR && blueB > blueG)

        // Turning inversion OFF in DARK reader theme must NOT invert white into black!
        val darkOff = com.example.openshelf.core.PdfColorFilters.buildColorMatrixValues(
            theme = com.example.openshelf.model.ReaderTheme.DARK,
            invertMode = com.example.openshelf.model.PdfInvertMode.OFF,
        )!!
        val (offR, offG, offB) = com.example.openshelf.core.PdfColorFilters.applyMatrixToRgb(darkOff, 255f, 255f, 255f)
        assertTrue("OFF mode in Dark theme must not invert white: ($offR, $offG, $offB)", offR > 180f && offG > 180f && offB > 180f)
    }

    @Test
    fun humanMessages_translatesRawExceptionsWithoutLeakingDeveloperJargon() {
        val offlineMsg = com.example.openshelf.data.HumanMessages.fromThrowable(
            java.net.UnknownHostException("Unable to resolve host api.boooqd.com"),
            AppLang.EN,
        )
        assertTrue(offlineMsg.contains("internet", ignoreCase = true))
        assertFalse(offlineMsg.contains("UnknownHostException"))
        assertFalse(offlineMsg.contains("api.boooqd.com"))

        val timeoutMsg = com.example.openshelf.data.HumanMessages.fromThrowable(
            java.net.SocketTimeoutException("timeout"),
            AppLang.EN,
        )
        assertTrue(
            timeoutMsg.contains("timed out", ignoreCase = true) ||
                timeoutMsg.contains("try again", ignoreCase = true),
        )
        assertFalse(timeoutMsg.contains("SocketTimeoutException"))

        val serverMsg = com.example.openshelf.data.HumanMessages.fromThrowable(
            com.example.openshelf.data.OpenShelfApiException(502, "PDFGate HTTP 502 Bad Gateway Supabase error"),
            AppLang.EN,
        )
        assertFalse(serverMsg.contains("PDFGate"))
        assertFalse(serverMsg.contains("Supabase"))
        assertFalse(serverMsg.contains("502"))
        assertFalse(serverMsg.contains("HTTP"))

        val authMsg = com.example.openshelf.data.HumanMessages.fromThrowable(
            com.example.openshelf.data.OpenShelfApiException(401, "JWT expired"),
            AppLang.BN,
        )
        assertFalse(authMsg.contains("JWT"))
        assertFalse(authMsg.contains("401"))
    }

    @Test
    fun theme_solidAndMildTintedBackgroundsBlendSmoothly() {
        com.example.openshelf.model.BrandPalette.entries.forEach { palette ->
            listOf(false, true).forEach { isDark ->
                val neutral = com.example.openshelf.ui.theme.resolveBoooqdColorScheme(
                    isDark = isDark,
                    palette = palette,
                    colorTone = com.example.openshelf.model.ColorTone.NEUTRAL,
                )
                val tinted = com.example.openshelf.ui.theme.resolveBoooqdColorScheme(
                    isDark = isDark,
                    palette = palette,
                    colorTone = com.example.openshelf.model.ColorTone.TINTED,
                )
                val vivid = com.example.openshelf.ui.theme.resolveBoooqdColorScheme(
                    isDark = isDark,
                    palette = palette,
                    colorTone = com.example.openshelf.model.ColorTone.VIVID,
                )

                assertEquals(1.0f, neutral.background.alpha, 0.001f)
                assertEquals(1.0f, tinted.background.alpha, 0.001f)
                assertEquals(1.0f, vivid.background.alpha, 0.001f)
                if (isDark) {
                    assertEquals(neutral.background, tinted.background)
                    assertNotEquals(neutral.surfaceVariant, tinted.surfaceVariant)
                    assertNotEquals(tinted.surfaceVariant, vivid.surfaceVariant)
                } else {
                    assertNotEquals(neutral.background, tinted.background)
                    assertNotEquals(tinted.background, vivid.background)
                }

                if (isDark) {
                    assertTrue(
                        "Tinted dark bg should stay very mild/dark for $palette",
                        tinted.background.red < 0.12f && tinted.background.green < 0.12f && tinted.background.blue < 0.12f,
                    )
                } else {
                    assertTrue(
                        "Tinted light bg should stay very mild/soft for $palette",
                        tinted.background.red > 0.90f && tinted.background.green > 0.90f && tinted.background.blue > 0.90f,
                    )
                }

                val tintedGlass = com.example.openshelf.ui.theme.resolveBoooqdGlassTokens(
                    isDark = isDark,
                    colorScheme = tinted,
                    colorTone = com.example.openshelf.model.ColorTone.TINTED,
                )
                val neutralGlass = com.example.openshelf.ui.theme.resolveBoooqdGlassTokens(
                    isDark = isDark,
                    colorScheme = neutral,
                    colorTone = com.example.openshelf.model.ColorTone.NEUTRAL,
                )
                assertEquals(
                    "Cards should stay crisp opaque surfaces for $palette (isDark=$isDark)",
                    1.0f,
                    tintedGlass.cardBg.alpha,
                    0.001f,
                )
                assertEquals(1.0f, neutralGlass.cardBg.alpha, 0.001f)
                assertNotEquals(
                    "Tinted subtle card surface should subtly reflect palette accent for $palette (isDark=$isDark)",
                    neutralGlass.cardSubtleBg,
                    tintedGlass.cardSubtleBg,
                )
            }
        }
    }

    @Test
    fun bottomNav_scrollHideStopRevealDoubleTapAndHoldReveal() {
        val state = com.example.openshelf.ui.components.BoooqdScrollCollapseState()
        assertFalse(state.isActivelyScrolling)
        assertFalse(state.isBottomNavHoldRevealed)
        assertFalse(state.isBottomNavForceRevealed)

        // Small jitter below threshold does not slip bottom nav invisible
        state.onVerticalScrollDelta(2.5f)
        assertFalse(state.isActivelyScrolling)

        // Real vertical scroll slips bottom nav invisible
        state.onVerticalScrollDelta(14f)
        assertTrue(state.isActivelyScrolling)
        assertTrue(state.scrollPulseToken > 0)

        // Stopping scroll reveals bottom nav immediately
        state.onVerticalScrollStopped()
        assertFalse(state.isActivelyScrolling)

        // Hold on bottom nav spot cancels scroll hide and keeps nav available
        state.onVerticalScrollDelta(12f)
        assertTrue(state.isActivelyScrolling)
        state.revealBottomNav(fromHold = true)
        assertFalse(state.isActivelyScrolling)
        assertTrue(state.isBottomNavHoldRevealed)

        // Subsequent scroll re-engages slip-invisible hiding
        state.onVerticalScrollDelta(10f)
        assertTrue(state.isActivelyScrolling)
        assertFalse(state.isBottomNavHoldRevealed)

        // Double tap reveals bottom nav immediately
        state.revealBottomNav(fromHold = false)
        assertFalse(state.isActivelyScrolling)
        assertTrue(state.isBottomNavForceRevealed)
    }

    @Test
    fun appUpdateChecker_comparesSemVerAndSelectsHighestApkRelease() {
        assertTrue(com.example.openshelf.data.AppUpdateChecker.compareSemVer("v1.0.12", "1.0.2") > 0)
        assertTrue(com.example.openshelf.data.AppUpdateChecker.compareSemVer("v1.1.0", "1.0.99") > 0)
        assertEquals(0, com.example.openshelf.data.AppUpdateChecker.compareSemVer("v1.0.0", "1.0"))
        assertTrue(com.example.openshelf.data.AppUpdateChecker.compareSemVer("1.0.5", "1.0.5-beta.1") > 0)

        // Local build with same versionCode=10 but older versionName "1.0" MUST detect v1.0.10 update
        assertTrue(
            com.example.openshelf.data.AppUpdateChecker.isReleaseNewer(
                installedVersionCode = 10,
                installedVersionName = "1.0",
                remoteVersionCode = 10,
                remoteVersionName = "1.0.10",
            ),
        )
        // Same versionName but higher remote versionCode MUST detect update
        assertTrue(
            com.example.openshelf.data.AppUpdateChecker.isReleaseNewer(
                installedVersionCode = 10,
                installedVersionName = "1.0.10",
                remoteVersionCode = 11,
                remoteVersionName = "1.0.10",
            ),
        )
        // Already on latest
        assertFalse(
            com.example.openshelf.data.AppUpdateChecker.isReleaseNewer(
                installedVersionCode = 12,
                installedVersionName = "1.0.12",
                remoteVersionCode = 12,
                remoteVersionName = "1.0.12",
            ),
        )

        val releasesJson = """
            [
              {
                "tag_name": "v1.0.4",
                "name": "boooqd v1.0.4",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-01-01T00:00:00Z",
                "html_url": "https://github.com/AmbiguityLabs/Boooqd-app/releases/tag/v1.0.4",
                "body": "<!-- boooqd-meta: VERSION_CODE:4 CERT_SHA256:AA:BB -->",
                "assets": [
                  { "name": "app-release.apk", "size": 25000000, "browser_download_url": "https://github.com/AmbiguityLabs/Boooqd-app/releases/download/v1.0.4/app-release.apk" }
                ]
              },
              {
                "tag_name": "v1.0.14",
                "name": "boooqd v1.0.14",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-01-10T00:00:00Z",
                "html_url": "https://github.com/AmbiguityLabs/Boooqd-app/releases/tag/v1.0.14",
                "body": "- Faster PDF streaming\n<!-- boooqd-meta: VERSION_CODE:14 CERT_SHA256:AA:BB APK_SHA256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef -->",
                "assets": [
                  { "name": "boooqd-v1.0.14-release.apk", "size": 28400000, "browser_download_url": "https://github.com/AmbiguityLabs/Boooqd-app/releases/download/v1.0.14/boooqd-v1.0.14-release.apk" },
                  { "name": "version.json", "size": 512, "browser_download_url": "https://github.com/AmbiguityLabs/Boooqd-app/releases/download/v1.0.14/version.json" }
                ]
              },
              {
                "tag_name": "v1.0.99",
                "name": "Draft Release",
                "draft": true,
                "prerelease": false,
                "published_at": "2026-01-12T00:00:00Z",
                "html_url": "https://github.com/AmbiguityLabs/Boooqd-app/releases/tag/v1.0.99",
                "body": "",
                "assets": []
              }
            ]
        """.trimIndent()

        val picked = com.example.openshelf.data.AppUpdateChecker.selectBestGitHubRelease(
            payload = releasesJson,
            installedVersionCode = 1,
            installedVersionName = "1.0",
            installedCertSha256 = "AA:BB",
        )!!
        assertEquals("1.0.14", picked.info.latestVersionName)
        assertEquals(14, picked.info.latestVersionCode)
        assertTrue(picked.info.isUpdateAvailable)
        assertTrue(picked.info.certMatches)
        assertTrue(picked.info.hasDirectApkAsset)
        assertEquals(28400000L, picked.info.apkSizeBytes)
        assertEquals("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", picked.info.apkSha256)
        assertTrue(picked.versionJsonUrl.endsWith("version.json"))

        val feedJson = """
            {
              "versionCode": 21,
              "versionName": "1.1.0",
              "apkDownloadUrl": "https://api.boooqd.com/app/latest.apk",
              "apkSha256": "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
              "apkSizeBytes": 30000000,
              "certSha256": "AA:BB"
            }
        """.trimIndent()
        val parsedFeed = com.example.openshelf.data.AppUpdateChecker.parseCustomFeedPayload(
            payload = feedJson,
            installedVersionCode = 14,
            installedVersionName = "1.0.14",
            installedCertSha256 = "AA:BB",
        )!!
        assertTrue(parsedFeed.isUpdateAvailable)
        assertTrue(parsedFeed.hasDirectApkAsset)
        assertEquals(21, parsedFeed.latestVersionCode)
    }

    @Test
    fun appUpdateChecker_resolvesRelativeAssetUrlsAndDirectApkDetection() {
        val feedWithRelativeUrl = """
            {
              "versionCode": 25,
              "versionName": "1.2.0",
              "apkDownloadUrl": "/app/latest.apk",
              "releasePageUrl": "/releases/v1.2.0"
            }
        """.trimIndent()
        val parsed = com.example.openshelf.data.AppUpdateChecker.parseCustomFeedPayload(
            payload = feedWithRelativeUrl,
            installedVersionCode = 20,
            installedVersionName = "1.1.0",
            installedCertSha256 = null,
            sourceUrl = "https://api.boooqd.com/app/latest",
        )!!
        assertEquals("https://api.boooqd.com/app/latest.apk", parsed.apkDownloadUrl)
        assertEquals("https://api.boooqd.com/releases/v1.2.0", parsed.releasePageUrl)
        assertTrue(com.example.openshelf.data.AppUpdateChecker.isLikelyDirectApkUrl("https://api.boooqd.com/app/latest.apk"))
        assertTrue(com.example.openshelf.data.AppUpdateChecker.isLikelyDirectApkUrl("https://github.com/AmbiguityLabs/Boooqd-app/releases/download/v1.2.0/app-release.apk"))
    }

    @Test
    fun openShelfConfig_matchesPdfGateV6Defaults() {
        assertEquals(250L * 1024L * 1024L, OpenShelfConfig.MAX_UPLOAD_PDF_BYTES)
        assertEquals(5L * 1024L * 1024L, OpenShelfConfig.MAX_COVER_BYTES)
        assertEquals(95L * 1024L * 1024L, OpenShelfConfig.DEFAULT_PROXY_MAX_BYTES)
        assertEquals(1L * 1024L * 1024L, OpenShelfConfig.DEFAULT_READ_CHUNK_BYTES)
        assertEquals(604_800L, OpenShelfConfig.DEFAULT_DEVICE_CACHE_SEC)
    }

    @Test
    fun bookFormatSupport_readFileTailBytesHandlesLargeAndSmallFiles() {
        val small = File.createTempFile("tail_small_", ".pdf").apply {
            writeBytes("%%EOF".toByteArray())
            deleteOnExit()
        }
        assertEquals("%%EOF", String(com.example.openshelf.core.BookFormatSupport.readFileTailBytes(small, 4096)))

        val large = File.createTempFile("tail_large_", ".pdf").apply {
            writeBytes(ByteArray(6000) { 'A'.code.toByte() } + "\n%%EOF\n".toByteArray())
            deleteOnExit()
        }
        val tail = com.example.openshelf.core.BookFormatSupport.readFileTailBytes(large, 4096)
        assertEquals(4096, tail.size)
        assertTrue(String(tail).endsWith("\n%%EOF\n"))
    }

    @Test
    fun feedPreferences_normalizedIncludesTopUsersDownloadsAndAppearanceThemes() {
        val prefs = com.example.openshelf.model.FeedPreferences()
        assertTrue(com.example.openshelf.model.ExploreFeedSectionId.TOP_USERS in prefs.visibleExploreSections)
        assertTrue(com.example.openshelf.model.LibraryFeedId.DOWNLOADS in prefs.visibleLibraryFeeds)
        assertTrue(com.example.openshelf.model.MenuShortcutId.APPEARANCE_THEMES in prefs.menuOrder)
        assertFalse(com.example.openshelf.model.MenuShortcutId.APPEARANCE_THEMES in prefs.visibleMenuShortcuts)

        val upgradedExplore = com.example.openshelf.model.FeedPreferences.normalizeOrder(
            listOf(com.example.openshelf.model.ExploreFeedSectionId.NEWLY_ADDED),
            com.example.openshelf.model.ExploreFeedSectionId.entries,
        )
        assertTrue(com.example.openshelf.model.ExploreFeedSectionId.TOP_USERS in upgradedExplore)
    }

    @Test
    fun bookDownloadRecord_progressFractionAndTopUserImpactScore() {
        val sampleBook = Book(id = "b1", title = "Sample", author = "Author", category = "Fiction", sizeBytes = 1000L)
        val partial = com.example.openshelf.model.BookDownloadRecord(
            book = sampleBook,
            status = com.example.openshelf.model.DownloadStatus.PAUSED,
            downloadedBytes = 250L,
            totalBytes = 1000L,
        )
        assertEquals(0.25f, partial.progressFraction, 0.001f)

        val done = partial.copy(status = com.example.openshelf.model.DownloadStatus.COMPLETED)
        assertEquals(1f, done.progressFraction, 0.001f)

        val user = com.example.openshelf.model.TopUserSummary(
            id = "u1",
            displayName = "Reader One",
            bookCount = 4,
            totalDownloads = 120,
            totalViews = 500,
            totalLikes = 40,
        )
        assertTrue(user.impactScore > 0L)
    }

    @Test
    fun apiClient_encodesPdfHeadHexToBase64ExpectedByPdfGateWorker() {
        val sampleHex = "255044462d312e370a" // "%PDF-1.7\n"
        val b64 = OpenShelfApiClient.hexToBase64(sampleHex)
        assertEquals("JVBERi0xLjcK", b64)
        val decoded = String(java.util.Base64.getDecoder().decode(b64), Charsets.US_ASCII)
        assertEquals("%PDF-1.7\n", decoded)

        assertNull(OpenShelfApiClient.hexToBase64(""))
        assertNull(OpenShelfApiClient.hexToBase64("255"))
        assertNull(OpenShelfApiClient.hexToBase64("ZZZZ"))
    }

    @Test
    fun apiClient_presignedPutMediaTypeIsNullUnlessSignedContentTypeHeaderExists() {
        val api = OpenShelfApiClient(cacheDir = null)
        assertNull(api.resolveTransferMediaType(emptyMap()))
        assertNull(api.resolveTransferMediaType(mapOf("x-amz-acl" to "private")))
        val pdfType = api.resolveTransferMediaType(mapOf("Content-Type" to "application/pdf"))
        assertEquals("application/pdf", pdfType?.toString())

        val tmp = File.createTempFile("presign_body_", ".pdf").apply {
            writeBytes("%PDF-1.7\n%%EOF\n".toByteArray())
            deleteOnExit()
        }
        val unsignedBody = OpenShelfApiClient.ProgressRequestBody(tmp, null) { _, _ -> }
        assertNull(unsignedBody.contentType())
        val signedBody = OpenShelfApiClient.ProgressRequestBody(tmp, pdfType) { _, _ -> }
        assertEquals("application/pdf", signedBody.contentType()?.toString())
    }

    @Test
    fun humanMessages_handlesNfdBengaliPdfMagicRejectionCleanly() {
        // Worker uses NFD decomposed 'য়' (\u09AF\u09BC)
        val nfdMessage = "এটি PDF ফাইল ন\u09AF\u09BC"
        val translated = com.example.openshelf.data.HumanMessages.fromApiStatus(422, nfdMessage, AppLang.EN)
        assertTrue("Expected English valid PDF hint, got: $translated", translated.contains("valid PDF", ignoreCase = true))
    }

    @Test
    fun openShelfConfig_matchesAdminEmailCaseInsensitively() {
        assertTrue(OpenShelfConfig.isAdminEmail("sb2127061@gmail.com"))
        assertTrue(OpenShelfConfig.isAdminEmail("  SB2127061@GMAIL.COM "))
        assertFalse(OpenShelfConfig.isAdminEmail("reader@boooqd.com"))
        assertFalse(OpenShelfConfig.isAdminEmail(null))
    }

    @Test
    fun uiState_authorDirectoryAndUserCreatedAuthorGroupsLoadPhotosAndBooks() {
        val session = com.example.openshelf.model.UserSession(
            accessToken = "tok",
            userId = "user_1",
            email = "user@boooqd.com",
            displayName = "Reader",
            refreshToken = "ref",
        )
        val book1 = Book(
            id = "b_1",
            title = "Quantum Notes",
            author = "Dr. Hasan",
            category = "Science",
            authorAvatarUrl = "https://cdn.example.com/hasan.jpg",
        )
        val created = listOf(
            com.example.openshelf.model.CreatedAuthorEntry(
                name = "Dr. Hasan",
                avatarUrl = "https://cdn.example.com/hasan.jpg",
                bookCount = 1,
            ),
            com.example.openshelf.model.CreatedAuthorEntry(
                name = "New Poet",
                avatarUrl = "https://cdn.example.com/poet.jpg",
                bookCount = 0,
            ),
        )
        val signedInState = com.example.openshelf.ui.viewmodel.OpenShelfUiState(
            prefs = com.example.openshelf.data.ShelfPrefs(session = session),
            myUploads = listOf(book1),
            createdAuthors = created,
        )
        assertTrue(signedInState.authorDirectory.any { it.name == "Dr. Hasan" && it.avatarUrl == "https://cdn.example.com/hasan.jpg" })
        assertTrue(signedInState.authorDirectory.any { it.name == "New Poet" && it.avatarUrl == "https://cdn.example.com/poet.jpg" })

        val groups = signedInState.userCreatedAuthorGroups
        assertEquals(2, groups.size)
        assertEquals("Dr. Hasan", groups[0].name)
        assertEquals(listOf("b_1"), groups[0].books.map { it.id })
        assertEquals("New Poet", groups[1].name)
        assertTrue(groups[1].books.isEmpty())

        val signedOutState = signedInState.copy(prefs = com.example.openshelf.data.ShelfPrefs(session = null))
        assertTrue(signedOutState.userCreatedAuthorGroups.isEmpty())
    }

    @Test
    fun uiState_offlineReadyCount_mergesCachedPdfIdsAndCompletedDownloadsOnly() {
        val completedBook = Book(id = "b_done", title = "Done", author = "A", category = "C")
        val pausedBook = Book(id = "b_pause", title = "Paused", author = "B", category = "C")
        val state = com.example.openshelf.ui.viewmodel.OpenShelfUiState(
            isOffline = true,
            cachedPdfIds = setOf("b_done", "b_legacy_cached"),
            downloadRecords = mapOf(
                "b_done" to com.example.openshelf.model.BookDownloadRecord(
                    book = completedBook,
                    status = com.example.openshelf.model.DownloadStatus.COMPLETED,
                ),
                "b_pause" to com.example.openshelf.model.BookDownloadRecord(
                    book = pausedBook,
                    status = com.example.openshelf.model.DownloadStatus.PAUSED,
                ),
            ),
        )
        assertTrue(state.isOffline)
        assertEquals(2, state.offlineReadyCount)
    }

    @Test
    fun apiClient_usesMinimalColumnProjectionsWithoutWildcards() {
        assertEquals("id,cover_url", OpenShelfApiClient.BOOK_COVER_SELECT_COLUMNS)
        assertEquals(8, OpenShelfApiClient.COLLECTION_PREVIEW_COVER_LIMIT)

        val listCols = OpenShelfApiClient.BOOK_LIST_SELECT_COLUMNS.split(",").toSet()
        assertFalse(listCols.contains("*"))
        assertTrue(listCols.contains("description"))
        assertFalse(listCols.contains("file_url"))
        assertFalse(listCols.contains("rejection_reason"))
        assertFalse(listCols.contains("bookmark_count"))
        assertTrue(listCols.contains("id"))
        assertTrue(listCols.contains("cover_url"))

        val detailCols = OpenShelfApiClient.BOOK_DETAIL_SELECT_COLUMNS.split(",").toSet()
        assertTrue(detailCols.contains("description"))
        assertTrue(detailCols.contains("file_url"))
        assertTrue(detailCols.contains("status"))

        val allQueries = listOf(
            OpenShelfApiClient.BOOK_COVER_SELECT_COLUMNS,
            OpenShelfApiClient.BOOK_LIST_SELECT_COLUMNS,
            OpenShelfApiClient.BOOK_UPLOADER_SELECT_COLUMNS,
            OpenShelfApiClient.BOOK_DETAIL_SELECT_COLUMNS,
            OpenShelfApiClient.PROFILE_SELECT_COLUMNS,
            OpenShelfApiClient.CATEGORY_SELECT_COLUMNS,
            OpenShelfApiClient.NOTIFICATION_SELECT_COLUMNS,
            OpenShelfApiClient.REPORT_SELECT_COLUMNS,
            OpenShelfApiClient.COLLECTION_SELECT_COLUMNS,
            OpenShelfApiClient.COLLECTION_BOOK_SELECT_COLUMNS,
        )
        allQueries.forEach { q ->
            assertFalse("Query must not use wildcard *: $q", q.contains("*"))
        }
    }

    @Test
    fun booklistAssignmentLogic_handlesNewBooksMultiSelectMultiListAndEightCovers() {
        val books = (1..10).map { i ->
            Book(
                id = "b$i",
                title = "Book $i",
                author = "Author $i",
                category = "Fiction",
                coverUrl = "https://api.boooqd.com/cover/b$i",
            )
        }
        val listA = com.example.openshelf.model.BookCollection(
            id = "col_a",
            name = "Favorites",
            isLocal = true,
            bookIds = listOf("b1"),
            previewCovers = listOf("https://api.boooqd.com/cover/b1"),
            bookCount = 1,
        )
        val listB = com.example.openshelf.model.BookCollection(
            id = "col_b",
            name = "Weekend",
            isLocal = true,
        )

        // New book check
        assertFalse(com.example.openshelf.model.BooklistAssignmentLogic.isBookNewToLists("b1", listOf(listA, listB)))
        assertTrue(com.example.openshelf.model.BooklistAssignmentLogic.isBookNewToLists("b2", listOf(listA, listB)))

        // Place one book on multiple lists cleanly
        val assignedSingleToBoth = com.example.openshelf.model.BooklistAssignmentLogic.assignBooksToMultipleCollections(
            collections = listOf(listA, listB),
            books = listOf(books[1]),
            selectedCollectionIds = setOf("col_a", "col_b"),
        )
        assertEquals(listOf("b1", "b2"), assignedSingleToBoth[0].bookIds)
        assertEquals(listOf("b2"), assignedSingleToBoth[1].bookIds)

        // Select 10 books at once -> preserves up to 8 preview covers (not capped at 3 or 4)
        val (toggledBatch, added) = com.example.openshelf.model.BooklistAssignmentLogic.toggleBooksInCollection(
            collection = listB,
            books = books,
        )
        assertTrue(added)
        assertEquals(10, toggledBatch.bookCount)
        assertEquals(8, toggledBatch.previewCovers.size)
        assertEquals("https://api.boooqd.com/cover/b8", toggledBatch.previewCovers.last())

        // Toggling the same batch when all 10 are already present removes them cleanly
        val (afterRemove, removedAdded) = com.example.openshelf.model.BooklistAssignmentLogic.toggleBooksInCollection(
            collection = toggledBatch,
            books = books,
        )
        assertFalse(removedAdded)
        assertEquals(0, afterRemove.bookCount)
        assertTrue(afterRemove.bookIds.isEmpty())
    }

    @Test
    fun booklistAssignmentLogic_resolvesTopThreeBookPreviewsAndPaginates() {
        val books = (1..7).map { i ->
            Book(
                id = "b$i",
                title = "Title $i",
                author = "Author $i",
                category = "Science",
                coverUrl = "https://api.boooqd.com/cover/b$i",
            )
        }
        val booksById = books.associateBy { it.id }

        // Top 3 from explicit bookIds + metadata resolution
        val collection = com.example.openshelf.model.BookCollection(
            id = "col_top3",
            name = "Science Picks",
            isLocal = true,
            bookIds = listOf("b1", "b2", "b1", "b3", "b4", "b5"),
            previewCovers = listOf(
                "https://api.boooqd.com/cover/b1",
                "https://api.boooqd.com/cover/b2",
                "https://api.boooqd.com/cover/b3",
            ),
            bookCount = 5,
        )
        val topThree = com.example.openshelf.model.BooklistAssignmentLogic.resolveTopBookPreviews(
            collection = collection,
            booksById = booksById,
            limit = 3,
        )
        assertEquals(listOf("b1", "b2", "b3"), topThree.map { it.id })
        assertEquals(listOf("Title 1", "Title 2", "Title 3"), topThree.map { it.title })

        // Fallback to previewCovers when bookIds is empty (e.g., public/cached collection)
        val fallbackCollection = com.example.openshelf.model.BookCollection(
            id = "col_fallback",
            name = "Public Picks",
            isLocal = false,
            bookIds = emptyList(),
            previewCovers = listOf(
                " https://api.boooqd.com/cover/p1 ",
                "https://api.boooqd.com/cover/p1",
                "https://api.boooqd.com/cover/p2",
                "https://api.boooqd.com/cover/p3",
                "https://api.boooqd.com/cover/p4",
            ),
        )
        val fallbackTopThree = com.example.openshelf.model.BooklistAssignmentLogic.resolveTopBookPreviews(
            collection = fallbackCollection,
            booksById = emptyMap(),
            limit = 3,
        )
        assertEquals(3, fallbackTopThree.size)
        assertEquals(
            listOf(
                "https://api.boooqd.com/cover/p1",
                "https://api.boooqd.com/cover/p2",
                "https://api.boooqd.com/cover/p3",
            ),
            fallbackTopThree.map { it.coverUrl },
        )

        // Empty list returns empty previews
        val emptyPreviews = com.example.openshelf.model.BooklistAssignmentLogic.resolveTopBookPreviews(
            collection = com.example.openshelf.model.BookCollection(id = "empty", name = "Empty"),
            booksById = booksById,
            limit = 3,
        )
        assertTrue(emptyPreviews.isEmpty())

        // Pagination: normal pages, last partial page, out-of-range clamping, empty list
        val page0 = com.example.openshelf.model.BooklistAssignmentLogic.paginate(books, page = 0, pageSize = 3)
        assertEquals(0, page0.page)
        assertEquals(3, page0.totalPages)
        assertEquals(7, page0.totalCount)
        assertEquals(listOf("b1", "b2", "b3"), page0.items.map { it.id })

        val pageLast = com.example.openshelf.model.BooklistAssignmentLogic.paginate(books, page = 99, pageSize = 3)
        assertEquals(2, pageLast.page)
        assertEquals(listOf("b7"), pageLast.items.map { it.id })

        val pageNegative = com.example.openshelf.model.BooklistAssignmentLogic.paginate(books, page = -4, pageSize = 3)
        assertEquals(0, pageNegative.page)
        assertEquals(listOf("b1", "b2", "b3"), pageNegative.items.map { it.id })

        val emptyPage = com.example.openshelf.model.BooklistAssignmentLogic.paginate(emptyList<Book>(), page = 0, pageSize = 3)
        assertEquals(0, emptyPage.page)
        assertEquals(1, emptyPage.totalPages)
        assertEquals(0, emptyPage.totalCount)
        assertTrue(emptyPage.items.isEmpty())

        // Drag-and-drop booklist reordering
        val initialIds = listOf("b1", "b2", "b3", "b4")
        val movedForward = com.example.openshelf.model.BooklistAssignmentLogic.reorderBookIds(initialIds, fromIndex = 3, toIndex = 0)
        assertEquals(listOf("b4", "b1", "b2", "b3"), movedForward)

        val movedBackward = com.example.openshelf.model.BooklistAssignmentLogic.reorderBookIds(movedForward, fromIndex = 0, toIndex = 2)
        assertEquals(listOf("b1", "b2", "b4", "b3"), movedBackward)

        // Out-of-bounds or no-op swaps preserve list unchanged
        assertEquals(initialIds, com.example.openshelf.model.BooklistAssignmentLogic.reorderBookIds(initialIds, fromIndex = -1, toIndex = 2))
        assertEquals(initialIds, com.example.openshelf.model.BooklistAssignmentLogic.reorderBookIds(initialIds, fromIndex = 1, toIndex = 1))
    }

    @Test
    fun apiClient_warmAndInvalidateBookCachesRespectTtlWithoutNetwork() {
        var nowMs = 1_000_000L
        val api = OpenShelfApiClient().apply {
            cacheClockMs = { nowMs }
        }
        val publicBook = Book(
            id = "book_pub",
            title = "Public Book",
            author = "Author A",
            category = "History",
            coverUrl = "https://api.boooqd.com/cover/book_pub.webp",
            description = "Full details cached",
            fileUrl = "https://api.boooqd.com/file/book_pub.pdf",
            status = "approved",
            isPrivate = false,
        )
        val privateBook = Book(
            id = "book_priv",
            title = "Private Book",
            author = "Author B",
            category = "Notes",
            coverUrl = "https://api.boooqd.com/cover/book_priv.webp",
            description = "Secret",
            fileUrl = "https://api.boooqd.com/file/book_priv.pdf",
            status = "approved",
            isPrivate = true,
        )

        api.warmBookCaches(listOf(publicBook, privateBook))

        // Public approved book is cached in summary, cover, and anon/authed detail; private book is not leaked
        assertEquals("Public Book", api.getCachedBookSummary("book_pub")?.title)
        assertEquals("Public Book", api.getCachedBookDetail("book_pub", authed = false)?.title)
        assertEquals("Public Book", api.getCachedBookDetail("book_pub", authed = true)?.title)
        assertTrue(api.getCachedBookCover("book_pub")?.contains("book_pub.webp") == true)
        assertNull(api.getCachedBookSummary("book_priv"))
        assertNull(api.getCachedBookCover("book_priv"))

        // Advance clock 6 minutes -> book summary/detail (5m TTL) expire, while cover (10m TTL) stays warm
        nowMs += 6 * 60 * 1000L
        assertNull(api.getCachedBookSummary("book_pub"))
        assertNull(api.getCachedBookDetail("book_pub"))
        assertTrue(api.getCachedBookCover("book_pub")?.contains("book_pub.webp") == true)

        // Advance past 10m cover TTL -> cover expires too
        nowMs += 5 * 60 * 1000L
        assertNull(api.getCachedBookCover("book_pub"))

        // Re-warm and verify targeted invalidation + session clear
        api.warmBookCaches(listOf(publicBook))
        assertTrue(api.getCachedBookSummary("book_pub") != null)
        api.invalidateBookCaches("book_pub")
        assertNull(api.getCachedBookSummary("book_pub"))
        assertNull(api.getCachedBookDetail("book_pub"))
        assertNull(api.getCachedBookCover("book_pub"))

        api.warmBookCaches(listOf(publicBook))
        api.clearSessionCaches()
        // Public anon summary remains warm across session clear
        assertTrue(api.getCachedBookSummary("book_pub") != null)
    }

    @Test
    fun bookArchiveMetaCodec_roundTripClampingAndKeyNormalization() {
        val meta = com.example.openshelf.model.BookArchiveEmbeddedMeta(
            slug = "himu-edition-2",
            publishedYear = 2024,
            publishedDate = "2024-02-14",
            editionNumber = 2,
            editionLabel = "Revised 2nd Edition",
            parentBookId = "book_parent_1",
            workGroupId = "wg_himu",
            authorAvatarUrl = "https://api.boooqd.com/avatar/humayun.webp",
            tags = listOf("#fiction", "classic", "fiction"),
        )
        val encoded = com.example.openshelf.model.BookArchiveMetaCodec.encodeBookArchiveDescription(
            baseDescription = "A beloved Bengali novel.",
            meta = meta,
        )!!
        assertTrue(encoded.startsWith("A beloved Bengali novel."))
        assertTrue(encoded.contains("<!--ebookbd-meta:"))

        val stripped = com.example.openshelf.model.BookArchiveMetaCodec.stripBookArchiveMetaTag(encoded)
        assertEquals("A beloved Bengali novel.", stripped.cleanDescription)
        assertEquals("himu-edition-2", stripped.embeddedMeta?.slug)
        assertEquals(2024, stripped.embeddedMeta?.publishedYear)
        assertEquals("2024-02-14", stripped.embeddedMeta?.publishedDate)
        assertEquals(2, stripped.embeddedMeta?.editionNumber)
        assertEquals("Revised 2nd Edition", stripped.embeddedMeta?.editionLabel)
        assertEquals("book_parent_1", stripped.embeddedMeta?.parentBookId)
        assertEquals("wg_himu", stripped.embeddedMeta?.workGroupId)
        assertEquals("https://api.boooqd.com/avatar/humayun.webp", stripped.embeddedMeta?.authorAvatarUrl)
        assertEquals(listOf("fiction", "classic"), stripped.embeddedMeta?.tags)

        // Long base description gets clamped so total payload stays <= 995 characters
        val longBody = "ক".repeat(1200)
        val clamped = com.example.openshelf.model.BookArchiveMetaCodec.encodeBookArchiveDescription(
            baseDescription = longBody,
            meta = com.example.openshelf.model.BookArchiveEmbeddedMeta(publishedYear = 2025, editionNumber = 3),
        )!!
        assertTrue("Expected encoded payload <= 995 chars, got ${clamped.length}", clamped.length <= 995)
        val clampedStripped = com.example.openshelf.model.BookArchiveMetaCodec.stripBookArchiveMetaTag(clamped)
        assertEquals(2025, clampedStripped.embeddedMeta?.publishedYear)
        assertEquals(3, clampedStripped.embeddedMeta?.editionNumber)

        // Request cover tag stripping
        val reqNote = com.example.openshelf.model.BookArchiveMetaCodec.stripRequestCoverTag(
            "Please upload the hardcover scan\n<!--req-cover:https://example.org/cover.jpg-->",
        )
        assertEquals("Please upload the hardcover scan", reqNote.cleanNote)
        assertEquals("https://example.org/cover.jpg", reqNote.coverUrl)

        val plainNote = com.example.openshelf.model.BookArchiveMetaCodec.stripRequestCoverTag("  Simple note  ")
        assertEquals("Simple note", plainNote.cleanNote)
        assertNull(plainNote.coverUrl)

        // Normalization helpers
        assertEquals(
            "humayun ahmed",
            com.example.openshelf.model.BookArchiveMetaCodec.normalizeAuthorKey("  Humayun   Ahmed "),
        )
        assertEquals(
            "pather panchali",
            com.example.openshelf.model.BookArchiveMetaCodec.normalizeWorkTitleKey("Pather   Panchali (2nd Edition)"),
        )
        assertEquals(
            "পথের পাঁচালী",
            com.example.openshelf.model.BookArchiveMetaCodec.normalizeWorkTitleKey("পথের পাঁচালী (২য় সংস্করণ)"),
        )
    }

    @Test
    fun crashLogCodec_sanitizesTokensAndFormatsShareableReport() {
        val rawMsg = "Failed with Bearer secret_token_123 and apikey=supersecret&foo=bar"
        val rawTrace = "Authorization: eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1MSJ9.sig123\n\tat com.example.Test.run(Test.kt:12)"

        val cleanMsg = com.example.openshelf.data.CrashLogCodec.sanitize(rawMsg)
        val cleanTrace = com.example.openshelf.data.CrashLogCodec.sanitize(rawTrace)

        assertFalse(cleanMsg.contains("secret_token_123"))
        assertFalse(cleanMsg.contains("supersecret"))
        assertTrue(cleanMsg.contains("Bearer [REDACTED]"))
        assertTrue(cleanMsg.contains("apikey=[REDACTED]"))

        assertFalse(cleanTrace.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(cleanTrace.contains("Authorization: [REDACTED]"))

        val entry = com.example.openshelf.data.CrashLogEntry(
            id = "crash_1",
            timestampMs = 1_750_000_000_000L,
            formattedTime = "2026-12-16 21:00:00",
            threadName = "main",
            exceptionName = "IllegalStateException",
            message = cleanMsg,
            appVersion = "v1.0 (1)",
            deviceInfo = "Pixel · Android 15",
            lastScreen = "Tab: LIBRARY",
            stackTrace = cleanTrace,
            isUnread = true,
        )

        val formatted = com.example.openshelf.data.CrashLogCodec.formatForShare(entry)
        assertTrue(formatted.contains("boooqd Crash Report"))
        assertTrue(formatted.contains("IllegalStateException"))
        assertTrue(formatted.contains("Tab: LIBRARY"))
    }

    @Test
    fun filterAuthorCollections_deduplicatesOverlappingPublicAndLocalCollections() {
        val sharedColId = "06a78877-06e5-4206-97ef-140e8ed99e2e"
        val bookId = "book_biggan_1"
        val publicVersion = com.example.openshelf.model.BookCollection(
            id = sharedColId,
            name = "Bigganchinta Series",
            authorFocus = "Bigganchinta",
            isPublic = true,
            isLocal = false,
            bookIds = listOf(bookId),
            bookCount = 1,
        )
        val cloudOwnedLocalCopy = publicVersion.copy(ownerId = "user_1")
        val otherAuthorCol = com.example.openshelf.model.BookCollection(
            id = "col_other",
            name = "Other Author",
            authorFocus = "Someone Else",
            isPublic = true,
            bookIds = listOf("other_book"),
            bookCount = 1,
        )
        val bookMatchedCol = com.example.openshelf.model.BookCollection(
            id = "col_book_match",
            name = "Science Picks",
            authorFocus = null,
            isPublic = false,
            isLocal = true,
            bookIds = listOf(bookId),
            bookCount = 1,
        )

        val result = com.example.openshelf.model.BooklistAssignmentLogic.filterAuthorCollections(
            publicCollections = listOf(publicVersion, otherAuthorCol),
            localCollections = listOf(cloudOwnedLocalCopy, bookMatchedCol),
            authorName = "Bigganchinta",
            authorBookIds = setOf(bookId),
        )

        assertEquals(listOf(sharedColId, "col_book_match"), result.map { it.id })
        assertEquals(result.size, result.distinctBy { it.id }.size)
    }

    @Test
    fun formatters_handlesZeroNegativeLargeAndBoundaryValuesWithoutPrecisionLoss() {
        assertEquals("0", Formatters.number(0, useBengali = false))
        assertEquals("০", Formatters.number(0, useBengali = true))
        assertEquals("-42", Formatters.number(-42, useBengali = false))
        assertEquals("-৪২", Formatters.number(-42, useBengali = true))
        assertEquals("999", Formatters.number(999, useBengali = false))
        assertEquals("1.0K", Formatters.number(1000, useBengali = false))
        assertEquals("1.2K", Formatters.number(1240, useBengali = false))
        assertEquals("10.0K", Formatters.number(10_000, useBengali = false))
        assertEquals("1.0M", Formatters.number(1_000_000, useBengali = false))
        assertEquals("1.0M", Formatters.number(1_040_000, useBengali = false))
        assertEquals("", Formatters.fileSize(0L, useBengali = false))
        assertEquals("", Formatters.fileSize(-5L, useBengali = true))
        assertEquals("512 B", Formatters.fileSize(512L, useBengali = false))
        assertEquals("1 KB", Formatters.fileSize(1024L, useBengali = false))
        assertEquals("1.5 GB", Formatters.fileSize((1.5 * 1024 * 1024 * 1024).toLong(), useBengali = false))
        assertEquals("১.৫ GB", Formatters.fileSize((1.5 * 1024 * 1024 * 1024).toLong(), useBengali = true))
    }

    @Test
    fun booklistAssignment_buildsDeduplicatedPreviewCoversWithIndexedPool() {
        val books = listOf(
            Book(
                id = "b1",
                title = "One",
                author = "A",
                category = "C",
                coverUrl = " https://api.boooqd.com/cover/11111111-1111-1111-1111-111111111111 ",
            ),
            Book(
                id = "b2",
                title = "Two",
                author = "A",
                category = "C",
                coverUrl = "https://api.boooqd.com/cover/11111111-1111-1111-1111-111111111111",
            ),
            Book(
                id = "b3",
                title = "Three",
                author = "A",
                category = "C",
                coverUrl = "   ",
            ),
            Book(
                id = "b4",
                title = "Four",
                author = "A",
                category = "C",
                coverUrl = "https://cdn.example.com/c4.jpg",
            ),
            Book(
                id = "b5",
                title = "Five",
                author = "A",
                category = "C",
                coverUrl = "https://cdn.example.com/removed.jpg",
            ),
        )
        val previews = com.example.openshelf.model.BooklistAssignmentLogic.buildPreviewCoversFromBooks(
            bookIds = listOf("missing", "b1", "b2", "b3", "b4", "b5"),
            booksById = books.associateBy { it.id },
            fallbackExistingCovers = listOf(
                "https://cdn.example.com/c4.jpg",
                "https://cdn.example.com/fallback.jpg",
            ),
            removedUrls = setOf("https://cdn.example.com/removed.jpg"),
        )
        assertEquals(
            listOf(
                "https://api.boooqd.com/cover/11111111-1111-1111-1111-111111111111",
                "https://cdn.example.com/c4.jpg",
                "https://cdn.example.com/fallback.jpg",
            ),
            previews,
        )
    }

    @Test
    fun uiState_memoizesDerivedCollectionsAndDirectoriesPerStateInstance() {
        val bookA = Book(id = "a", title = "Book A", author = "হুমায়ূন আহমেদ", category = "Fiction", downloadCount = 120)
        val bookB = Book(
            id = "b",
            title = "Book B",
            author = "Robert Martin",
            category = "CS",
            localFilePath = "/tmp/does_not_exist_book_b.pdf",
        )
        val uiState = com.example.openshelf.ui.viewmodel.OpenShelfUiState(
            prefs = com.example.openshelf.data.ShelfPrefs(
                session = com.example.openshelf.model.UserSession(
                    accessToken = "tok",
                    userId = "u1",
                    email = "reader@boooqd.com",
                    displayName = "Reader",
                ),
            ),
            allCachedBooks = listOf(bookA, bookB),
            bookmarks = listOf(bookA),
            cachedPdfIds = setOf("a"),
            downloadRecords = mapOf(
                "b" to com.example.openshelf.model.BookDownloadRecord(
                    book = bookB,
                    status = com.example.openshelf.model.DownloadStatus.COMPLETED,
                ),
            ),
            authors = listOf(
                com.example.openshelf.model.AuthorSummary(
                    name = "Robert Martin",
                    avatarUrl = null,
                    bookCount = 1,
                    totalDownloads = 10,
                    totalViews = 20,
                    avgRating = 4.5,
                    categories = listOf("CS"),
                    previewCovers = emptyList(),
                ),
            ),
            createdAuthors = listOf(
                com.example.openshelf.model.CreatedAuthorEntry(
                    name = "হুমায়ূন আহমেদ",
                    bookCount = 1,
                ),
            ),
        )

        assertTrue(uiState.bookmarkedIds === uiState.bookmarkedIds)
        assertEquals(setOf("a"), uiState.bookmarkedIds)
        assertEquals(2, uiState.offlineReadyCount)
        assertTrue(uiState.authorDirectory === uiState.authorDirectory)
        assertEquals(2, uiState.authorDirectory.size)
        assertTrue(uiState.userCreatedAuthorGroups === uiState.userCreatedAuthorGroups)
        assertEquals(1, uiState.userCreatedAuthorGroups.size)
    }

    @Test
    fun pdfRangeStream_classifiesTransientErrorsAndParsesContentRangeTotal() {
        assertTrue(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(500))
        assertTrue(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(502))
        assertTrue(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(503))
        assertTrue(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(429))
        assertTrue(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(408))
        assertFalse(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(404))
        assertFalse(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(401))
        assertFalse(com.example.openshelf.core.PdfGateRangeStreamSource.isTransientRetryStatus(206))

        assertEquals(
            73_400_320L,
            com.example.openshelf.core.PdfGateRangeStreamSource.parseUnsatisfiableTotal("bytes */73400320"),
        )
        assertEquals(
            1024L,
            com.example.openshelf.core.PdfGateRangeStreamSource.parseUnsatisfiableTotal("bytes 0-511/1024"),
        )
        assertNull(com.example.openshelf.core.PdfGateRangeStreamSource.parseUnsatisfiableTotal("bytes */*"))
        assertNull(com.example.openshelf.core.PdfGateRangeStreamSource.parseUnsatisfiableTotal(null))
    }

    @Test
    fun booklistAssignment_togglesAndAssignsBooksWithoutDuplication() {
        val b1 = Book(id = "bk_1", title = "One", author = "A", category = "C", coverUrl = "https://cdn.example.com/1.jpg")
        val b2 = Book(id = "bk_2", title = "Two", author = "A", category = "C", coverUrl = "https://cdn.example.com/2.jpg")
        val b3 = Book(id = "bk_3", title = "Three", author = "A", category = "C", coverUrl = "https://cdn.example.com/3.jpg")
        val initial = com.example.openshelf.model.BookCollection(
            id = "col_1",
            name = "Science List",
            isLocal = true,
            bookIds = listOf("bk_1"),
            bookCount = 1,
            previewCovers = listOf("https://cdn.example.com/1.jpg"),
        )

        val (addedCol, addedFlag) = com.example.openshelf.model.BooklistAssignmentLogic.toggleBooksInCollection(
            collection = initial,
            books = listOf(b2, b3),
        )
        assertTrue(addedFlag)
        assertEquals(listOf("bk_1", "bk_2", "bk_3"), addedCol.bookIds)
        assertEquals(3, addedCol.bookCount)

        val (removedCol, removedFlag) = com.example.openshelf.model.BooklistAssignmentLogic.toggleBooksInCollection(
            collection = addedCol,
            books = listOf(b1, b2),
        )
        assertFalse(removedFlag)
        assertEquals(listOf("bk_3"), removedCol.bookIds)
        assertEquals(1, removedCol.bookCount)

        val assigned = com.example.openshelf.model.BooklistAssignmentLogic.assignBooksToMultipleCollections(
            collections = listOf(removedCol),
            books = listOf(b3, b1),
            selectedCollectionIds = setOf("col_1"),
        )
        assertEquals(listOf("bk_3", "bk_1"), assigned.first().bookIds)
    }

    @Test
    fun booklistAssignment_batchAddAndBatchRemovePreserveRemainingCovers() {
        val b1 = Book(id = "bk_1", title = "One", author = "A", category = "C", coverUrl = "https://cdn.example.com/1.jpg")
        val b2 = Book(id = "bk_2", title = "Two", author = "A", category = "C", coverUrl = "https://cdn.example.com/2.jpg")
        val b3 = Book(id = "bk_3", title = "Three", author = "A", category = "C", coverUrl = "https://cdn.example.com/3.jpg")
        val covers = mapOf(
            b1.id to b1.coverUrl,
            b2.id to b2.coverUrl,
            b3.id to b3.coverUrl,
        )
        val initial = com.example.openshelf.model.BookCollection(
            id = "col_batch",
            name = "Reading Queue",
            isLocal = true,
            bookIds = listOf("bk_1"),
            bookCount = 1,
            previewCovers = listOf("https://cdn.example.com/1.jpg"),
        )

        val afterBatchAdd = com.example.openshelf.model.BooklistAssignmentLogic.addBooksToCollection(
            collection = initial,
            books = listOf(b1, b2, b3),
            coverLookup = covers,
        )
        assertEquals(listOf("bk_1", "bk_2", "bk_3"), afterBatchAdd.bookIds)
        assertEquals(3, afterBatchAdd.bookCount)
        assertEquals(listOf("https://cdn.example.com/1.jpg", "https://cdn.example.com/2.jpg", "https://cdn.example.com/3.jpg"), afterBatchAdd.previewCovers)

        val afterBatchRemove = com.example.openshelf.model.BooklistAssignmentLogic.removeBooksFromCollection(
            collection = afterBatchAdd,
            bookIdsToRemove = setOf("bk_1", "bk_3"),
            coverLookup = covers,
        )
        assertEquals(listOf("bk_2"), afterBatchRemove.bookIds)
        assertEquals(1, afterBatchRemove.bookCount)
        assertEquals(listOf("https://cdn.example.com/2.jpg"), afterBatchRemove.previewCovers)

        val unchanged = com.example.openshelf.model.BooklistAssignmentLogic.removeBooksFromCollection(
            collection = afterBatchRemove,
            bookIdsToRemove = emptySet(),
            coverLookup = covers,
        )
        assertEquals(afterBatchRemove, unchanged)
    }

    @Test
    fun workerV530_supports2MbChunksScopeConcurrencyAnd5MbUiProgressThreshold() {
        val twoMb = 2L * 1024L * 1024L
        assertEquals(twoMb, com.example.openshelf.data.OpenShelfApiClient.clampWorkerChunkBytes(twoMb))
        assertEquals(twoMb, com.example.openshelf.data.OpenShelfApiClient.clampWorkerChunkBytes(4L * 1024L * 1024L))
        assertEquals(64L * 1024L, com.example.openshelf.data.OpenShelfApiClient.clampWorkerChunkBytes(8L * 1024L))
        assertEquals(2 * 1024 * 1024, com.example.openshelf.core.PdfGateRangeStreamSource.MAX_BLOCK_SIZE)

        // FAIR_DL_CONCURRENCY = 2 for download scope, 3 for read scope (FAIR_READ_CONCURRENCY = 4)
        assertEquals(2, com.example.openshelf.data.OpenShelfApiClient.concurrentWindowForScope("download"))
        assertEquals(3, com.example.openshelf.data.OpenShelfApiClient.concurrentWindowForScope("read"))

        // UI updates only after 5 MB+ downloaded (or when reaching completion)
        val total = 20L * 1024L * 1024L
        val fiveMb = 5L * 1024L * 1024L
        assertFalse(
            com.example.openshelf.ui.viewmodel.OpenShelfViewModel.shouldEmitDownloadUiProgress(
                downloadedBytes = 1024L * 1024L,
                lastUpdatedBytes = 0L,
                totalBytes = total,
            ),
        )
        assertFalse(
            com.example.openshelf.ui.viewmodel.OpenShelfViewModel.shouldEmitDownloadUiProgress(
                downloadedBytes = fiveMb - 1L,
                lastUpdatedBytes = 0L,
                totalBytes = total,
            ),
        )
        assertTrue(
            com.example.openshelf.ui.viewmodel.OpenShelfViewModel.shouldEmitDownloadUiProgress(
                downloadedBytes = fiveMb,
                lastUpdatedBytes = 0L,
                totalBytes = total,
            ),
        )
        assertTrue(
            com.example.openshelf.ui.viewmodel.OpenShelfViewModel.shouldEmitDownloadUiProgress(
                downloadedBytes = 3L * 1024L * 1024L,
                lastUpdatedBytes = 0L,
                totalBytes = 3L * 1024L * 1024L,
            ),
        )
    }

    @Test
    fun coreEngine_handlesLarge1000BookCatalogAndEdgeQueriesSafely() {
        val books = (1..1000).map { idx ->
            Book(
                id = "large_$idx",
                title = when {
                    idx == 777 -> "অদ্ভুত জ্যোতির্বিজ্ঞান"
                    idx % 2 == 0 -> "Algorithms Volume $idx"
                    else -> "গল্প সংকলন $idx"
                },
                author = if (idx % 5 == 0) "হুমায়ূন আহমেদ" else "Author ${idx % 40}",
                category = if (idx % 3 == 0) "Science" else "Fiction",
                downloadCount = idx * 3,
                viewCount = idx * 7,
                ratingAvg = if (idx % 10 == 0) 0.0 else 4.2,
            )
        }
        val indexed = BoooqdNativeCore.rebuildSearchIndex(books)
        assertEquals(1000, indexed)
        val map = books.associateBy { it.id }

        assertTrue(BoooqdNativeCore.instantSearch("", map, limit = 20).isEmpty())
        assertTrue(BoooqdNativeCore.instantSearch("   ", map, limit = 20).isEmpty())
        assertEquals(listOf("large_777"), BoooqdNativeCore.instantSearch("জ্যোতির্বিজ্ঞান", map, limit = 5).map { it.id })
        assertEquals(15, BoooqdNativeCore.instantSearch("Algorithms", map, limit = 15).size)

        val authors = BoooqdNativeCore.aggregateAuthors(books)
        assertEquals("হুমায়ূন আহমেদ", authors.first().name)
        assertEquals(200, authors.first().bookCount)

        val ranked = BoooqdNativeCore.rankTrending(books)
        assertEquals(1000, ranked.size)
    }

    @Test
    fun bottomNavPrefs_defaultsToSolid2dWithSelectiveLiquidLens() {
        val defaults = com.example.openshelf.model.BottomNavPrefs()
        assertEquals("solid_2d_lens", defaults.activePresetId)
        assertEquals(1.0f, defaults.barBgOpacity, 0.001f)
        assertEquals(0.0f, defaults.barBlurStrength, 0.001f)
        assertTrue(defaults.barBorderWidthDp >= 1.0f)
        assertTrue(defaults.deblurInsideLens)
        assertFalse(defaults.indicatorAlwaysVisible)

        val clamped = defaults.copy(barBgOpacity = 1.5f).clamped()
        assertEquals(1.0f, clamped.barBgOpacity, 0.001f)

        val firstPreset = com.example.openshelf.model.BOOOQD_NAV_PRESETS.first()
        assertEquals("solid_2d_lens", firstPreset.id)
        assertEquals(1.0f, firstPreset.prefs.barBgOpacity, 0.001f)
    }

    @Test
    fun documentScanner_quadOrderingConvexityAndOutputSizing() {
        val scrambled = com.example.openshelf.core.ScanQuad(
            topLeft = com.example.openshelf.core.ScanPoint(0.85f, 0.90f),
            topRight = com.example.openshelf.core.ScanPoint(0.15f, 0.88f),
            bottomRight = com.example.openshelf.core.ScanPoint(0.12f, 0.14f),
            bottomLeft = com.example.openshelf.core.ScanPoint(0.88f, 0.12f),
        )
        val ordered = scrambled.ordered()
        assertTrue(ordered.topLeft.x < 0.2f && ordered.topLeft.y < 0.2f)
        assertTrue(ordered.topRight.x > 0.8f && ordered.topRight.y < 0.2f)
        assertTrue(ordered.bottomRight.x > 0.8f && ordered.bottomRight.y > 0.8f)
        assertTrue(ordered.bottomLeft.x < 0.2f && ordered.bottomLeft.y > 0.8f)
        assertTrue(ordered.isValidConvex())

        val bowtie = com.example.openshelf.core.ScanQuad(
            topLeft = com.example.openshelf.core.ScanPoint(0.1f, 0.1f),
            topRight = com.example.openshelf.core.ScanPoint(0.9f, 0.9f),
            bottomRight = com.example.openshelf.core.ScanPoint(0.9f, 0.1f),
            bottomLeft = com.example.openshelf.core.ScanPoint(0.1f, 0.9f),
        )
        assertFalse(bowtie.isValidConvex())

        val (outW, outH) = com.example.openshelf.core.ScanQuad.fullPage().computeOutputSize(3000, 4000, 2150)
        assertEquals(2150, outH)
        assertTrue(outW in 1590..1635)
    }

    @Test
    fun documentScanner_otsuAndConvexHullDetectBrightPageAndFallbackSafely() {
        val w = 120
        val h = 160
        val deskPixels = IntArray(w * h) { (0xFF shl 24) or (35 shl 16) or (35 shl 8) or 38 }
        for (y in 20 until 140) {
            for (x in 16 until 104) {
                deskPixels[y * w + x] = (0xFF shl 24) or (240 shl 16) or (238 shl 8) or 232
            }
        }
        val detected = com.example.openshelf.core.DocumentScannerEngine.detectDocumentQuadFromPixels(deskPixels, w, h)
        assertTrue("Expected detected quad to be valid convex", detected.isValidConvex())
        assertTrue("Left edge should be near 0.13, got ${detected.topLeft.x}", detected.topLeft.x in 0.08f..0.22f)
        assertTrue("Right edge should be near 0.87, got ${detected.topRight.x}", detected.topRight.x in 0.78f..0.92f)
        assertTrue("Top edge should be near 0.125, got ${detected.topLeft.y}", detected.topLeft.y in 0.08f..0.22f)
        assertTrue("Bottom edge should be near 0.875, got ${detected.bottomLeft.y}", detected.bottomLeft.y in 0.78f..0.92f)

        // Otsu should split bimodal values cleanly between 35 and 240
        val luma = IntArray(100) { if (it < 50) 35 else 240 }
        val thresh = com.example.openshelf.core.DocumentScannerEngine.computeOtsuThreshold(luma, 100)
        assertTrue("Expected Otsu threshold between 35 and 240, got $thresh", thresh in 35..239)

        // Uniform flat frame should safely fall back to full page
        val flat = IntArray(w * h) { (0xFF shl 24) or (180 shl 16) or (180 shl 8) or 180 }
        val fallback = com.example.openshelf.core.DocumentScannerEngine.detectDocumentQuadFromPixels(flat, w, h)
        assertTrue(fallback.isFullPage())
    }

    @Test
    fun documentScanner_liveQuadSmootherDampsJitterAndTriggersAutoCapture() {
        val smoother = com.example.openshelf.core.LiveQuadSmoother(requiredStableFrames = 4)
        val base = com.example.openshelf.core.ScanQuad(
            topLeft = com.example.openshelf.core.ScanPoint(0.15f, 0.15f),
            topRight = com.example.openshelf.core.ScanPoint(0.85f, 0.15f),
            bottomRight = com.example.openshelf.core.ScanPoint(0.85f, 0.85f),
            bottomLeft = com.example.openshelf.core.ScanPoint(0.15f, 0.85f),
        )
        val r1 = smoother.update(base)
        assertNotNull(r1.quad)
        assertFalse(r1.isReadyForAutoCapture)

        // Tiny tremor gets damped strongly (should stay much closer to base than jitter offset)
        val jittered = base.copy(topLeft = com.example.openshelf.core.ScanPoint(0.17f, 0.15f))
        val r2 = smoother.update(jittered)
        val smoothedQuad = requireNotNull(r2.quad) { "Expected smoothed quad after tremor frame" }
        assertTrue("Tremor should be smoothed below 0.16, got ${smoothedQuad.topLeft.x}", smoothedQuad.topLeft.x < 0.16f)

        // Steady frames fill stability tracker to auto-capture ready
        smoother.update(base)
        val r4 = smoother.update(base)
        assertTrue("Expected auto-capture ready after steady frames", r4.isReadyForAutoCapture)
        assertEquals(1f, r4.stabilityProgress, 0.01f)

        // Sensor rotation maps coordinates cleanly
        val rotated90 = com.example.openshelf.core.DocumentScannerEngine.rotateQuadNormalized(
            com.example.openshelf.core.ScanQuad.inset(0.1f),
            90,
        )
        assertTrue(rotated90.isValidConvex())
    }

    @Test
    fun documentScanner_whiteBalanceClaheEcoAndWolfSauvolaKeepInkCrisp() {
        val w = 80
        val h = 80
        // Simulate warm yellow tungsten bulb tint + uneven shadow from left (90) to right (240)
        val shadowed = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val bg = (90 + (x.toFloat() / (w - 1)) * 150f).toInt().coerceIn(0, 255)
                val isInk = (y in 36..44 && x in 14..22) || (y in 36..44 && x in 56..64)
                val r = if (isInk) (bg * 0.2f).toInt() else bg
                val g = if (isInk) (bg * 0.2f).toInt() else (bg * 0.94f).toInt()
                val b = if (isInk) (bg * 0.2f).toInt() else (bg * 0.72f).toInt() // yellow cast
                shadowed[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        // Wolf-Jolion / Sauvola B&W
        val bwPixels = shadowed.copyOf()
        com.example.openshelf.core.DocumentScannerEngine.enhancePagePixels(
            argb = bwPixels,
            width = w,
            height = h,
            mode = com.example.openshelf.core.ScanFilterMode.BLACK_AND_WHITE,
            shadowRemoval = true,
        )
        assertTrue((bwPixels[10 * w + 10] and 0xFF) > 220)
        assertTrue((bwPixels[10 * w + 70] and 0xFF) > 220)
        assertTrue((bwPixels[40 * w + 18] and 0xFF) < 60)
        assertTrue((bwPixels[40 * w + 60] and 0xFF) < 60)

        // Per-channel white-balance neutralizes yellow tungsten cast into clean neutral white paper
        val magicPixels = shadowed.copyOf()
        com.example.openshelf.core.DocumentScannerEngine.enhancePagePixels(
            argb = magicPixels,
            width = w,
            height = h,
            mode = com.example.openshelf.core.ScanFilterMode.MAGIC_COLOR,
            shadowRemoval = true,
        )
        val pRight = magicPixels[10 * w + 70]
        val mr = (pRight shr 16) and 0xFF
        val mb = pRight and 0xFF
        assertTrue("White balance should neutralize yellow cast (R=$mr, B=$mb)", kotlin.math.abs(mr - mb) < 18)

        // Pure-Kotlin CLAHE keeps paper bright and ink dark
        val clahePixels = shadowed.copyOf()
        com.example.openshelf.core.DocumentScannerEngine.enhancePagePixels(
            argb = clahePixels,
            width = w,
            height = h,
            mode = com.example.openshelf.core.ScanFilterMode.ENHANCE_CLAHE,
            shadowRemoval = true,
        )
        val clahePaper = clahePixels[10 * w + 70] and 0xFF
        val claheInk = clahePixels[40 * w + 60] and 0xFF
        assertTrue("CLAHE should keep ink darker than paper ($claheInk vs $clahePaper)", claheInk < clahePaper - 80)

        // Eco ink-saver softens dark ink floor (~46) while keeping paper pure white
        val ecoPixels = shadowed.copyOf()
        com.example.openshelf.core.DocumentScannerEngine.enhancePagePixels(
            argb = ecoPixels,
            width = w,
            height = h,
            mode = com.example.openshelf.core.ScanFilterMode.ECO,
            shadowRemoval = true,
        )
        val ecoPaper = ecoPixels[10 * w + 10] and 0xFF
        val ecoInk = ecoPixels[40 * w + 18] and 0xFF
        assertTrue("Eco paper should be pure white, got $ecoPaper", ecoPaper > 240)
        assertTrue("Eco ink should be soft charcoal (~46), got $ecoInk", ecoInk in 30..85)
    }

    @Test
    fun documentScanner_writeCompactPdfProducesValidSpecCompliantPdf14() {
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0xFF.toByte(), 0xD9.toByte())
        val pages = listOf(
            com.example.openshelf.core.PdfJpegPage(jpegBytes = fakeJpeg, widthPx = 1200, heightPx = 1600),
            com.example.openshelf.core.PdfJpegPage(jpegBytes = fakeJpeg, widthPx = 1600, heightPx = 1000),
        )
        val out = java.io.ByteArrayOutputStream()
        com.example.openshelf.core.DocumentScannerEngine.writeCompactPdfToStream(pages, out, "CamScan Test")
        val bytes = out.toByteArray()
        val text = String(bytes, Charsets.ISO_8859_1)

        assertTrue(text.startsWith("%PDF-1.4\n"))
        assertTrue(text.contains("/Type /Catalog"))
        assertTrue(text.contains("/Type /Pages /Count 2"))
        assertTrue(text.contains("/Title (CamScan Test)"))
        assertTrue(text.contains("/Creator (boooqd Scanner)"))
        assertEquals(2, Regex("/Type /Page\\b").findAll(text).count())
        assertTrue(text.contains("/Filter /DCTDecode"))
        assertTrue(text.contains("xref\n0 10\n"))
        assertTrue(text.contains("/Info 3 0 R"))
        assertTrue(text.trimEnd().endsWith("%%EOF"))

        val xrefHeaderIdx = text.indexOf("0000000000 65535 f \n")
        assertTrue(xrefHeaderIdx > 0)
        val obj1Offset = text.substring(xrefHeaderIdx + 20, xrefHeaderIdx + 30).toInt()
        assertEquals("1 0 obj", String(bytes, obj1Offset, 7, Charsets.US_ASCII))
    }
}


