package cl.duoc.mpazpro.repository

import cl.duoc.mpazpro.data.model.*
import cl.duoc.mpazpro.data.remote.BackendApiService
import cl.duoc.mpazpro.data.remote.RetrofitInstance
import cl.duoc.mpazpro.model.*

/**
 * Repositorio remoto para comunicarse con el microservicio Spring Boot vía Retrofit.
 * Devuelve Result<T> para que la app opere sin caídas incluso si el servidor está apagado.
 */
class BackendRepository(
    private val api: BackendApiService = RetrofitInstance.backendApi
) {
    suspend fun fetchUnits(): Result<List<DidacticUnit>> = runCatching {
        api.getUnits().map { it.toDomain() }
    }

    suspend fun saveUnit(unit: DidacticUnit, isNew: Boolean): Result<DidacticUnit> = runCatching {
        val dto = UnitDto.fromDomain(unit)
        val saved = if (isNew) api.createUnit(dto) else api.updateUnit(unit.id, dto)
        saved.toDomain()
    }

    suspend fun changeStatus(id: Int, status: UnitStatus): Result<DidacticUnit> = runCatching {
        api.updateUnitStatus(id, StatusPatchRequest(status.name)).toDomain()
    }

    suspend fun deleteUnit(id: Int): Result<Unit> = runCatching {
        api.deleteUnit(id)
    }

    suspend fun fetchAssignments(): Result<List<Assignment>> = runCatching {
        api.getAssignments().map { it.toDomain() }
    }

    suspend fun saveAssignment(assignment: Assignment): Result<Assignment> = runCatching {
        api.upsertAssignment(assignment.unitId, AssignmentDto.fromDomain(assignment)).toDomain()
    }

    suspend fun fetchProgress(): Result<List<Progress>> = runCatching {
        api.getProgress().map { it.toDomain() }
    }

    suspend fun markRead(unitId: Int): Result<Progress> = runCatching {
        api.markRead(unitId).toDomain()
    }

    suspend fun recordAttempt(unitId: Int, choice: Int, correct: Boolean): Result<Progress> = runCatching {
        api.recordAttempt(unitId, AttemptRequest(choice, correct)).toDomain()
    }

    suspend fun fetchNotes(): Result<Map<Int, String>> = runCatching {
        api.getNotes().associate { it.unitId to it.note }
    }

    suspend fun saveNote(unitId: Int, note: String): Result<String> = runCatching {
        api.saveNote(unitId, NoteRequest(note)).note
    }
}
