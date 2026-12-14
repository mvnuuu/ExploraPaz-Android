package cl.duoc.mpazpro.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Singleton de configuración Retrofit (Guía 14).
 * Mantiene instancias separadas para el microservicio propio y la API externa.
 */
object RetrofitInstance {

    // 10.0.2.2 apunta al localhost del equipo anfitrión desde el emulador Android.
    private const val BACKEND_BASE_URL = "http://10.0.2.2:8080/"

    // Un solo cliente para el microservicio propio, compartido por sus dos interfaces.
    private val backendRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BACKEND_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val backendApi: BackendApiService by lazy { backendRetrofit.create(BackendApiService::class.java) }

    // Usuarios: inicio de sesión, registro, recuperación y perfil.
    val authApi: AuthApiService by lazy { backendRetrofit.create(AuthApiService::class.java) }

    // API pública externa (sin clave): resúmenes de Wikipedia en español.
    private const val EXTERNAL_BASE_URL = "https://es.wikipedia.org/api/rest_v1/"

    // Cliente separado: no comparte baseUrl ni modelos con el microservicio propio.
    val externalApi: ExternalApiService by lazy {
        Retrofit.Builder()
            .baseUrl(EXTERNAL_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExternalApiService::class.java)
    }
}
