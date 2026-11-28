package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.model.ExternalArticleDto
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path

/**
 * Interfaz Retrofit para la API externa de Wikipedia (IE 3.1.4).
 * Es independiente de BackendApiService y de los datos locales de DataStore.
 */
interface ExternalApiService {
    // Wikipedia rechaza (HTTP 403) peticiones sin un User-Agent que identifique la app.
    @Headers("User-Agent: ExploraPaz-Android/1.0 (proyecto academico DSY1105)")
    @GET("page/summary/{topic}")
    suspend fun getEducationalSummary(@Path("topic") topic: String): ExternalArticleDto
}
