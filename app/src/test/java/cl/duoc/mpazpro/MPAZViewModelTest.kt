package cl.duoc.mpazpro

import cl.duoc.mpazpro.model.*
import cl.duoc.mpazpro.repository.BackendRepository
import cl.duoc.mpazpro.repository.MPAZRepository
import cl.duoc.mpazpro.viewmodel.MPAZViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MPAZViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()

    beforeTest {
        Dispatchers.setMain(dispatcher)
    }

    afterTest {
        Dispatchers.resetMain()
    }

    fun buildMocks(initialState: AppState = AppState(loaded = true, units = DemoContent.units)): Pair<MPAZRepository, BackendRepository> {
        val localRepo = mockk<MPAZRepository>(relaxed = true)
        every { localRepo.state } returns MutableStateFlow(initialState)
        val backendRepo = mockk<BackendRepository>(relaxed = true)
        coEvery { backendRepo.fetchUnits() } returns Result.success(initialState.units)
        coEvery { backendRepo.fetchAssignments() } returns Result.success(emptyList())
        coEvery { backendRepo.fetchNotes() } returns Result.success(emptyMap())
        coEvery { backendRepo.saveUnit(any(), any()) } returns Result.success(DemoContent.units.first())
        coEvery { backendRepo.changeStatus(any(), any()) } returns Result.success(DemoContent.units.first())
        coEvery { backendRepo.saveAssignment(any()) } returns Result.success(Assignment(1, 2, true))
        coEvery { backendRepo.saveNote(any(), any()) } returns Result.success("Observación válida")
        return localRepo to backendRepo
    }

    "saveUnit guarda localmente y sincroniza con el backend cuando el formulario es válido" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.beginNew()
            vm.updateForm(
                UnitForm(
                    title = "Lectura inicial",
                    objectiveCode = "DEMO-LEN-05",
                    objective = "Comprender un texto",
                    explanation = "Leemos con atención",
                    example = "Ejemplo guiado",
                    question = "¿Qué leímos?",
                    choice1 = "Opción A",
                    choice2 = "Opción B",
                    choice3 = "Opción C",
                    choice4 = "Opción D",
                    correctChoice = 0
                )
            )
            var saved = false
            vm.saveUnit { saved = true }
            advanceUntilIdle()

            saved.shouldBeTrue()
            vm.lastSavedTitle shouldBe "Lectura inicial"
            coVerify(exactly = 1) { localRepo.saveUnit(any()) }
            coVerify(exactly = 1) { backendRepo.saveUnit(any(), true) }
        }
    }

    "authorize, publish y disable respetan las transiciones de estado" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            val draftUnit = DemoContent.units.first().copy(status = UnitStatus.BORRADOR)
            vm.publish(draftUnit) // No debe publicar directamente desde borrador
            advanceUntilIdle()
            coVerify(exactly = 0) { localRepo.changeStatus(draftUnit.id, UnitStatus.PUBLICADO) }

            vm.authorize(draftUnit)
            advanceUntilIdle()
            coVerify(exactly = 1) { localRepo.changeStatus(draftUnit.id, UnitStatus.AUTORIZADO) }
        }
    }

    "assign valida intentos entre 1 y 5 y estado PUBLICADO" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            val published = DemoContent.units.first().copy(status = UnitStatus.PUBLICADO)
            vm.updateLimit("9")
            var ok = false
            vm.assign(published) { ok = true }
            ok.shouldBeFalse()
            vm.assignmentError shouldBe "Los intentos deben estar entre 1 y 5"

            vm.updateLimit("3")
            vm.assign(published) { ok = true }
            advanceUntilIdle()
            ok.shouldBeTrue()
            coVerify(exactly = 1) { localRepo.assign(published.id, 3, "", "") }
        }
    }

    "submit registra intento cuando la unidad está leída y tiene intentos disponibles" {
        runTest {
            val published = DemoContent.units.first().copy(status = UnitStatus.PUBLICADO)
            val state = AppState(
                loaded = true,
                units = listOf(published),
                assignments = listOf(Assignment(published.id, 2, true)),
                progress = listOf(Progress(published.id, read = true, attempts = 0, correctCount = 0, lastChoice = -1, lastEpoch = 0L))
            )
            val (localRepo, backendRepo) = buildMocks(state)
            coEvery { localRepo.recordAttempt(published.id, 1, true) } returns true
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            var finished = false
            vm.submit(published.id, 1) { finished = true }
            advanceUntilIdle()

            finished.shouldBeTrue()
            coVerify(exactly = 1) { backendRepo.recordAttempt(published.id, 1, true) }
        }
    }

    "syncWithBackend actualiza estado a modo local si falla el servidor" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            coEvery { backendRepo.fetchUnits() } returns Result.failure(RuntimeException("Timeout"))
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.syncWithBackend()
            advanceUntilIdle()

            vm.backendStatus shouldBe "Servidor no disponible · operando en modo local"
        }
    }
})
