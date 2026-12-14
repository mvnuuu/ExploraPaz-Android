package cl.duoc.mpazpro.model

/** Datos que escribe el usuario en cada formulario de cuenta (estado del formulario). */
data class LoginForm(val email: String = "", val password: String = "", val recordar: Boolean = false)

data class RegisterForm(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val rol: Rol? = null,
    val respuesta: String = ""
)

data class RecoverForm(
    val email: String = "",
    val respuesta: String = "",
    val nuevaPassword: String = "",
    val confirmacion: String = ""
)

/** En el perfil la contraseña es opcional: vacía = mantener la actual. */
data class ProfileForm(
    val nombre: String = "",
    val email: String = "",
    val nuevaPassword: String = "",
    val confirmacion: String = ""
)

/** Un mensaje por campo; texto vacío = campo correcto. */
data class AuthErrors(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val rol: String = "",
    val respuesta: String = ""
) {
    val isValid get() = listOf(nombre, email, password, confirmacion, rol, respuesta).all { it.isEmpty() }
}

/** Formulario del Administrador. id null = cuenta nueva (contraseña y respuesta obligatorias). */
data class AdminUserForm(
    val id: Int? = null,
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val rol: Rol? = null,
    val respuesta: String = ""
)
