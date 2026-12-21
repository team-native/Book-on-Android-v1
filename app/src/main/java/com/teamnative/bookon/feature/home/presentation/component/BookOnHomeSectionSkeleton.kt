package com.teamnative.bookon.feature.home.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.teamnative.bookon.core.designsystem.theme.AppComponentSize
import com.teamnative.bookon.core.designsystem.theme.AppRadius
import com.teamnative.bookon.core.designsystem.theme.AppSpacing
import com.teamnative.bookon.feature.home.presentation.home.HomeSection

@Composable
fun BookOnHomeSectionSkeleton(section: HomeSection) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
        SkeletonBlock(Modifier.width(AppComponentSize.HomeBookCardWidth).height(AppComponentSize.SmallChipHeight))
        when (section) {
            HomeSection.NOTICE -> {
                SkeletonBlock(Modifier.fillMaxWidth().height(AppComponentSize.StatSummaryCardHeight))
            }

            HomeSection.RECOMMENDATION, HomeSection.NEW_BOOKS -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.Content),
                ) {
                    repeat(2) {
                        SkeletonBlock(
                            Modifier
                                .width(
                                    AppComponentSize.HomeBookCoverWidth,
                                ).height(AppComponentSize.HomeBookCoverHeight),
                        )
                    }
                }
            }

            HomeSection.POPULAR -> {
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small)) {
                    repeat(2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Small),
                            modifier = Modifier.weight(1f),
                        ) {
                            SkeletonBlock(
                                Modifier
                                    .width(AppComponentSize.PopularBookCoverWidth)
                                    .height(AppComponentSize.PopularBookCoverHeight),
                            )
                            SkeletonBlock(Modifier.weight(1f).height(AppComponentSize.SmallChipHeight))
                        }
                    }
                }
            }

            HomeSection.PROFILE -> {
                Unit
            }
        }
    }
}

@Composable
private fun SkeletonBlock(modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(AppRadius.IconButton)).background(MaterialTheme.colorScheme.surfaceVariant))
}
