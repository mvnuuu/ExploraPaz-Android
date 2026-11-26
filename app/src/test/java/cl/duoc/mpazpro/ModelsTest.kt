package cl.duoc.mpazpro

import cl.duoc.mpazpro.data.model.ProgressDto
import cl.duoc.mpazpro.data.model.UnitDto
import cl.duoc.mpazpro.model.*
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class ModelsTest : StringSpec({

    "DemoContent contiene 4 unidades iniciales con 4 alternativas cada una" {
        DemoContent.units.shouldHaveSize(4)
        DemoContent.units.all { it.choices.size == 4 } shouldBe true
    }

    "UnitForm.from y toUnit preservan los datos y aplican trim" {
        val base = DemoContent.units.first()
        val form = UnitForm.from(base).copy(title = "  Nuevo título  ")
        val converted = form.toUnit(UnitStatus.AUTORIZADO)

        converted.title shouldBe "Nuevo título"
        converted.status shouldBe UnitStatus.AUTORIZADO
        converted.choices shouldBe base.choices
    }

    "AppState.assignment y progress devuelven valores esperados" {
        val state = AppState(
            loaded = true,
            units = DemoContent.units,
            assignments = listOf(Assignment(1, 3, true), Assignment(2, 2, false)),
            progress = listOf(Progress(1, true, 1, 1, 1, 1000L))
        )

        state.assignment(1).shouldNotBeNull()
        state.assignment(2).shouldBeNull()
        state.progress(1).read shouldBe true
        state.progress(99).attempts shouldBe 0
    }

    "UnitDto y ProgressDto mapean correctamente hacia y desde dominio" {
        val domainUnit = DemoContent.units.first()
        val dto = UnitDto.fromDomain(domainUnit)
        dto.toDomain() shouldBe domainUnit

        val progressDto = ProgressDto(1, true, 2, 1, 2, 1700000000000L, "1700000000000:2;1700000001000:1")
        val progress = progressDto.toDomain()
        progress.history.shouldHaveSize(2)
        progress.history.first().choice shouldBe 2
    }
})
