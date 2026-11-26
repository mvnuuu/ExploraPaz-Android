package cl.duoc.mpazpro.data.model

/**
 * Modelo para el consumo de la API externa (IE 3.1.4).
 * TODO(Integrante B): Ajustar los campos según la API externa elegida
 * (ej. Wikipedia REST API: title, description, extract; o JSONPlaceholder: userId, id, title, body).
 */
data class ExternalArticleDto(
    val title: String = "",
    val description: String = "",
    val extract: String = ""
)
