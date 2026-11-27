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
        coEvery { backendRepo.fetchProgress() } returns Result.success(emptyList())
        coEvery { backendRepo.deleteUnit(any()) } returns Result.success(Unit)
        coEvery { backendRepo.markRead(any()) } returns Result.success(Progress(1, true, 0, 0, -1, 0L))
        coEvery { backendRepo.recordAttempt(any(), any(), any()) } returns Result.success(Progress(1, true, 1, 1, 1, 1L))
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

    "syncWithBackend exitoso aplica unidades, asignaciones, progreso y notas del servidor" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val progress = listOf(Progress(1, true, 1, 1, 1, 10L))
            coEvery { backendRepo.fetchAssignments() } returns Result.success(listOf(Assignment(1, 3, true, "", "")))
            coEvery { backendRepo.fetchProgress() } returns Result.success(progress)
            coEvery { backendRepo.fetchNotes() } returns Result.success(mapOf(1 to "Buen avance lector"))
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle() // el init ya sincroniza

            vm.backendStatus shouldBe "Conectado al microservicio (4 unidades)"
            coVerify { localRepo.applyBackendUnits(DemoContent.units) }
            coVerify { localRepo.assign(1, 3, "", "") }
            coVerify { localRepo.applyBackendProgress(progress) }
            coVerify { localRepo.saveTeacherNote(1, "Buen avance lector") }
        }
    }

    "saveUnit con servidor caído guarda localmente y lo informa" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            coEvery { backendRepo.saveUnit(any(), any()) } returns Result.failure(RuntimeException("Sin red"))
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.beginEdit(DemoContent.units.first())
            vm.saveUnit { }
            advanceUntilIdle()

            vm.backendStatus shouldBe "Servidor no disponible: unidad guardada solo en este dispositivo"
            coVerify { localRepo.saveUnit(match { it.id == 1 && it.status == UnitStatus.BORRADOR }) }
        }
    }

    "saveUnit no guarda si el formulario es inválido y revalida al escribir" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.beginNew()
            vm.saveUnit { }
            vm.errors.isValid.shouldBeFalse()
            vm.updateForm(vm.form.copy(title = "Título largo"))
            vm.errors.title shouldBe ""
            advanceUntilIdle()
            coVerify(exactly = 0) { backendRepo.saveUnit(any(), any()) }
        }
    }

    "deleteUnit elimina en servidor solo unidades creadas, no las de demostración" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.deleteUnit(DemoContent.units.first())
            advanceUntilIdle()
            coVerify(exactly = 0) { backendRepo.deleteUnit(1) }

            val created = DemoContent.units.first().copy(id = 9)
            vm.deleteUnit(created)
            advanceUntilIdle()
            coVerify(exactly = 1) { localRepo.deleteUnit(9) }
            coVerify(exactly = 1) { backendRepo.deleteUnit(9) }
            vm.backendStatus shouldBe "Conectado al microservicio (4 unidades)"

            coEvery { backendRepo.deleteUnit(10) } returns Result.failure(RuntimeException("caído"))
            vm.deleteUnit(created.copy(id = 10))
            advanceUntilIdle()
            vm.backendStatus shouldBe "Servidor no disponible: eliminada solo en este dispositivo"
        }
    }

    "publish, disable y regresar a borrador siguen el flujo UTP" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            coEvery { backendRepo.changeStatus(any(), any()) } returns Result.failure(RuntimeException("caído"))
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()
            val unit = DemoContent.units.first()

            vm.publish(unit.copy(status = UnitStatus.AUTORIZADO))
            vm.disable(unit.copy(status = UnitStatus.PUBLICADO))
            vm.authorizeDisabled(unit.copy(status = UnitStatus.DESHABILITADO))
            vm.authorizeDisabled(unit.copy(status = UnitStatus.BORRADOR)) // no aplica
            advanceUntilIdle()

            coVerify(exactly = 1) { localRepo.changeStatus(1, UnitStatus.PUBLICADO) }
            coVerify(exactly = 1) { localRepo.changeStatus(1, UnitStatus.DESHABILITADO) }
            coVerify(exactly = 1) { localRepo.changeStatus(1, UnitStatus.BORRADOR) }
            vm.backendStatus shouldBe "Servidor no disponible: estado cambiado solo en este dispositivo"
        }
    }

    "assign rechaza unidades no publicadas y fechas inválidas" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.assign(DemoContent.units.first()) { }
            vm.assignmentError shouldBe "La unidad debe estar publicada"

            val published = DemoContent.units.first().copy(status = UnitStatus.PUBLICADO)
            vm.updateLimit("2")
            vm.updateStartDate("2026-12-10")
            vm.updateEndDate("2026-12-01")
            vm.assign(published) { }
            vm.dateError shouldBe "La fecha inicial debe ser anterior a la final"

            coEvery { backendRepo.saveAssignment(any()) } returns Result.failure(RuntimeException("caído"))
            vm.updateDates("", "")
            vm.assign(published) { }
            advanceUntilIdle()
            vm.backendStatus shouldBe "Servidor no disponible: asignación guardada solo en este dispositivo"
        }
    }

    "saveNote valida largo mínimo y guarda en servidor" {
        runTest {
            val (localRepo, backendRepo) = buildMocks()
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.beginNote("")
            var saved = false
            vm.saveNote(1) { saved = true }
            vm.noteError shouldBe "La observación debe tener 10 caracteres o más"
            vm.updateNote("Lee con fluidez")
            vm.noteError shouldBe ""
            vm.saveNote(1) { saved = true }
            advanceUntilIdle()

            saved.shouldBeTrue()
            coVerify(exactly = 1) { backendRepo.saveNote(1, "Lee con fluidez") }
            vm.backendStatus shouldBe "Conectado al microservicio (4 unidades)"

            coEvery { backendRepo.saveNote(any(), any()) } returns Result.failure(RuntimeException("caído"))
            vm.saveNote(1) { }
            advanceUntilIdle()
            vm.backendStatus shouldBe "Servidor no disponible: observación guardada solo en este dispositivo"
        }
    }

    "canStudentOpen, markRead y canAttempt respetan publicación, fechas e intentos" {
        runTest {
            val published = DemoContent.units.first().copy(status = UnitStatus.PUBLICADO)
            val draft = DemoContent.units[1]
            val expired = DemoContent.units[2].copy(status = UnitStatus.PUBLICADO)
            val state = AppState(
                loaded = true,
                units = listOf(published, draft, expired),
                assignments = listOf(
                    Assignment(published.id, 1, true),
                    Assignment(draft.id, 2, true),
                    Assignment(expired.id, 2, true, "2020-01-01", "2020-01-31")
                ),
                progress = listOf(Progress(published.id, true, 1, 0, 0, 5L))
            )
            val (localRepo, backendRepo) = buildMocks(state)
            coEvery { backendRepo.fetchUnits() } returns Result.success(emptyList())
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.canStudentOpen(published.id).shouldBeTrue()
            vm.canStudentOpen(draft.id).shouldBeFalse()
            vm.canStudentOpen(expired.id).shouldBeFalse()
            vm.canStudentOpen(99).shouldBeFalse()
            vm.canAttempt(published.id).shouldBeFalse() // ya usó su único intento

            vm.markRead(published.id)
            vm.markRead(draft.id) // no permitido
            advanceUntilIdle()
            coVerify(exactly = 1) { backendRepo.markRead(published.id) }
            coVerify(exactly = 0) { backendRepo.markRead(draft.id) }

            vm.submit(published.id, -1) { }
            vm.quizError shouldBe "Debes seleccionar una alternativa"
            vm.submit(published.id, 1) { }
            vm.quizError shouldBe "Prueba no disponible o intentos agotados"
            vm.clearQuizError()
            vm.quizError shouldBe ""
            vm.clearSavedFeedback()
            vm.lastSavedTitle shouldBe ""
        }
    }

    "submit informa intentos agotados si el repositorio local lo rechaza" {
        runTest {
            val published = DemoContent.units.first().copy(status = UnitStatus.PUBLICADO)
            val state = AppState(
                loaded = true, units = listOf(published),
                assignments = listOf(Assignment(published.id, 2, true)),
                progress = listOf(Progress(published.id, true, 0, 0, -1, 0L))
            )
            val (localRepo, backendRepo) = buildMocks(state)
            coEvery { backendRepo.fetchUnits() } returns Result.success(emptyList())
            coEvery { localRepo.recordAttempt(any(), any(), any()) } returns false
            val vm = MPAZViewModel(localRepo, backendRepo)
            advanceUntilIdle()

            vm.submit(published.id, 0) { }
            advanceUntilIdle()
            vm.quizError shouldBe "Ya no tienes intentos disponibles"
            coVerify(exactly = 0) { backendRepo.recordAttempt(any(), any(), any()) }
        }
    }
})
