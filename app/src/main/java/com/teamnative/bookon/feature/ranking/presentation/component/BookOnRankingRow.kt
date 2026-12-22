package com.teamnative.bookon.feature.ranking.presentation.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import com.teamnative.bookon.BuildConfig
import com.teamnative.bookon.core.designsystem.theme.AppComponentSize
import com.teamnative.bookon.core.designsystem.theme.AppIconSize
import com.teamnative.bookon.core.designsystem.theme.AppSpacing
import com.teamnative.bookon.core.designsystem.theme.bookOnTypography
import com.teamnative.bookon.feature.ranking.presentation.model.BookOnRankingMemberUiModel

/**
 * 랭킹 카드 내부의 한 사용자 행이다.
 * rank, 사용자 정보, 권수 표시가 한 줄에서 안정적으로 줄임 처리되도록 구성한다.
 */
@Composable
fun BookOnRankingRow(
    member: BookOnRankingMemberUiModel,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(AppComponentSize.RankingListRowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.width(AppIconSize.Default),
            text = member.rank.toString(),
            style = bookOnTypography.bodySemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.width(AppSpacing.Item))

        RankingAvatar(
            avatarRes = member.avatarRes,
            avatarUrl = member.avatarUrl,
            contentDescription = member.avatarContentDescription,
            modifier = Modifier.size(AppIconSize.Medium),
        )

        Spacer(modifier = Modifier.width(AppSpacing.Item))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = member.name,
                style = bookOnTypography.bodySemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = member.description,
                style = bookOnTypography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(AppSpacing.Item))

        Text(
            text = member.bookCountText,
            style = bookOnTypography.caption,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun RankingAvatar(
    @DrawableRes avatarRes: Int?,
    avatarUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = if (avatarUrl.startsWith("/")) BuildConfig.BASE_URL.trimEnd('/') + avatarUrl else avatarUrl,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (avatarRes != null) {
            Image(
                modifier = Modifier.fillMaxSize(),
                painter = painterResource(avatarRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .size(AppIconSize.Default)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
            )
        }
    }
}
