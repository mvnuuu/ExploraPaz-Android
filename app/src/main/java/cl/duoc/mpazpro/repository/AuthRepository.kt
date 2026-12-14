package cl.duoc.mpazpro.repository

import cl.duoc.mpazpro.data.model.*
import cl.duoc.mpazpro.data.remote.AuthApiService
import cl.duoc.mpazpro.data.remote.RetrofitInstance
import cl.duoc.mpazpro.model.Rol
import cl.duoc.mpazpro.model.Usuario

/**
 * Repositorio remoto de usuarios (ALMACENAMIENTO EXTERNO: base de datos del microservicio).
 * Devuelve Result<T> para que un error de red no cierre la app.
 */
class AuthRepository(
    private val api: AuthApiService = RetrofitInstance.authApi
) {
    suspend fun login(email: String, password: String): Result<Usuario> = runCatching {
        api.login(LoginRequest(email.trim(), password)).toDomain()
    }

    suspend fun register(
        nombre: String, email: String, password: String, rol: Rol, respuesta: String
    ): Result<Usuario> = runCatching {
        api.register(RegisterRequest(nombre.trim(), email.trim(), password, rol.name, respuesta.trim().lowercase()))
            .toDomain()
    }

    suspend fun recover(email: String, respuesta: String, nuevaPassword: String): Result<Usuario> = runCatching {
        api.recover(RecoverRequest(email.trim(), respuesta.trim().lowercase(), nuevaPassword)).toDomain()
    }

    suspend fun updateProfile(id: Int, nombre: String, email: String, password: String): Result<Usuario> =
        runCatching {
            api.updateProfile(id, UpdateProfileRequest(nombre.trim(), email.trim(), password)).toDomain()
        }

    // ---- CRUD del Administrador ----
    suspend fun listUsers(): Result<List<Usuario>> = runCatching { api.listUsers().map { it.toDomain() } }

    suspend fun createUser(nombre: String, email: String, password: String, rol: Rol, respuesta: String): Result<Usuario> =
        runCatching {
            api.createUser(RegisterRequest(nombre.trim(), email.trim(), password, rol.name, respuesta.trim().lowercase()))
                .toDomain()
        }

    suspend fun updateUser(id: Int, nombre: String, email: String, password: String, rol: Rol): Result<Usuario> =
        runCatching {
            api.updateProfile(id, UpdateProfileRequest(nombre.trim(), email.trim(), password, rol.name)).toDomain()
        }

    suspend fun deleteUser(id: Int): Result<Unit> = runCatching { api.deleteUser(id) }
}
