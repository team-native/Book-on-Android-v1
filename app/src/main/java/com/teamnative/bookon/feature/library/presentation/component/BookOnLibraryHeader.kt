package com.teamnative.bookon.feature.library.presentation.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import com.teamnative.bookon.core.designsystem.theme.AppComponentSize
import com.teamnative.bookon.core.designsystem.theme.AppElevation
import com.teamnative.bookon.core.designsystem.theme.AppRadius
import com.teamnative.bookon.core.designsystem.theme.AppSpacing
import com.teamnative.bookon.core.designsystem.theme.bookOnTypography
import com.teamnative.bookon.core.ui.model.BookOnFilterChipUiModel

/** 도서실 제목과 인기순·신간순 정렬 토글을 함께 표시한다. */
@Composable
fun BookOnLibraryHeader(
    title: String,
    sortOptions: List<BookOnFilterChipUiModel>,
    onSortClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = bookOnTypography.screenTitle, color = MaterialTheme.colorScheme.onSurface)

        Spacer(modifier = Modifier.weight(1f))

        BoxWithConstraints(
            modifier =
                Modifier
                    .width(AppComponentSize.LibrarySortToggleWidth)
                    .height(AppComponentSize.LibrarySortToggleHeight)
                    .clip(RoundedCornerShape(AppRadius.Button))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(AppSpacing.Tiny),
        ) {
            val selectedIndex = sortOptions.indexOfFirst { it.selected }.coerceAtLeast(0)
            val optionWidth = maxWidth / sortOptions.size.coerceAtLeast(1)
            val selectionOffset =
                animateDpAsState(
                    targetValue = optionWidth * selectedIndex,
                    animationSpec = tween(180),
                    label = "sort selection",
                )
            Box(
                Modifier
                    .offset(
                        x = selectionOffset.value,
                    ).width(
                        optionWidth,
                    ).height(
                        AppComponentSize.LibrarySortOptionHeight,
                    ).shadow(
                        AppElevation.Field,
                        RoundedCornerShape(AppRadius.Button),
                    ).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(AppRadius.Button)),
            )
            Row(modifier = Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                sortOptions.forEachIndexed { index, option ->
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(AppComponentSize.LibrarySortOptionHeight)
                                .clip(RoundedCornerShape(AppRadius.Button))
                                .selectable(
                                    selected = option.selected,
                                    role = Role.RadioButton,
                                    onClick = { onSortClick(index) },
                                ).padding(horizontal = AppSpacing.Small),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.text,
                            style = bookOnTypography.caption,
                            color =
                                if (option.selected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                }
            }
        }
    }
}
