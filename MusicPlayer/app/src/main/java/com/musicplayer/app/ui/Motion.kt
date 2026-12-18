package com.musicplayer.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.musicplayer.app.data.Song
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun Grooves(color: Color) {
    Canvas(Modifier.fillMaxSize()) {
        repeat(15) { i ->
            drawCircle(color, size.minDimension * (0.25f + i * 0.053f), style = Stroke(1.dp.toPx()))
        }
    }
}

// Indicador de reprodução decorativo, sem acesso ao microfone.
@Composable
internal fun Pulse(playing: Boolean, modifier: Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val time = if (playing) rememberInfiniteTransition(label = "Pulso").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "Barras"
    ) else null
    Canvas(modifier) {
        val step = size.width / 5f
        repeat(5) { n ->
            val phase = time?.value ?: 0f
            val fraction = if (playing) 0.52f + 0.33f * sin(2 * PI * (phase * (2 + n % 2) + n * 0.21)).toFloat()
                else 0.25f + (n % 3) * 0.2f
            val radius = size.height * fraction / 2
            val x = (n + 0.5f) * step
            drawLine(color, Offset(x, center.y - radius), Offset(x, center.y + radius), step * 0.56f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun Record(modifier: Modifier, playing: Boolean, label: Color) {
    val spin = if (playing) rememberInfiniteTransition(label = "Vinil").animateFloat(
        0f, 360f, infiniteRepeatable(tween(7500, easing = LinearEasing)), label = "Giro"
    ) else null
    Canvas(modifier) {
        val r = size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(Color(0xFF393744), Color(0xFF101015)), radius = r))
        rotate(spin?.value ?: 0f) {
            drawCircle(Brush.sweepGradient(listOf(Color.Transparent, Color.White.copy(0.20f), Color.Transparent,
                Color.Transparent, Color.White.copy(0.15f), Color.Transparent)))
            repeat(13) {
                drawCircle(Color.White.copy(0.12f), r * (0.40f + it * 0.046f), style = Stroke(r * 0.006f))
            }
            drawCircle(label, r * 0.34f)
            drawCircle(Color.Black.copy(0.60f), r * 0.058f)
            drawCircle(Color.Black.copy(0.45f), r * 0.04f, center + Offset(r * 0.21f, 0f))
        }
    }
}

@Composable
internal fun Sleeve(song: Song, playing: Boolean, modifier: Modifier, next: () -> Unit, previous: () -> Unit) {
    val scale by animateFloatAsState(if (playing) 1f else .92f, spring(stiffness = 240f), label = "Capa")
    var drag by remember { mutableFloatStateOf(0f) }
    val shift by animateFloatAsState(drag * .22f, spring(stiffness = 500f), label = "Arraste")
    Box(modifier.pointerInput(song.id, song.onlineId) {
        drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragCancel = { drag = 0f },
            onDragEnd = {
                val threshold = size.width * 0.18f
                if (drag < -threshold) next() else if (drag > threshold) previous()
                drag = 0f
            }
        ) { change, delta -> change.consume(); drag += delta }
    }.graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationX = shift
        rotationZ = shift * .04f
    }, contentAlignment = Alignment.Center) {
        Record(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.75f).aspectRatio(1f), playing, LocalAccent.current)
        AnimatedContent(song, modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(.80f).aspectRatio(1f),
            transitionSpec = {
                (fadeIn(tween(260)) + slideInHorizontally(tween(280)) { it / 6 }) togetherWith
                    (fadeOut(tween(170)) + scaleOut(targetScale = .94f))
            }, label = "Troca de disco") { target ->
            SongArt(target, Modifier.fillMaxSize().shadow(16.dp, RoundedCornerShape(22.dp)), corner = 22.dp)
        }
    }
}
