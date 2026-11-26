package cl.duoc.mpazpro.data.validation

import cl.duoc.mpazpro.model.UnitErrors
import cl.duoc.mpazpro.model.UnitForm
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Reglas de validación de negocio extraídas del ViewModel para separación de responsabilidades
 * y cobertura de pruebas unitarias.
 */
object UnitValidator {

    fun validateUnit(form: UnitForm): UnitErrors {
        val alternatives = listOf(form.choice1, form.choice2, form.choice3, form.choice4).map { it.trim() }
        return UnitErrors(
            title = if (form.title.trim().length < 4) "Escribe un título de 4 caracteres o más" else "",
            code = if (form.objectiveCode.isBlank()) "Ingresa el código del OA" else "",
            objective = if (form.objective.isBlank()) "Describe el objetivo de aprendizaje" else "",
            explanation = if (form.explanation.isBlank()) "Agrega una explicación" else "",
            example = if (form.example.isBlank()) "Agrega un ejemplo guiado" else "",
            question = if (form.question.isBlank()) "Ingresa una pregunta" else "",
            choices = when {
                alternatives.any { it.isBlank() } -> "Completa las cuatro alternativas"
                alternatives.distinct().size != 4 -> "Las alternativas deben ser diferentes"
                else -> ""
            }
        )
    }

    fun validateNote(text: String): String =
        if (text.trim().length < 10) "La observación debe tener 10 caracteres o más" else ""

    fun isValidDate(text: String): Boolean {
        if (!text.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) return false
        return try {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            formatter.isLenient = false
            formatter.parse(text) != null
        } catch (_: Exception) {
            false
        }
    }

    fun validateDateRange(startDate: String, endDate: String): String = when {
        startDate.isBlank() && endDate.isBlank() -> ""
        !isValidDate(startDate) || !isValidDate(endDate) -> "Completa ambas fechas válidas AAAA-MM-DD"
        startDate > endDate -> "La fecha inicial debe ser anterior a la final"
        else -> ""
    }
}
