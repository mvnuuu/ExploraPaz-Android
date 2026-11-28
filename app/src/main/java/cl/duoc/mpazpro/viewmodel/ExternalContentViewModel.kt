package cl.duoc.mpazpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.model.ExternalArticleDto
import cl.duoc.mpazpro.repository.ExternalContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado de la pantalla de API externa: cargando, error o artículo recibido. */
data class ExternalUiState(
    val loading: Boolean = false,
    val article: ExternalArticleDto? = null,
    val error: String = "",
    val lastTopic: String = ""
)

/**
 * ViewModel dedicado exclusivamente a la API externa (IE 3.1.4).
 * Separado de MPAZViewModel para no mezclarse con el microservicio propio ni con DataStore.
 */
class ExternalContentViewModel(
    private val repository: ExternalContentRepository = ExternalContentRepository()
) : ViewModel() {

    // Temas sugeridos, relacionados con las 4 asignaturas de 2.º básico.
    val suggestedTopics = listOf("Fotosíntesis", "Suma", "Cuento", "Chile")

    private val _ui = MutableStateFlow(ExternalUiState())
    val ui = _ui.asStateFlow()

    fun loadTopic(topic: String) {
        if (topic.isBlank()) {
            _ui.value = _ui.value.copy(error = "Escribe o elige un tema")
            return
        }
        _ui.value = ExternalUiState(loading = true, lastTopic = topic)
        viewModelScope.launch {
            repository.fetchEducationalTopic(topic)
                .onSuccess { _ui.value = ExternalUiState(article = it, lastTopic = topic) }
                .onFailure {
                    _ui.value = ExternalUiState(
                        error = "No se pudo obtener el contenido. Revisa tu conexión a internet.",
                        lastTopic = topic
                    )
                }
        }
    }

    /** Reintenta el último tema consultado (botón "Reintentar"). */
    fun retry() = loadTopic(_ui.value.lastTopic)
}
