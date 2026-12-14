package cl.duoc.mpazpro.data.validation

import cl.duoc.mpazpro.model.*

/**
 * Reglas de validación de los formularios de cuenta, separadas de la UI
 * (la pantalla solo muestra el mensaje; aquí se decide si el dato es válido).
 */
object AuthValidator {

    private val emailRegex = Regex("""^[\w.+-]+@[\w-]+(\.[\w-]+)+$""")
    private val nombreRegex = Regex("""^[A-Za-zÁÉÍÓÚáéíóúÑñÜü ]+$""")

    fun email(text: String): String = when {
        text.isBlank() -> "Ingresa tu correo"
        !emailRegex.matches(text.trim()) -> "Correo no válido (ej. nombre@colegio.cl)"
        else -> ""
    }

    fun nombre(text: String): String = when {
        text.trim().length < 3 -> "El nombre debe tener 3 letras o más"
        !nombreRegex.matches(text.trim()) -> "El nombre solo puede tener letras y espacios"
        else -> ""
    }

    /** Mínimo 8 caracteres, con al menos una letra y un número. */
    fun password(text: String): String = when {
        text.length < 8 -> "La contraseña debe tener 8 caracteres o más"
        text.none { it.isLetter() } || text.none { it.isDigit() } -> "Usa al menos una letra y un número"
        else -> ""
    }

    fun confirmacion(password: String, confirmacion: String): String =
        if (password != confirmacion) "Las contraseñas no coinciden" else ""

    fun respuesta(text: String): String =
        if (text.trim().length < 3) "La respuesta debe tener 3 caracteres o más" else ""

    fun validateLogin(form: LoginForm) = AuthErrors(
        email = email(form.email),
        password = if (form.password.isBlank()) "Ingresa tu contraseña" else ""
    )

    fun validateRegister(form: RegisterForm) = AuthErrors(
        nombre = nombre(form.nombre),
        email = email(form.email),
        password = password(form.password),
        confirmacion = confirmacion(form.password, form.confirmacion),
        rol = when (form.rol) {
            null -> "Selecciona un rol"
            // Las cuentas de Administrador solo las crea otro administrador.
            Rol.ADMINISTRADOR -> "Este rol no se puede registrar desde la app"
            else -> ""
        },
        respuesta = respuesta(form.respuesta)
    )

    fun validateRecover(form: RecoverForm) = AuthErrors(
        email = email(form.email),
        respuesta = respuesta(form.respuesta),
        password = password(form.nuevaPassword),
        confirmacion = confirmacion(form.nuevaPassword, form.confirmacion)
    )

    fun validateProfile(form: ProfileForm) = AuthErrors(
        nombre = nombre(form.nombre),
        email = email(form.email),
        // Contraseña opcional: solo se valida si el usuario escribió una nueva.
        password = if (form.nuevaPassword.isEmpty()) "" else password(form.nuevaPassword),
        confirmacion = confirmacion(form.nuevaPassword, form.confirmacion)
    )

    /** Administrador: al crear, contraseña y respuesta son obligatorias; al editar, la contraseña es opcional. */
    fun validateAdminUser(form: AdminUserForm) = AuthErrors(
        nombre = nombre(form.nombre),
        email = email(form.email),
        password = if (form.id != null && form.password.isEmpty()) "" else password(form.password),
        rol = if (form.rol == null) "Selecciona un rol" else "",
        respuesta = if (form.id != null) "" else respuesta(form.respuesta)
    )
}
