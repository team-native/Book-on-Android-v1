package com.teamnative.bookon.feature.library.presentation.library

import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.teamnative.bookon.R
import com.teamnative.bookon.core.designsystem.theme.AppComponentSize
import com.teamnative.bookon.core.designsystem.theme.AppSpacing
import com.teamnative.bookon.core.designsystem.theme.BookOnTheme
import com.teamnative.bookon.core.ui.component.bar.BookOnTopBar
import com.teamnative.bookon.core.ui.component.card.BookOnBookCard
import com.teamnative.bookon.core.ui.component.chip.BookOnFilterChip
import com.teamnative.bookon.core.ui.component.loading.BookOnInlineLoadingIndicator
import com.teamnative.bookon.core.ui.model.resolve
import com.teamnative.bookon.feature.library.presentation.component.BookOnLibraryHeader

/**
 * 도서실 화면은 카테고리, 정렬 필터, 도서 목록을 표시한다.
 */
@Composable
fun BookOnLibraryScreen(
    uiState: BookOnLibraryScreenUiState,
    bottomBar: @Composable () -> Unit,
    onEvent: (BookOnLibraryScreenEvent) -> Unit,
    onBookClick: (Long, String?) -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val title =
        stringResource(
            libraryTitleResource(
                onBackClick != null,
                uiState.sortOptions.getOrNull(1)?.selected == true,
            ),
        )
    Scaffold(
        modifier = modifier,
        bottomBar = bottomBar,
        topBar = {
            if (onBackClick != null) {
                BookOnTopBar(title = title, onBackClick = onBackClick)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.padding(innerPadding),
            contentPadding =
                PaddingValues(
                    start = AppSpacing.ScreenHorizontal,
                    top = AppSpacing.Content,
                    end = AppSpacing.Content,
                    bottom = AppSpacing.Section,
                ),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Content),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Content),
        ) {
            item(
                span = {
                    GridItemSpan(maxLineSpan)
                },
            ) {
                BookOnLibraryHeader(
                    title = title,
                    sortOptions = uiState.sortOptions,
                    onSortClick = { sortIndex ->
                        onEvent(BookOnLibraryScreenEvent.SortClicked(sortIndex))
                    },
                )
            }
            item(
                span = {
                    GridItemSpan(maxLineSpan)
                },
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
                    items(uiState.categories.size) { index ->
                        val category = uiState.categories[index]
                        BookOnFilterChip(
                            text = category.name,
                            selected = category.selected,
                            onClick = { onEvent(BookOnLibraryScreenEvent.CategoryClicked(category.code)) },
                        )
                    }
                }
            }
            uiState.errorMessage?.let { message ->
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    },
                ) {
                    Text(
                        text = message.resolve(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Button(
                        onClick = {
                            onEvent(BookOnLibraryScreenEvent.RetryClicked)
                        },
                    ) {
                        Text(text = stringResource(R.string.action_retry))
                    }
                }
            }
            if (uiState.isRefreshing) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BookOnInlineLoadingIndicator()
                    Text(stringResource(R.string.loading))
                }
            }
            if (!uiState.isRefreshing && uiState.errorMessage == null && uiState.books.isEmpty()) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.empty_books),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(uiState.books, key = { it.id }) { book ->
                BookOnBookCard(
                    uiState = book,
                    coverWidth = AppComponentSize.LibraryBookCoverWidth,
                    coverHeight = AppComponentSize.LibraryBookCoverHeight,
                    cardWidth = AppComponentSize.LibraryBookCoverWidth,
                    placeholderColor = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier =
                        Modifier
                            .animateItem(
                                fadeInSpec = tween(200),
                                fadeOutSpec = tween(100),
                            ).clickable(role = Role.Button, onClick = {
                                onBookClick(book.id, book.coverImageUrl)
                            }),
                )
            }
            if (uiState.isPagingLoading) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    },
                ) {
                    BookOnInlineLoadingIndicator()
                }
            }
            if (uiState.hasNext && !uiState.isPagingLoading) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    },
                ) {
                    Button(
                        onClick = {
                            onEvent(BookOnLibraryScreenEvent.LoadMoreClicked)
                        },
                    ) {
                        Text(text = stringResource(R.string.action_load_more))
                    }
                }
            }
        }
    }
}

internal fun libraryTitleResource(
    isPopularDestination: Boolean,
    isNewSort: Boolean,
): Int =
    when {
        !isPopularDestination -> R.string.nav_library
        isNewSort -> R.string.new_books_recent
        else -> R.string.popular_books_school
    }

@Preview(showBackground = true)
@Composable
private fun BookOnLibraryScreenPreview() {
    BookOnTheme {
        BookOnLibraryScreen(
            uiState = sampleLibraryUiState(),
            bottomBar = {},
            onEvent = {},
            onBookClick = { _, _ -> },
        )
    }
}
