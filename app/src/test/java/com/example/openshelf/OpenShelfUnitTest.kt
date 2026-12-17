package com.example.openshelf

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

class OpenShelfUnitTest {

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
        assertFalse(com.example.openshelf.model.MenuShortcutId.TOGGLE_THEME in defaultPrefs.visibleMenuShortcuts)
        assertFalse(com.example.openshelf.model.MenuShortcutId.CONTINUE_READING in defaultPrefs.visibleMenuShortcuts)
        assertTrue(com.example.openshelf.model.MenuShortcutId.HOME in defaultPrefs.visibleMenuShortcuts)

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
                assertNotEquals(neutral.background, tinted.background)
                assertNotEquals(tinted.background, vivid.background)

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
                assertTrue(
                    "Tinted glass cards should use softer opacity than neutral to blend smoothly",
                    tintedGlass.cardBg.alpha < neutralGlass.cardBg.alpha,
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
    fun feedPreferences_normalizedIncludesTopUsersDownloadsAndAppearanceThemes() {
        val prefs = com.example.openshelf.model.FeedPreferences()
        assertTrue(com.example.openshelf.model.ExploreFeedSectionId.TOP_USERS in prefs.visibleExploreSections)
        assertTrue(com.example.openshelf.model.LibraryFeedId.DOWNLOADS in prefs.visibleLibraryFeeds)
        assertTrue(com.example.openshelf.model.MenuShortcutId.APPEARANCE_THEMES in prefs.visibleMenuShortcuts)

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
        assertEquals("পথের পাঁচালী", com.example.openshelf.model.BookArchiveMetaCodec.normalizeWorkTitleKey("পথের পাঁচালী (২য় সংস্করণ)"))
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
}


