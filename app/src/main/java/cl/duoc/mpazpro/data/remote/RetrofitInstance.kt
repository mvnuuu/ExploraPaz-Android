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

    val backendApi: BackendApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BACKEND_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BackendApiService::class.java)
    }

    // TODO(Integrante B): Configurar aquí el cliente Retrofit para la API externa (ej. Wikipedia REST o JSONPlaceholder)
    // sin mezclar su baseUrl ni modelos con el microservicio propio.
}
