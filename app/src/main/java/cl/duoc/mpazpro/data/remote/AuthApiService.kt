package cl.duoc.mpazpro.data.remote

import cl.duoc.mpazpro.data.model.*
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints de usuarios del microservicio Spring Boot.
 * El contrato (cuerpos y códigos HTTP) está en docs/CONTRATO_USUARIOS.md.
 */
interface AuthApiService {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): UserDto

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): UserDto

    @POST("api/auth/recover")
    suspend fun recover(@Body body: RecoverRequest): UserDto

    @PUT("api/users/{id}")
    suspend fun updateProfile(@Path("id") id: Int, @Body body: UpdateProfileRequest): UserDto

    // ---- CRUD del Administrador ----
    @GET("api/users")
    suspend fun listUsers(): List<UserDto>

    @POST("api/users")
    suspend fun createUser(@Body body: RegisterRequest): UserDto

    @DELETE("api/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int)
}
