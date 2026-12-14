package cl.duoc.mpazpro.data.model

import cl.duoc.mpazpro.model.Rol
import cl.duoc.mpazpro.model.Usuario

/** Usuario que devuelve el microservicio (nunca incluye la contraseña). */
data class UserDto(
    val id: Int,
    val nombre: String,
    val email: String,
    val rol: String
) {
    /** Convierte el DTO en la subclase de Usuario que corresponde a su rol. */
    fun toDomain(): Usuario {
        val rolDominio = Rol.entries.firstOrNull { it.name == rol } ?: Rol.ESTUDIANTE
        return Usuario.crear(id, nombre, email, rolDominio)
    }
}

data class LoginRequest(val email: String, val password: String)

/** La respuesta de seguridad reemplaza al correo de recuperación (prototipo sin servidor de correo). */
data class RegisterRequest(
    val nombre: String,
    val email: String,
    val password: String,
    val rol: String,
    val respuestaSeguridad: String
)

data class RecoverRequest(val email: String, val respuestaSeguridad: String, val nuevaPassword: String)

/** password vacío = no se cambia la contraseña. rol null = no se cambia (solo lo envía el Administrador). */
data class UpdateProfileRequest(val nombre: String, val email: String, val password: String = "", val rol: String? = null)
