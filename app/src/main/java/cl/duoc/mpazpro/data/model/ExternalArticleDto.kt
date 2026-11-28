package cl.duoc.mpazpro.data.model

/**
 * Respuesta de la API externa de Wikipedia en español (IE 3.1.4).
 * Endpoint: GET https://es.wikipedia.org/api/rest_v1/page/summary/{tema}
 * Solo se leen los campos que la app muestra; Gson ignora el resto del JSON.
 * Estos datos NO se guardan en DataStore ni en el microservicio propio.
 */
data class ExternalArticleDto(
    val title: String = "",
    val description: String? = null,
    val extract: String = ""
)
