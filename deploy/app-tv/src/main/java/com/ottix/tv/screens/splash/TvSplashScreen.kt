package com.ottix.tv.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.ui.res.painterResource
import com.ottix.tv.R
import com.ottix.tv.components.TvPill

private val SplashBgTopDefault = Color(0xFF0B0B0F)
private val SplashBgBottomDefault = Color(0xFF12161C)
private val SplashBgTopVeloox = Color(0xFF11151A)
private val SplashBgBottomVeloox = Color(0xFF1F2937)
private val SplashLogoMaxWidth = 430.dp
private val SplashLogoMaxHeight = 160.dp
private val SplashSpinnerSize = 36.dp
private val SplashSpinnerStroke = 2.5.dp

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSplashScreen(
    state: TvSplashState,
    tenantName: String?,
    logoUrl: String?,
    onRetry: () -> Unit,
) {
    val displayName = tenantName?.ifBlank { null } ?: "VelooxPlus"
    val isVelooxBrand = displayName.contains("veloox", ignoreCase = true)
    val bgTop = if (isVelooxBrand) SplashBgTopVeloox else SplashBgTopDefault
    val bgBottom = if (isVelooxBrand) SplashBgBottomVeloox else SplashBgBottomDefault

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(bgTop, bgBottom),
                        ),
                    ),
        )
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 56.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Imagen fija de marca para evitar cambios visuales durante bootstrap.
            Image(
                painter = painterResource(id = R.drawable.ic_splash_brand_logo),
                contentDescription = displayName,
                modifier =
                    Modifier
                        .widthIn(max = SplashLogoMaxWidth)
                        .heightIn(max = SplashLogoMaxHeight)
                        .padding(bottom = 28.dp)
                        .alpha(0.98f),
                contentScale = ContentScale.Fit,
            )
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.padding(bottom = 24.dp),
            )

            when (state) {
                TvSplashState.Loading -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(SplashSpinnerSize),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = SplashSpinnerStroke,
                        trackColor = Color.White.copy(alpha = 0.12f),
                    )
                }

                is TvSplashState.Error -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    TvPill(
                        label = stringResource(R.string.tv_home_retry),
                        onClick = onRetry,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }
        }
    }
}
