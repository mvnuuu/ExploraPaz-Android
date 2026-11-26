package cl.duoc.mpazpro.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import cl.duoc.mpazpro.ui.components.Heading
import cl.duoc.mpazpro.ui.components.Page
import cl.duoc.mpazpro.viewmodel.ExternalContentViewModel

/**
 * Pantalla visual para el consumo de la API externa (IE 3.1.4).
 * TODO(Integrante B): Conectar esta pantalla en AppNavigation.kt y HomeScreen.kt/StudentScreen.kt,
 * mejorar diseño Material 3 y agregar pruebas de UI en src/androidTest/.
 */
@Composable
fun ExternalExploreScreen(vm: ExternalContentViewModel) {
    val article by vm.article.collectAsState()
    Page {
        Heading("Cápsula educativa externa", "Contenido de apoyo vía API REST externa")
        Button(onClick = { vm.loadTopic("Fotosíntesis") }, modifier = Modifier.fillMaxWidth()) {
            Text("Consultar tema de ejemplo")
        }
        article?.let {
            Text(it.title)
            Text(it.description)
            Text(it.extract)
        }
    }
}
