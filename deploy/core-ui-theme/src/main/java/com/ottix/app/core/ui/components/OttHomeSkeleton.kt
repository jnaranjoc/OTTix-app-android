package com.ottix.app.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ottix.app.core.ui.theme.OttSpacing

@Composable
fun OttHomeLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = OttSpacing.lg, vertical = OttSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(OttSpacing.xxl),
    ) {
        OttShimmerBar(modifier = Modifier.height(28.dp).width(160.dp))
        OttShimmerCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
        )
        repeat(3) {
            OttShimmerBar(modifier = Modifier.height(18.dp).width(200.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(OttSpacing.md),
            ) {
                repeat(4) {
                    OttShimmerCard(
                        modifier = Modifier
                            .width(174.dp)
                            .height(168.dp),
                    )
                }
            }
        }
    }
}
