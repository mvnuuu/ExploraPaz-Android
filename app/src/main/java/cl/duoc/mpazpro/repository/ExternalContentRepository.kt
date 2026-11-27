package cl.duoc.mpazpro.repository

import cl.duoc.mpazpro.data.model.ExternalArticleDto
import cl.duoc.mpazpro.data.remote.ExternalApiService
import cl.duoc.mpazpro.data.remote.RetrofitInstance

/**
 * Repositorio independiente para la API externa de Wikipedia (IE 3.1.4).
 * Devuelve Result<T>: si no hay internet la app no se cae, solo informa el error.
 */
class ExternalContentRepository(
    private val api: ExternalApiService = RetrofitInstance.externalApi
) {
    suspend fun fetchEducationalTopic(topic: String): Result<ExternalArticleDto> = runCatching {
        // Wikipedia usa guiones bajos en lugar de espacios en el título de la página.
        val article = api.getEducationalSummary(topic.trim().replace(" ", "_"))
        if (article.extract.isBlank()) throw IllegalStateException("La API no devolvió contenido")
        article
    }
}
