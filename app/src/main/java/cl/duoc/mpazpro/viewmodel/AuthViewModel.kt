package cl.duoc.mpazpro.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.validation.AuthValidator
import cl.duoc.mpazpro.model.*
import cl.duoc.mpazpro.repository.AuthRepository
import cl.duoc.mpazpro.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/**
 * ViewModel de cuentas: inicio de sesión, registro, recuperación de contraseña y perfil.
 * La sesión se guarda localmente (SessionRepository) y las cuentas en el microservicio (AuthRepository).
 */
class AuthViewModel(
    private val session: SessionRepository,
    private val auth: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario = _usuario.asStateFlow()

    /** false mientras se revisa si hay una sesión recordada (se muestra un loader). */
    private val _sesionRevisada = MutableStateFlow(false)
    val sesionRevisada = _sesionRevisada.asStateFlow()

    /** Resultado del último envío de formulario (cargando, error o mensaje de éxito). */
    private val _operacion = MutableStateFlow<UiState<String>>(UiState.Inicial)
    val operacion = _operacion.asStateFlow()

    var loginForm by mutableStateOf(LoginForm())
        private set
    var loginErrors by mutableStateOf(AuthErrors())
        private set
    var registerForm by mutableStateOf(RegisterForm())
        private set
    var registerErrors by mutableStateOf(AuthErrors())
        private set
    var recoverForm by mutableStateOf(RecoverForm())
        private set
    var recoverErrors by mutableStateOf(AuthErrors())
        private set
    var profileForm by mutableStateOf(ProfileForm())
        private set
    var profileErrors by mutableStateOf(AuthErrors())
        private set

    // Después del primer intento de envío, se vuelve a validar mientras el usuario escribe.
    private var intentoLogin = false
    private var intentoRegistro = false
    private var intentoRecuperar = false
    private var intentoPerfil = false
    private var recordar = false

    init {
        viewModelScope.launch {
            _usuario.value = session.cargarRecordado()
            recordar = _usuario.value != null
            _sesionRevisada.value = true
        }
    }

    fun limpiarOperacion() { _operacion.value = UiState.Inicial }

    // ---------- Inicio de sesión ----------
    fun updateLogin(form: LoginForm) {
        loginForm = form
        if (intentoLogin) loginErrors = AuthValidator.validateLogin(form)
    }

    fun login() {
        intentoLogin = true
        loginErrors = AuthValidator.validateLogin(loginForm)
        if (!loginErrors.isValid) return
        ejecutar(
            accion = { auth.login(loginForm.email, loginForm.password) },
            alTerminar = { usuario ->
                recordar = loginForm.recordar
                iniciarSesion(usuario)
                loginForm = LoginForm()
                intentoLogin = false
                "Sesión iniciada"
            }
        )
    }

    // ---------- Registro ----------
    fun updateRegister(form: RegisterForm) {
        registerForm = form
        if (intentoRegistro) registerErrors = AuthValidator.validateRegister(form)
    }

    fun register() {
        intentoRegistro = true
        registerErrors = AuthValidator.validateRegister(registerForm)
        val rol = registerForm.rol
        if (!registerErrors.isValid || rol == null) return
        ejecutar(
            accion = {
                auth.register(registerForm.nombre, registerForm.email, registerForm.password, rol, registerForm.respuesta)
            },
            alTerminar = { usuario ->
                recordar = false
                iniciarSesion(usuario)
                registerForm = RegisterForm()
                intentoRegistro = false
                "Cuenta creada. ¡Bienvenido/a!"
            }
        )
    }

    // ---------- Recuperar contraseña ----------
    fun updateRecover(form: RecoverForm) {
        recoverForm = form
        if (intentoRecuperar) recoverErrors = AuthValidator.validateRecover(form)
    }

    fun recover() {
        intentoRecuperar = true
        recoverErrors = AuthValidator.validateRecover(recoverForm)
        if (!recoverErrors.isValid) return
        ejecutar(
            accion = { auth.recover(recoverForm.email, recoverForm.respuesta, recoverForm.nuevaPassword) },
            alTerminar = {
                recoverForm = RecoverForm()
                intentoRecuperar = false
                "Contraseña actualizada. Ya puedes iniciar sesión."
            }
        )
    }

    // ---------- Perfil ----------
    fun beginProfile() {
        val actual = _usuario.value ?: return
        profileForm = ProfileForm(nombre = actual.nombre, email = actual.email)
        profileErrors = AuthErrors()
        intentoPerfil = false
        limpiarOperacion()
    }

    fun updateProfile(form: ProfileForm) {
        profileForm = form
        if (intentoPerfil) profileErrors = AuthValidator.validateProfile(form)
    }

    fun saveProfile() {
        val actual = _usuario.value ?: return
        intentoPerfil = true
        profileErrors = AuthValidator.validateProfile(profileForm)
        if (!profileErrors.isValid) return
        ejecutar(
            accion = { auth.updateProfile(actual.id, profileForm.nombre, profileForm.email, profileForm.nuevaPassword) },
            alTerminar = { usuario ->
                iniciarSesion(usuario)
                profileForm = profileForm.copy(nuevaPassword = "", confirmacion = "")
                "Perfil actualizado"
            }
        )
    }

    fun logout() {
        _usuario.value = null
        recordar = false
        limpiarOperacion()
        viewModelScope.launch { session.cerrar() }
    }

    private suspend fun iniciarSesion(usuario: Usuario) {
        _usuario.value = usuario
        session.guardar(usuario, recordar)
    }

    /** Llama al servidor y traduce el resultado a UiState (cargando -> éxito o error). */
    private fun ejecutar(accion: suspend () -> Result<Usuario>, alTerminar: suspend (Usuario) -> String) {
        _operacion.value = UiState.Cargando
        viewModelScope.launch {
            accion()
                .onSuccess { _operacion.value = UiState.Exito(alTerminar(it)) }
                .onFailure { _operacion.value = UiState.Error(mensajeDeError(it)) }
        }
    }

    companion object {
        /** Mensaje claro para cada tipo de excepción (sin mostrar detalles técnicos al usuario). */
        fun mensajeDeError(error: Throwable): String = when (error) {
            is HttpException -> when (error.code()) {
                401 -> "Correo, contraseña o respuesta de seguridad incorrectos"
                404 -> "No existe una cuenta con ese correo"
                409 -> "Ese correo ya está registrado"
                400 -> "El servidor rechazó los datos enviados"
                else -> "Error del servidor (código ${error.code()})"
            }
            is IOException -> "No hay conexión con el servidor. Revisa que el microservicio esté encendido."
            else -> "Ocurrió un error inesperado. Intenta nuevamente."
        }

        fun factory(session: SessionRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(session) as T
        }
    }
}
