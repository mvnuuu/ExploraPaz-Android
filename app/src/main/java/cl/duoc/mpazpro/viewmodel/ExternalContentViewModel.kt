package cl.duoc.mpazpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.model.ExternalArticleDto
import cl.duoc.mpazpro.repository.ExternalContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel dedicado exclusivamente a la API externa (IE 3.1.4).
 * Separado de MPAZViewModel para no interferir con los microservicios propios ni DataStore.
 *
 * TODO(Integrante B): Completar manejo de estados (loading, error, retry) y pruebas unitarias.
 */
class ExternalContentViewModel(
    private val repository: ExternalContentRepository = ExternalContentRepository()
) : ViewModel() {

    private val _article = MutableStateFlow<ExternalArticleDto?>(null)
    val article = _article.asStateFlow()

    fun loadTopic(topic: String) {
        viewModelScope.launch {
            repository.fetchEducationalTopic(topic).onSuccess {
                _article.value = it
            }
        }
    }
}
