package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SgDarkNavy
import com.example.ui.theme.SgDeepPink
import com.example.ui.theme.SgDeepestNavy
import com.example.ui.theme.SgSkyBlue
import com.example.ui.theme.SgWhite
import kotlinx.coroutines.delay

@Composable
fun SoninkeSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.75f) }
    val contentAlpha = remember { Animatable(0f) }
    val strokeProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        strokeProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        delay(350)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(360)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(SgDeepestNavy, SgDarkNavy, Color(0xFF1F1135)),
                        start = Offset.Zero,
                        end = Offset(1080f, 2200f)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Decorative ambient orbs
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = SgSkyBlue.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.85f, size.height * 0.18f)
                )
                drawCircle(
                    color = SgDeepPink.copy(alpha = 0.13f),
                    radius = size.minDimension * 0.46f,
                    center = Offset(size.width * 0.15f, size.height * 0.82f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .alpha(contentAlpha.value)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.scale(logoScale.value)
                ) {
                    Canvas(modifier = Modifier.size(124.dp)) {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(SgSkyBlue, SgDeepPink, SgSkyBlue)),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            radius = size.minDimension / 2f - 4.dp.toPx()
                        )
                    }
                    SoninkeLogoMark(size = 92.dp)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SONINKE",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SgWhite,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TEXT",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SgSkyBlue,
                        letterSpacing = 2.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Writing stroke animation ribbon
                Canvas(
                    modifier = Modifier
                        .width(180.dp)
                        .height(14.dp)
                ) {
                    val endX = size.width * strokeProgress.value
                    if (endX > 4f) {
                        val path = Path().apply {
                            moveTo(0f, size.height * 0.6f)
                            quadraticTo(
                                endX * 0.35f, size.height * 0.1f,
                                endX * 0.65f, size.height * 0.65f
                            )
                            quadraticTo(
                                endX * 0.85f, size.height * 1.0f,
                                endX, size.height * 0.4f
                            )
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(SgSkyBlue, SgDeepPink)),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.brand_slogan_primary),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFE0F2FE),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.brand_slogan_secondary),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(40.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(SgDeepPink)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SG GROUP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SgWhite.copy(alpha = 0.8f),
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}
