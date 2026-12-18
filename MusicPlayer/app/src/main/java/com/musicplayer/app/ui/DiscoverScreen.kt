package com.musicplayer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicplayer.app.Detail
import com.musicplayer.app.DetailKind
import com.musicplayer.app.MusicViewModel

@Composable
fun DiscoverScreen(vm: MusicViewModel, onLibrary: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 20.dp, bottom = 14.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Pulse(vm.player.isPlaying, Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text("Música", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF201626), Color(0xFF472642))))) {
                Box(Modifier.align(Alignment.CenterEnd).size(230.dp).offset(x = 44.dp)) {
                    Grooves(LocalAccent.current.copy(alpha = .16f))
                }
                Batu("som", Modifier.align(Alignment.BottomEnd).fillMaxWidth(.44f).aspectRatio(1f).offset(y = 6.dp))
                Column(Modifier.fillMaxWidth(.66f).padding(start = 20.dp, top = 24.dp, bottom = 22.dp, end = 4.dp)) {
                    val local = vm.songs.isNotEmpty()
                    Text(if (local) "MIX LOCAL" else "BUSCA ONLINE", color = LocalAccent.current,
                        style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Text(if (local) "No aleatório" else "Descubra um som", color = Color.White,
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text(if (local) "Sua biblioteca inteira" else "Por artista ou título",
                        color = Color(0xFFF0DEEE), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { if (local) vm.play(vm.songs, shuffle = true) else vm.onlineOpen = true },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalAccent.current, contentColor = Color.Black),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                        Icon(if (local) Icons.Rounded.Shuffle else Icons.Rounded.Search, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (local) "Misturar" else "Buscar")
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Suas playlists", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onLibrary) { Text("Ver biblioteca") }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    LibraryCard("Favoritas", "${vm.favorites.size} músicas", vm.songs.firstOrNull { it.id in vm.favorites }?.albumId) {
                        vm.open(Detail(DetailKind.FAVORITES, "fav", "Favoritas"))
                    }
                }
                items(vm.playlists.size) { index ->
                    val playlist = vm.playlists[index]
                    val art = vm.songs.firstOrNull { it.id in playlist.songIds }?.albumId
                    LibraryCard(playlist.name, "${playlist.songIds.size} músicas", art) {
                        vm.open(Detail(DetailKind.PLAYLIST, playlist.id, playlist.name))
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Suas músicas", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onLibrary) { Text("Ver todas") }
            }
        }
        if (vm.songs.isEmpty()) {
            item { Text("Suas músicas aparecerão aqui.", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(minOf(vm.songs.size, 8)) { index ->
                val song = vm.songs[index]
                SongRow(song, vm.player.song?.id == song.id,
                    onClick = { vm.play(vm.songs, index) },
                    onPlayNext = { vm.playNext(song) },
                    onAddToQueue = { vm.addToQueue(listOf(song)) },
                    onAddToPlaylist = { vm.songsForPlaylistDialog = listOf(song) })
            }
        }
    }
}

@Composable
fun LibraryCard(title: String, subtitle: String, albumId: Long?, onClick: () -> Unit) {
    Column(
        Modifier.width(138.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick).padding(8.dp)
    ) {
        if (albumId != null) AlbumArt(albumId, Modifier.fillMaxWidth().aspectRatio(1f), corner = 10.dp)
        else Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Grooves(MaterialTheme.colorScheme.primary.copy(.16f))
            if (title == "Favoritas") Icon(Icons.Rounded.Favorite, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
            else Record(Modifier.size(80.dp), false, LocalAccent.current)
        }
        Spacer(Modifier.height(8.dp))
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
