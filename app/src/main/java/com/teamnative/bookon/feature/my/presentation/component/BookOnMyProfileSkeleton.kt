package com.teamnative.bookon.feature.my.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.teamnative.bookon.R
import com.teamnative.bookon.core.designsystem.theme.AppComponentSize
import com.teamnative.bookon.core.designsystem.theme.AppIconSize
import com.teamnative.bookon.core.designsystem.theme.AppRadius
import com.teamnative.bookon.core.designsystem.theme.AppSpacing

@Composable
fun BookOnMyProfileSkeleton() {
    val loadingDescription = stringResource(R.string.state_loading)
    Row(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = loadingDescription },
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(AppIconSize.Avatar)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Tiny),
        ) {
            SkeletonLine(Modifier.fillMaxWidth(0.5f))
            SkeletonLine(Modifier.fillMaxWidth(0.7f))
        }
    }
}

@Composable
fun BookOnMyStatSkeleton() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(AppComponentSize.StatSummaryCardHeight)
            .clip(RoundedCornerShape(AppRadius.Card))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
private fun SkeletonLine(modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(AppComponentSize.SmallChipHeight)
            .clip(RoundedCornerShape(AppRadius.IconButton))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}
