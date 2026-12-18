package com.musicplayer.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.musicplayer.app.MusicViewModel
import com.musicplayer.app.ThemeMode
import com.musicplayer.app.online.DownloadStatus
import com.musicplayer.app.online.Downloads
import com.musicplayer.app.online.OnlineResult

@Composable
fun NowPlayingScreen(vm: MusicViewModel, onClose: () -> Unit) {
    val state = vm.player
    val song = state.song ?: return
    val dark = when (vm.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    StatusBarIcons(dark = !dark)
    val background = MaterialTheme.colorScheme.background
    val foreground = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = LocalAccent.current
    val active = if (dark) accent else MaterialTheme.colorScheme.primary

    val cover = if (song.isOnline) null else rememberCoverColor(song.albumId)
    val wash by animateColorAsState(lerp(background, cover ?: active, if (dark) .24f else .15f),
        tween(600), label = "Luz da capa")
    val shape by animateDpAsState(if (state.isPlaying) 24.dp else 38.dp, label = "Tocar")
    var dragging by remember(song.id, song.onlineId) { mutableStateOf<Float?>(null) }
    val duration = state.duration.coerceAtLeast(1)
    val shown = dragging ?: (state.position.toFloat() / duration).coerceIn(0f, 1f)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(wash, background, background)))
            .systemBarsPadding()
            // Impede que toques atravessem para a tela de baixo
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
    ) {
        val gutter = if (maxWidth < 360.dp) 12.dp else 24.dp
        val artWidth = minOf(maxWidth - gutter * 2, maxOf(175.dp, (maxHeight - 336.dp) / .86f), 520.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = gutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Fechar", tint = foreground, modifier = Modifier.size(32.dp))
                }
                Text(
                    if (state.isPlaying) "TOCANDO" else "EM PAUSA", color = foreground,
                    letterSpacing = 1.3.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleSmall,
                )
                IconButton(onClick = { vm.queueOpen = true }) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Fila de reprodução", tint = foreground)
                }
                // Música da internet ainda não está na biblioteca: não dá para pôr em playlist
                if (!song.isOnline) {
                    IconButton(onClick = { vm.songsForPlaylistDialog = listOf(song) }) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Adicionar à playlist", tint = foreground)
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            Sleeve(song, state.isPlaying, Modifier.width(artWidth).height(artWidth * .86f), vm::next, vm::previous)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title, color = foreground, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pulse(state.isPlaying, Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(song.artist, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val onlineId = song.onlineId
                if (onlineId != null) {
                    // Tocando da internet: em vez de favoritar, oferece baixar para a biblioteca
                    val download = Downloads.states[onlineId]
                    when {
                        download?.status == DownloadStatus.DONE ->
                            Icon(Icons.Rounded.CheckCircle, "Baixada", tint = active, modifier = Modifier.padding(12.dp))
                        download?.active == true ->
                            CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), color = active, strokeWidth = 2.dp)
                        else -> IconButton(onClick = {
                            vm.downloadOnline(OnlineResult(onlineId, song.title, song.artist, state.duration / 1000))
                        }) {
                            Icon(Icons.Rounded.Download, "Baixar para a biblioteca", tint = foreground)
                        }
                    }
                } else {
                    val fav = song.id in vm.favorites
                    IconButton(onClick = { vm.toggleFavorite(song) }) {
                        Icon(
                            if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            if (fav) "Remover das favoritas" else "Favoritar",
                            tint = if (fav) active else foreground,
                        )
                    }
                }
            }

            Spacer(Modifier.size(16.dp))
            Slider(
                value = shown,
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { vm.seekTo((it * duration).toLong()) }
                    dragging = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = active,
                    activeTrackColor = active,
                    inactiveTrackColor = if (dark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFD7DDD7),
                ),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(formatTime((shown * duration).toLong()), color = secondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                Text(formatTime(state.duration), color = secondary, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.size(16.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = vm::toggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle, "Aleatório",
                        tint = if (state.shuffle) active else secondary,
                    )
                }
                IconButton(onClick = vm::previous, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = foreground, modifier = Modifier.size(40.dp))
                }
                Box(
                    Modifier.size(76.dp).clip(RoundedCornerShape(shape)).background(accent).clickable(onClick = vm::togglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (state.isPlaying) "Pausar" else "Tocar",
                        tint = Color.Black, modifier = Modifier.size(44.dp),
                    )
                }
                IconButton(onClick = vm::next, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipNext, "Próxima", tint = foreground, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = vm::cycleRepeat) {
                    Icon(
                        if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "Repetir",
                        tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) secondary else active,
                    )
                }
            }
            Spacer(Modifier.size(32.dp))
        }
    }
}
