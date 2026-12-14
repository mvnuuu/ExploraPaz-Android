package cl.duoc.mpazpro.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.model.UiState
import cl.duoc.mpazpro.ui.components.Heading
import cl.duoc.mpazpro.ui.components.Page
import cl.duoc.mpazpro.viewmodel.ExternalContentViewModel

/**
 * Pantalla de apoyo con contenido de la API externa de Wikipedia (IE 3.1.4).
 * El contenido viene realmente de la red; no se mezcla con las unidades de UTP.
 */
@Composable
fun ExternalExploreScreen(vm: ExternalContentViewModel) {
    val ui by vm.ui.collectAsState()
    var topic by remember { mutableStateOf("") }
    Page {
        Heading("Explorar más", "Contenido de apoyo desde Wikipedia (API externa)")
        Text("Elige un tema:", style = MaterialTheme.typography.titleMedium)
        vm.suggestedTopics.forEach { suggested ->
            OutlinedButton(onClick = { topic = suggested; vm.loadTopic(suggested) }, Modifier.fillMaxWidth()) {
                Text(suggested)
            }
        }
        OutlinedTextField(value = topic, onValueChange = { topic = it },
            label = { Text("O escribe otro tema") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.loadTopic(topic) }, enabled = ui !is UiState.Cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Buscar")
        }
        // when sobre la sealed class: cada estado se dibuja distinto.
        when (val state = ui) {
            is UiState.Inicial -> Text("Elige un tema para comenzar.")
            is UiState.Cargando -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(); Text("Consultando Wikipedia...")
            }
            is UiState.Error -> {
                Text(state.mensaje, color = MaterialTheme.colorScheme.error)
                if (vm.lastTopic.isNotBlank()) {
                    OutlinedButton(onClick = vm::retry, Modifier.fillMaxWidth()) { Text("Reintentar") }
                }
            }
            is UiState.Exito -> Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val article = state.data
                    Text(article.title, style = MaterialTheme.typography.titleLarge)
                    article.description?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
                    Text(article.extract, style = MaterialTheme.typography.bodyLarge)
                    Text("Fuente: es.wikipedia.org (licencia CC BY-SA)", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text("Este contenido es externo y no modifica las unidades ni el progreso del estudiante.",
            style = MaterialTheme.typography.bodySmall)
    }
}
