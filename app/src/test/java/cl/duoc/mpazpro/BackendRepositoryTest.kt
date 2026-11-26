package cl.duoc.mpazpro

import cl.duoc.mpazpro.data.model.*
import cl.duoc.mpazpro.data.remote.BackendApiService
import cl.duoc.mpazpro.model.Assignment
import cl.duoc.mpazpro.model.DemoContent
import cl.duoc.mpazpro.model.UnitStatus
import cl.duoc.mpazpro.repository.BackendRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest

class BackendRepositoryTest : StringSpec({

    "fetchUnits retorna la lista de unidades mapeada desde BackendApiService" {
        val mockApi = mockk<BackendApiService>()
        val expected = DemoContent.units.take(2)
        coEvery { mockApi.getUnits() } returns expected.map { UnitDto.fromDomain(it) }

        val repo = BackendRepository(mockApi)
        runTest {
            val result = repo.fetchUnits()
            result.isSuccess.shouldBeTrue()
            result.getOrThrow().shouldContainExactly(expected)
        }
    }

    "saveUnit usa createUnit cuando isNew es true y updateUnit cuando es false" {
        val mockApi = mockk<BackendApiService>()
        val unit = DemoContent.units.first()
        val dto = UnitDto.fromDomain(unit)
        coEvery { mockApi.createUnit(dto) } returns dto
        coEvery { mockApi.updateUnit(unit.id, dto) } returns dto

        val repo = BackendRepository(mockApi)
        runTest {
            repo.saveUnit(unit, isNew = true).isSuccess.shouldBeTrue()
            repo.saveUnit(unit, isNew = false).isSuccess.shouldBeTrue()
        }

        coVerify(exactly = 1) { mockApi.createUnit(dto) }
        coVerify(exactly = 1) { mockApi.updateUnit(unit.id, dto) }
    }

    "changeStatus, deleteUnit, saveAssignment y saveNote delegan correctamente al API" {
        val mockApi = mockk<BackendApiService>()
        val unit = DemoContent.units.first().copy(status = UnitStatus.PUBLICADO)
        coEvery { mockApi.updateUnitStatus(1, StatusPatchRequest("PUBLICADO")) } returns UnitDto.fromDomain(unit)
        coEvery { mockApi.deleteUnit(5) } returns Unit
        coEvery { mockApi.upsertAssignment(1, any()) } returns AssignmentDto(1, 3, true, "", "")
        coEvery { mockApi.saveNote(1, NoteRequest("Buen avance")) } returns TeacherNoteDto(1, "Buen avance")

        val repo = BackendRepository(mockApi)
        runTest {
            repo.changeStatus(1, UnitStatus.PUBLICADO).getOrThrow().status shouldBe UnitStatus.PUBLICADO
            repo.deleteUnit(5).isSuccess.shouldBeTrue()
            repo.saveAssignment(Assignment(1, 3, true)).getOrThrow().maxAttempts shouldBe 3
            repo.saveNote(1, "Buen avance").getOrThrow() shouldBe "Buen avance"
        }
    }

    "fetchUnits encapsula errores de red en Result.failure sin lanzar excepción" {
        val mockApi = mockk<BackendApiService>()
        coEvery { mockApi.getUnits() } throws RuntimeException("Connection refused")

        val repo = BackendRepository(mockApi)
        runTest {
            val result = repo.fetchUnits()
            result.isFailure.shouldBeTrue()
        }
    }
})
