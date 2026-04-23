package com.ottix.tv.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.app.domain.model.Channel
import com.ottix.tv.ui.TvLayout

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvRow(
    title: String,
    channels: List<Channel>,
    onChannelClick: (Channel) -> Unit,
    modifier: Modifier = Modifier,
    favoriteChannelIds: Set<String> = emptySet(),
    onToggleFavorite: ((Channel, Boolean) -> Unit)? = null,
    firstItemFocusRequester: FocusRequester? = null,
    /** DPAD ↑ desde la primera card vuelve al CTA del hero. */
    firstItemUpFocusRequester: FocusRequester? = null,
) {
    val favoriteIds = remember(favoriteChannelIds) { favoriteChannelIds }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = TvLayout.ScreenPaddingHorizontal),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding =
                PaddingValues(
                    horizontal = TvLayout.ScreenPaddingHorizontal,
                    vertical = 10.dp,
                ),
        ) {
            itemsIndexed(
                items = channels,
                key = { _, ch -> ch.id },
                contentType = { _, _ -> "tv_channel_card" },
            ) { index, ch ->
                val fav = favoriteIds.contains(ch.id)
                var cellMod: Modifier = Modifier
                if (index == 0 && firstItemFocusRequester != null) {
                    cellMod = cellMod.focusRequester(firstItemFocusRequester)
                }
                if (index == 0 && firstItemUpFocusRequester != null) {
                    val upT = firstItemUpFocusRequester
                    cellMod =
                        cellMod.focusProperties {
                            up = upT
                        }
                }
                TvChannelCard(
                    channel = ch,
                    isFavorite = fav,
                    onClick = { onChannelClick(ch) },
                    onToggleFavorite =
                        onToggleFavorite?.let { cb ->
                            { cb(ch, !fav) }
                        },
                    modifier = cellMod,
                )
            }
        }
    }
}
