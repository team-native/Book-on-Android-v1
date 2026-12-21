package com.teamnative.bookon.feature.library.presentation.component

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.teamnative.bookon.core.designsystem.theme.BookOnTheme
import com.teamnative.bookon.core.ui.model.BookOnFilterChipUiModel
import org.junit.Rule
import org.junit.Test

class BookOnLibraryHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sortSelectionIsExposedToAccessibility() {
        compose.setContent {
            BookOnTheme {
                BookOnLibraryHeader(
                    title = "도서실",
                    sortOptions = listOf(BookOnFilterChipUiModel("인기순", true), BookOnFilterChipUiModel("신간순", false)),
                    onSortClick = {},
                )
            }
        }
        compose.onNodeWithText("인기순").assertIsSelected()
        compose.onNodeWithText("신간순").assertIsNotSelected()
    }
}
