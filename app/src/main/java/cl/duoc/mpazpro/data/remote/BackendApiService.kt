package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.model.*
import retrofit2.http.*

/**
 * Interfaz Retrofit para los endpoints del microservicio propio en Spring Boot.
 * Integrante A: CRUD de unidades, asignaciones, progreso y observaciones.
 */
interface BackendApiService {

    @GET("api/units")
    suspend fun getUnits(): List<UnitDto>

    @POST("api/units")
    suspend fun createUnit(@Body unit: UnitDto): UnitDto

    @PUT("api/units/{id}")
    suspend fun updateUnit(@Path("id") id: Int, @Body unit: UnitDto): UnitDto

    @PATCH("api/units/{id}/status")
    suspend fun updateUnitStatus(@Path("id") id: Int, @Body body: StatusPatchRequest): UnitDto

    @DELETE("api/units/{id}")
    suspend fun deleteUnit(@Path("id") id: Int)

    @GET("api/assignments")
    suspend fun getAssignments(): List<AssignmentDto>

    @PUT("api/assignments/{unitId}")
    suspend fun upsertAssignment(@Path("unitId") unitId: Int, @Body assignment: AssignmentDto): AssignmentDto

    @GET("api/progress")
    suspend fun getProgress(): List<ProgressDto>

    @POST("api/progress/{unitId}/read")
    suspend fun markRead(@Path("unitId") unitId: Int): ProgressDto

    @POST("api/progress/{unitId}/attempt")
    suspend fun recordAttempt(@Path("unitId") unitId: Int, @Body body: AttemptRequest): ProgressDto

    @GET("api/notes")
    suspend fun getNotes(): List<TeacherNoteDto>

    @PUT("api/notes/{unitId}")
    suspend fun saveNote(@Path("unitId") unitId: Int, @Body body: NoteRequest): TeacherNoteDto
}
