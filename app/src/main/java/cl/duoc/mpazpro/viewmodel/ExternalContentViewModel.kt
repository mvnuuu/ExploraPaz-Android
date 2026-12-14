package cl.duoc.mpazpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.model.ExternalArticleDto
import cl.duoc.mpazpro.model.UiState
import cl.duoc.mpazpro.repository.ExternalContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel dedicado exclusivamente a la API externa (IE 3.1.4).
 * Separado de MPAZViewModel para no mezclarse con el microservicio propio ni con DataStore.
 */
class ExternalContentViewModel(
    private val repository: ExternalContentRepository = ExternalContentRepository()
) : ViewModel() {

    // Temas sugeridos, relacionados con las 4 asignaturas de 2.º básico.
    val suggestedTopics = listOf("Fotosíntesis", "Suma", "Cuento", "Chile")

    private val _ui = MutableStateFlow<UiState<ExternalArticleDto>>(UiState.Inicial)
    val ui = _ui.asStateFlow()

    /** Último tema consultado, para el botón "Reintentar". */
    var lastTopic = ""
        private set

    fun loadTopic(topic: String) {
        if (topic.isBlank()) {
            _ui.value = UiState.Error("Escribe o elige un tema")
            return
        }
        lastTopic = topic
        _ui.value = UiState.Cargando
        viewModelScope.launch {
            repository.fetchEducationalTopic(topic)
                .onSuccess { _ui.value = UiState.Exito(it) }
                .onFailure {
                    _ui.value = UiState.Error("No se pudo obtener el contenido. Revisa tu conexión a internet.")
                }
        }
    }

    /** Reintenta el último tema consultado (botón "Reintentar"). */
    fun retry() = loadTopic(lastTopic)
}
