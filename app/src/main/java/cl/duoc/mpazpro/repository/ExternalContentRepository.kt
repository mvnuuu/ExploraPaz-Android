package cl.duoc.mpazpro.repository

import cl.duoc.mpazpro.data.model.ExternalArticleDto

/**
 * Repositorio independiente para el consumo de API externa (IE 3.1.4).
 * TODO(Integrante B): Inyectar ExternalApiService y consumir los datos vía Retrofit.
 */
class ExternalContentRepository {
    suspend fun fetchEducationalTopic(topic: String): Result<ExternalArticleDto> {
        // TODO(Integrante B): Reemplazar por llamada real a RetrofitInstance.externalApi.getEducationalSummary(topic)
        return Result.success(
            ExternalArticleDto(
                title = topic,
                description = "Pendiente de conexión a API externa (Integrante B)",
                extract = "Aquí se mostrará el contenido educativo obtenido desde la API REST externa."
            )
        )
    }
}
