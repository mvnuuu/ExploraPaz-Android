package cl.duoc.mpazpro

import cl.duoc.mpazpro.data.validation.UnitValidator
import cl.duoc.mpazpro.model.UnitForm
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty

class UnitValidatorTest : StringSpec({

    fun validForm() = UnitForm(
        id = 1,
        title = "Suma divertida",
        objectiveCode = "DEMO-MAT-02",
        objective = "Sumar números hasta 20",
        explanation = "Juntamos dos grupos de objetos.",
        example = "3 + 2 = 5",
        question = "¿Cuánto es 4 + 5?",
        choice1 = "7",
        choice2 = "8",
        choice3 = "9",
        choice4 = "10",
        correctChoice = 2
    )

    "validateUnit retorna isValid true cuando todos los campos son correctos" {
        val errors = UnitValidator.validateUnit(validForm())
        errors.isValid.shouldBeTrue()
    }

    "validateUnit detecta título corto y campos vacíos" {
        val errors = UnitValidator.validateUnit(
            validForm().copy(title = "Ab", objectiveCode = "", objective = "", explanation = "", example = "", question = "")
        )
        errors.isValid.shouldBeFalse()
        errors.title.shouldNotBeEmpty()
        errors.code.shouldNotBeEmpty()
        errors.objective.shouldNotBeEmpty()
        errors.explanation.shouldNotBeEmpty()
        errors.example.shouldNotBeEmpty()
        errors.question.shouldNotBeEmpty()
    }

    "validateUnit detecta alternativas repetidas o incompletas" {
        val duplicated = UnitValidator.validateUnit(validForm().copy(choice2 = "7"))
        duplicated.choices shouldBe "Las alternativas deben ser diferentes"

        val blankChoice = UnitValidator.validateUnit(validForm().copy(choice4 = "  "))
        blankChoice.choices shouldBe "Completa las cuatro alternativas"
    }

    "validateNote exige al menos 10 caracteres" {
        UnitValidator.validateNote("Corto").shouldNotBeEmpty()
        UnitValidator.validateNote("Observación pedagógica válida") shouldBe ""
    }

    "isValidDate y validateDateRange validan formato AAAA-MM-DD y orden cronológico" {
        UnitValidator.isValidDate("2026-05-15").shouldBeTrue()
        UnitValidator.isValidDate("2026-02-30").shouldBeFalse()
        UnitValidator.isValidDate("15-05-2026").shouldBeFalse()

        UnitValidator.validateDateRange("", "") shouldBe ""
        UnitValidator.validateDateRange("2026-05-10", "2026-05-20") shouldBe ""
        UnitValidator.validateDateRange("2026-05-20", "2026-05-10") shouldBe "La fecha inicial debe ser anterior a la final"
        UnitValidator.validateDateRange("2026-05-10", "") shouldBe "Completa ambas fechas válidas AAAA-MM-DD"
    }
})
