package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.model.ExternalArticleDto
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Interfaz Retrofit para la API externa (IE 3.1.4).
 * No interfiere con BackendApiService ni con los datos locales de DataStore.
 *
 * TODO(Integrante B): Configurar la instancia Retrofit externa en RetrofitInstance.kt
 * e implementar los endpoints reales de la API pública seleccionada.
 */
interface ExternalApiService {
    @GET("page/summary/{topic}")
    suspend fun getEducationalSummary(@Path("topic") topic: String): ExternalArticleDto
}
