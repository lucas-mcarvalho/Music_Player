package com.musicplayer.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.musicplayer.app.updates.UpdateModel

@Composable
internal fun Batu(pose: String, modifier: Modifier) {
    AsyncImage("file:///android_asset/batu/$pose.webp", null, modifier)
}

private data class Step(val art: String, val heading: String, val body: String)
private val tour = listOf(
    Step("oi", "Oi, eu sou o Batu!", "Vou te mostrar onde ficam suas músicas. Na Biblioteca, deslize entre artistas, álbuns, pastas e playlists. A lupa nessa tela procura nos arquivos do celular."),
    Step("disco", "Monte sua seleção", "Segure uma música para selecionar várias. No menu de três pontos, escolha Tocar a seguir ou Adicionar à fila. O coração do player guarda as favoritas da biblioteca."),
    Step("som", "Dê o seu ritmo", "Toque no mini player para abrir a capa. Deslize sobre ela para trocar de faixa. Toque na lista no alto da tela para conferir o que vem a seguir."),
    Step("fita", "Descubra e salve", "Em Buscar, digite uma música ou cole um link do YouTube. A seta de download salva o áudio na pasta Música Online. Use o botão de downloads para acompanhar."),
    Step("oi", "Do seu jeito", "Na Biblioteca, toque na paleta para mudar as cores. Toque no meu rosto para rever este guia ou procurar uma atualização do app.")
)

@Composable
internal fun BatuMenu(onTour: () -> Unit, onUpdate: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.semantics {
            contentDescription = "Batu, guia e atualizações"
        }) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)) {
                Batu("oi", Modifier.requiredSize(59.dp).offset(y = 13.dp))
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Guia do Batu") }, leadingIcon = { Icon(Icons.Rounded.Headphones, null) },
                onClick = { open = false; onTour() })
            DropdownMenuItem(text = { Text("Verificar atualizações") }, leadingIcon = { Icon(Icons.Rounded.SystemUpdate, null) },
                onClick = { open = false; onUpdate() })
        }
    }
}

@Composable
internal fun BatuGuide(onDone: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDone) {
        Surface(shape = RoundedCornerShape(30.dp), color = colors.surfaceContainer) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Guia do Batu", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    TextButton(onClick = onDone) { Text(if (index < tour.lastIndex) "Pular" else "Fechar") }
                }
                AnimatedContent(index, transitionSpec = {
                    val sign = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(230)) + slideInHorizontally { sign * it / 5 }) togetherWith
                        (fadeOut(tween(120)) + slideOutHorizontally { -sign * it / 5 })
                }, label = "Guia") { page ->
                    val step = tour[page]
                    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(164.dp).clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.surfaceVariant))),
                            contentAlignment = Alignment.Center) {
                            Grooves(colors.primary.copy(alpha = 0.17f))
                            Batu(step.art, Modifier.size(154.dp))
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(step.heading, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Text(step.body, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
                Row(Modifier.padding(vertical = 20.dp).semantics { contentDescription = "Etapa ${index + 1} de ${tour.size}" },
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(tour.size) { n ->
                        val width by animateDpAsState(if (index == n) 26.dp else 7.dp, label = "Etapa")
                        Box(Modifier.size(width, 7.dp).background(if (n == index) colors.primary else colors.onSurface.copy(alpha = 0.2f), CircleShape))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (index > 0) TextButton(onClick = { index-- }) { Text("Voltar") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { if (index == tour.lastIndex) onDone() else index++ }) {
                        Text(if (index == tour.lastIndex) "Começar" else "Próximo")
                    }
                }
            }
        }
    }
}

@Composable
internal fun UpdatesDialog(onClose: () -> Unit) {
    val model: UpdateModel = viewModel()
    val context = LocalContext.current
    val dismiss = { model.cancel(); onClose() }
    LaunchedEffect(model) { if (!model.busy) model.check() }
    AlertDialog(onDismissRequest = dismiss,
        icon = { Icon(Icons.Rounded.SystemUpdate, null) },
        title = { Text("Música · ${model.installedVersion}") },
        text = {
            Column {
                Text(model.status)
                if (model.busy) LinearProgressIndicator(Modifier.padding(top = 16.dp).fillMaxWidth())
            }
        },
        confirmButton = {
            if (!model.busy) {
                when {
                    model.ready -> Button(onClick = { model.install(context) }) { Text("Instalar") }
                    model.release != null -> Button(onClick = model::download) { Text("Baixar") }
                    else -> TextButton(onClick = model::check) { Text("Verificar de novo") }
                }
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(if (model.busy) "Cancelar" else "Fechar") } })
}
