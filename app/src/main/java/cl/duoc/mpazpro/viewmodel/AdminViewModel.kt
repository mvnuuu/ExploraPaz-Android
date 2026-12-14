package cl.duoc.mpazpro.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.validation.AuthValidator
import cl.duoc.mpazpro.model.AdminUserForm
import cl.duoc.mpazpro.model.AuthErrors
import cl.duoc.mpazpro.model.UiState
import cl.duoc.mpazpro.model.Usuario
import cl.duoc.mpazpro.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Panel del Administrador: CRUD de cuentas contra el microservicio (GET/POST/PUT/DELETE /api/users). */
class AdminViewModel(private val repo: AuthRepository = AuthRepository()) : ViewModel() {

    private val _usuarios = MutableStateFlow<UiState<List<Usuario>>>(UiState.Inicial)
    val usuarios: StateFlow<UiState<List<Usuario>>> = _usuarios.asStateFlow()

    private val _operacion = MutableStateFlow<UiState<String>>(UiState.Inicial)
    val operacion: StateFlow<UiState<String>> = _operacion.asStateFlow()

    var form by mutableStateOf(AdminUserForm())
        private set
    var errors by mutableStateOf(AuthErrors())
        private set
    private var intentoGuardar = false

    init { cargar() }

    fun cargar() {
        _usuarios.value = UiState.Cargando
        viewModelScope.launch {
            _usuarios.value = repo.listUsers().fold(
                onSuccess = { UiState.Exito(it) },
                onFailure = { UiState.Error(AuthViewModel.mensajeDeError(it)) }
            )
        }
    }

    fun nuevo() {
        form = AdminUserForm(); errors = AuthErrors(); intentoGuardar = false
        _operacion.value = UiState.Inicial
    }

    fun editar(usuario: Usuario) {
        form = AdminUserForm(usuario.id, usuario.nombre, usuario.email, "", usuario.rol)
        errors = AuthErrors(); intentoGuardar = false
        _operacion.value = UiState.Inicial
    }

    fun updateForm(nuevo: AdminUserForm) {
        form = nuevo
        if (intentoGuardar) errors = AuthValidator.validateAdminUser(nuevo)
    }

    fun guardar() {
        intentoGuardar = true
        errors = AuthValidator.validateAdminUser(form)
        val rol = form.rol
        if (!errors.isValid || rol == null) return
        val f = form
        _operacion.value = UiState.Cargando
        viewModelScope.launch {
            val resultado = if (f.id == null) repo.createUser(f.nombre, f.email, f.password, rol, f.respuesta)
            else repo.updateUser(f.id, f.nombre, f.email, f.password, rol)
            resultado.fold(
                onSuccess = {
                    _operacion.value = UiState.Exito(if (f.id == null) "Cuenta creada" else "Cuenta actualizada")
                    form = AdminUserForm(); intentoGuardar = false
                    cargar()
                },
                onFailure = { _operacion.value = UiState.Error(AuthViewModel.mensajeDeError(it)) }
            )
        }
    }

    fun eliminar(usuario: Usuario) {
        _operacion.value = UiState.Cargando
        viewModelScope.launch {
            repo.deleteUser(usuario.id).fold(
                onSuccess = { _operacion.value = UiState.Exito("Cuenta de ${usuario.nombre} eliminada"); cargar() },
                onFailure = { _operacion.value = UiState.Error(AuthViewModel.mensajeDeError(it)) }
            )
        }
    }
}
