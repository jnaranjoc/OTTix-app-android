package com.ottix.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ottix.app.core.ui.components.OttShimmerBar
import com.ottix.app.core.ui.components.OttShimmerCard
import com.ottix.app.core.ui.theme.OttSpacing

/** Banner → promo → destacado (sin duplicar barra inferior). */
@Composable
fun HomePortalSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = OttSpacing.lg, vertical = OttSpacing.md),
        verticalArrangement = Arrangement.spacedBy(OttSpacing.lg),
    ) {
        OttShimmerBar(modifier = Modifier.width(140.dp).height(24.dp))
        OttShimmerCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
        )
        OttShimmerCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        )
        OttShimmerBar(modifier = Modifier.fillMaxWidth().height(20.dp))
        OttShimmerCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        )
        OttShimmerCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        )
    }
}
