package com.github.damontecres.stashapp.ui.components.playback

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.stashapp.ui.PreviewTheme
import kotlin.math.ceil

/**
 * Shown while back is held to delete the scene: a ring that fills over [durationMs] with the seconds left
 */
@Composable
fun FastDeleteCountdown(
    title: String,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = durationMs.toInt(), easing = LinearEasing))
    }
    val secondsLeft = ceil((1f - progress.value) * durationMs / 1000f).toInt().coerceAtLeast(1)
    val ringColor = MaterialTheme.colorScheme.error
    val trackColor = Color.White.copy(alpha = .2f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .widthIn(max = 480.dp)
                .background(Color.Black.copy(alpha = .8f), RoundedCornerShape(16.dp))
                .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Text(
            text = "Delete scene & file",
            color = Color.White,
            fontSize = 20.sp,
        )
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(110.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                drawArc(trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                drawArc(ringColor, startAngle = -90f, sweepAngle = 360f * progress.value, useCenter = false, style = stroke)
            }
            Text(
                text = secondsLeft.toString(),
                color = Color.White,
                fontSize = 44.sp,
            )
        }
        Text(
            text = title,
            color = Color.White,
            fontSize = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Release to cancel",
            color = Color.White.copy(alpha = .7f),
            fontSize = 14.sp,
        )
    }
}

@Preview
@Composable
private fun FastDeleteCountdownPreview() {
    PreviewTheme {
        FastDeleteCountdown("Some scene title", 3000L)
    }
}
