package com.ottix.app.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ottix.app.core.ui.theme.OttSpacing

@Composable
fun ContentRowHorizontal(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = OttSpacing.lg),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(OttSpacing.lg),
    content: LazyListScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(OttSpacing.md),
    ) {
        OttSectionHeader(
            title = title,
            subtitle = subtitle,
        )
        LazyRow(
            contentPadding = contentPadding,
            horizontalArrangement = horizontalArrangement,
            content = content,
        )
    }
}

@Composable
fun ContentRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = OttSpacing.lg),
    content: LazyListScope.() -> Unit,
) {
    ContentRowHorizontal(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        contentPadding = contentPadding,
        content = content,
    )
}
