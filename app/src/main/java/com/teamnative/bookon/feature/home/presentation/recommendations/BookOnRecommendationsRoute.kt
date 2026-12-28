package com.teamnative.bookon.feature.home.presentation.recommendations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.teamnative.bookon.R
import com.teamnative.bookon.core.designsystem.theme.AppSpacing
import com.teamnative.bookon.core.ui.component.bar.BookOnTopBar
import com.teamnative.bookon.core.ui.component.book.BookOnBookListItem
import com.teamnative.bookon.core.ui.component.loading.BookOnLoadingScreen

@Composable
fun BookOnRecommendationsRoute(
    onBackClick: () -> Unit,
    onBookClick: (Long, String?) -> Unit,
    onKeywordClick: (String) -> Unit,
    viewModel: BookOnRecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loading) {
        BookOnLoadingScreen()
    } else {
        Scaffold(
            topBar = {
                BookOnTopBar(title = stringResource(R.string.today_recommendations), onBackClick = onBackClick)
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(AppSpacing.ScreenHorizontal),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Content),
            ) {
                if (state.failed) {
                    item {
                        Text(stringResource(R.string.error_load_books))
                        Button(onClick = viewModel::retry) { Text(stringResource(R.string.action_retry)) }
                    }
                } else if (state.books.isEmpty() && state.popularKeywords.isEmpty()) {
                    item { Text(stringResource(R.string.empty_books)) }
                }
                items(state.popularKeywords) { keyword ->
                    Text(keyword, modifier = Modifier.clickable { onKeywordClick(keyword) })
                }
                items(state.books, key = { it.bookId }) { book ->
                    BookOnBookListItem(
                        title = book.title,
                        metaText = book.author,
                        coverImageUrl = book.coverImageUrl,
                        onClick = { onBookClick(book.bookId, book.coverImageUrl) },
                    )
                }
            }
        }
    }
}
