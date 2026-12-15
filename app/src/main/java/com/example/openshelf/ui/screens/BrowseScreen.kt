package com.example.openshelf.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookSort
import com.example.openshelf.ui.components.BookCardItem
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

@Composable
fun BrowseScreen(
    state: OpenShelfUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onLanguageSelect: (String?) -> Unit,
    onClearAuthor: () -> Unit,
    onSortSelect: (BookSort) -> Unit,
    onSelectBook: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onLoadMore: () -> Unit,
) {
    val lang = state.prefs.lang
    val bnDigits = state.useBnDigits

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Input
        OutlinedTextField(
            value = state.browseQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(if (lang == AppLang.BN) "বই বা লেখকের নাম লিখুন..." else "Filter books or authors...")
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.browseQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("browse_search_input"),
        )

        // Sort + Language + Active Author chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!state.browseAuthor.isNullOrBlank()) {
                item(key = "author_active") {
                    FilterChip(
                        selected = true,
                        onClick = onClearAuthor,
                        label = { Text("${state.browseAuthor} ✕") },
                    )
                }
            }
            items(BookSort.entries, key = { it.name }) { sort ->
                val label = when (sort) {
                    BookSort.POPULAR -> if (lang == AppLang.BN) "জনপ্রিয়" else "Popular"
                    BookSort.NEWEST -> if (lang == AppLang.BN) "নতুন" else "Newest"
                    BookSort.TOP_RATED -> if (lang == AppLang.BN) "সেরা রেটিং" else "Top Rated"
                    BookSort.MOST_VIEWED -> if (lang == AppLang.BN) "সর্বাধিক পঠিত" else "Most Viewed"
                }
                FilterChip(
                    selected = state.browseSort == sort,
                    onClick = { onSortSelect(sort) },
                    label = { Text(label) },
                )
            }
            item(key = "lang_bn") {
                FilterChip(
                    selected = state.browseLanguage == "bn",
                    onClick = { onLanguageSelect(if (state.browseLanguage == "bn") null else "bn") },
                    label = { Text(if (lang == AppLang.BN) "বাংলা বই" else "Bengali") },
                )
            }
            item(key = "lang_en") {
                FilterChip(
                    selected = state.browseLanguage == "en",
                    onClick = { onLanguageSelect(if (state.browseLanguage == "en") null else "en") },
                    label = { Text(if (lang == AppLang.BN) "ইংরেজি বই" else "English") },
                )
            }
        }

        // Categories filter row
        if (state.categories.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "cat_all") {
                    FilterChip(
                        selected = state.browseCategory == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text(if (lang == AppLang.BN) "সব বিষয়" else "All Topics") },
                    )
                }
                items(state.categories, key = { "bcat_${it.id}" }) { cat ->
                    FilterChip(
                        selected = state.browseCategory == cat.name,
                        onClick = { onCategorySelect(if (state.browseCategory == cat.name) null else cat.name) },
                        label = { Text(cat.name) },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (state.isLoadingBrowse && state.browseResults.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (state.browseResults.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (lang == AppLang.BN) "এই ফিল্টারে কোনো বই পাওয়া যায়নি।" else "No books match these filters.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.browseResults, key = { it.id }) { book ->
                    BookCardItem(
                        book = book,
                        isBookmarked = state.bookmarkedIds.contains(book.id),
                        useBnDigits = bnDigits,
                        onClick = { onSelectBook(book) },
                        onBookmarkClick = { onToggleBookmark(book) },
                    )
                }
                if (state.hasMoreBrowse) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingBrowse,
                                modifier = Modifier.testTag("browse_load_more"),
                            ) {
                                if (state.isLoadingBrowse) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(if (lang == AppLang.BN) "আরও বই লোড করুন" else "Load More Books")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
