package cl.duoc.mpazpro.viewmodel

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.validation.UnitValidator
import cl.duoc.mpazpro.model.*
import cl.duoc.mpazpro.repository.BackendRepository
import cl.duoc.mpazpro.repository.MPAZRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel principal de MPAZ PRO.
 * Coordina persistencia local (DataStore), microservicio Spring Boot (Retrofit)
 * y reglas de validación delegadas a UnitValidator.
 */
class MPAZViewModel(
    private val repository: MPAZRepository,
    private val backend: BackendRepository = BackendRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(AppState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch { repository.state.collect { _state.value = it } }
    }

    private var attemptedSave by mutableStateOf(false)
    private var attemptedNote by mutableStateOf(false)

    var backendStatus by mutableStateOf("Modo local (pendiente sincronización)")
        private set

    var noteDraft by mutableStateOf("")
        private set
    var noteError by mutableStateOf("")
        private set
    var lastSavedTitle by mutableStateOf("")
        private set

    var form by mutableStateOf(UnitForm())
        private set
    var errors by mutableStateOf(UnitErrors())
        private set
    var assignmentLimit by mutableStateOf("2")
        private set
    var startDate by mutableStateOf("")
        private set
    var endDate by mutableStateOf("")
        private set
    var dateError by mutableStateOf("")
        private set
    var assignmentError by mutableStateOf("")
        private set
    var mediaError by mutableStateOf("")
        private set
    var quizError by mutableStateOf("")
        private set

    fun syncWithBackend() {
        backendStatus = "Sincronizando con microservicio..."
        viewModelScope.launch {
            val unitsResult = backend.fetchUnits()
            if (unitsResult.isSuccess) {
                val remoteUnits = unitsResult.getOrDefault(emptyList())
                if (remoteUnits.isNotEmpty()) {
                    repository.applyBackendUnits(remoteUnits)
                }
                backend.fetchAssignments().getOrNull()?.forEach { a ->
                    if (a.assigned) repository.assign(a.unitId, a.maxAttempts, a.startDate, a.endDate)
                }
                backend.fetchNotes().getOrNull()?.forEach { (id, note) ->
                    if (note.isNotBlank()) repository.saveTeacherNote(id, note)
                }
                backendStatus = "Conectado al microservicio (${remoteUnits.size} unidades)"
            } else {
                backendStatus = "Servidor no disponible · operando en modo local"
            }
        }
    }

    fun beginNew() { form = UnitForm(); errors = UnitErrors(); mediaError = ""; attemptedSave = false }
    fun beginEdit(unit: DidacticUnit) {
        form = UnitForm.from(unit); errors = UnitErrors(); mediaError = ""; attemptedSave = false
    }

    fun updateForm(newValue: UnitForm) {
        form = newValue
        if (attemptedSave) validateUnit()
    }

    fun updateLimit(text: String) { assignmentLimit = text; assignmentError = "" }
    fun updateDates(from: String, to: String) { startDate = from; endDate = to; dateError = "" }
    fun updateStartDate(text: String) { startDate = text; dateError = "" }
    fun updateEndDate(text: String) { endDate = text; dateError = "" }

    fun validateUnit(): Boolean {
        attemptedSave = true
        errors = UnitValidator.validateUnit(form)
        return errors.isValid
    }

    fun saveUnit(onSuccess: () -> Unit) {
        if (!validateUnit()) return
        val isNew = form.id == 0
        val newId = if (!isNew) form.id else (state.value.units.maxOfOrNull { it.id } ?: 0) + 1
        // Modificar una unidad publicada vuelve a borrador, obligando nueva autorización.
        val unit = form.copy(id = newId).toUnit(UnitStatus.BORRADOR)
        viewModelScope.launch {
            repository.saveUnit(unit)
            backend.saveUnit(unit, isNew)
                .onSuccess { backendStatus = "Unidad sincronizada con microservicio" }
                .onFailure { backendStatus = "Guardado local (servidor no disponible)" }
            lastSavedTitle = unit.title
            onSuccess()
        }
    }

    fun deleteUnit(unit: DidacticUnit) {
        if (unit.id in DemoContent.units.map { it.id }) return
        viewModelScope.launch {
            repository.deleteUnit(unit.id)
            backend.deleteUnit(unit.id)
                .onSuccess { backendStatus = "Unidad eliminada en microservicio" }
                .onFailure { backendStatus = "Eliminada localmente (servidor no disponible)" }
        }
    }

    fun clearSavedFeedback() { lastSavedTitle = "" }

    fun beginNote(existing: String) {
        noteDraft = existing
        noteError = ""
        attemptedNote = false
    }

    fun updateNote(text: String) {
        noteDraft = text
        if (attemptedNote) noteError = UnitValidator.validateNote(text)
    }

    fun saveNote(id: Int, onSuccess: () -> Unit) {
        attemptedNote = true
        noteError = UnitValidator.validateNote(noteDraft)
        if (noteError.isNotBlank()) return
        val trimmed = noteDraft.trim()
        viewModelScope.launch {
            repository.saveTeacherNote(id, trimmed)
            backend.saveNote(id, trimmed)
            onSuccess()
        }
    }

    fun authorize(unit: DidacticUnit) {
        if (unit.status != UnitStatus.BORRADOR) return
        updateStatus(unit.id, UnitStatus.AUTORIZADO)
    }

    fun publish(unit: DidacticUnit) {
        if (unit.status != UnitStatus.AUTORIZADO) return
        updateStatus(unit.id, UnitStatus.PUBLICADO)
    }

    fun authorizeDisabled(unit: DidacticUnit) {
        if (unit.status != UnitStatus.DESHABILITADO) return
        updateStatus(unit.id, UnitStatus.BORRADOR)
    }

    fun disable(unit: DidacticUnit) {
        updateStatus(unit.id, UnitStatus.DESHABILITADO)
    }

    private fun updateStatus(id: Int, status: UnitStatus) {
        viewModelScope.launch {
            repository.changeStatus(id, status)
            backend.changeStatus(id, status)
                .onSuccess { backendStatus = "Estado actualizado en microservicio" }
        }
    }

    fun assign(unit: DidacticUnit, onSuccess: () -> Unit) {
        val count = assignmentLimit.toIntOrNull()
        assignmentError = when {
            unit.status != UnitStatus.PUBLICADO -> "La unidad debe estar publicada"
            count == null || count !in 1..5 -> "Los intentos deben estar entre 1 y 5"
            else -> ""
        }
        dateError = UnitValidator.validateDateRange(startDate, endDate)
        if (assignmentError.isNotEmpty() || dateError.isNotEmpty() || count == null) return
        viewModelScope.launch {
            repository.assign(unit.id, count, startDate, endDate)
            backend.saveAssignment(Assignment(unit.id, count, true, startDate, endDate))
                .onSuccess { backendStatus = "Asignación sincronizada con microservicio" }
            onSuccess()
        }
    }

    fun canStudentOpen(id: Int): Boolean {
        val unit = state.value.units.firstOrNull { it.id == id } ?: return false
        val assignment = state.value.assignment(id) ?: return false
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        return unit.status == UnitStatus.PUBLICADO &&
            (assignment.startDate.isBlank() || today >= assignment.startDate) &&
            (assignment.endDate.isBlank() || today <= assignment.endDate)
    }

    fun markRead(id: Int) {
        if (!canStudentOpen(id)) return
        viewModelScope.launch {
            repository.markRead(id)
            backend.markRead(id)
        }
    }

    fun canAttempt(id: Int): Boolean {
        val current = state.value
        val assignment = current.assignment(id) ?: return false
        return canStudentOpen(id) && current.progress(id).read && current.progress(id).attempts < assignment.maxAttempts
    }

    fun clearQuizError() { quizError = "" }

    fun submit(id: Int, choice: Int, onSaved: () -> Unit) {
        quizError = when {
            choice !in 0..3 -> "Debes seleccionar una alternativa"
            !canAttempt(id) -> "Prueba no disponible o intentos agotados"
            else -> ""
        }
        if (quizError.isNotEmpty()) return
        val unit = state.value.units.firstOrNull { it.id == id } ?: return
        val isCorrect = choice == unit.correctChoice
        viewModelScope.launch {
            if (repository.recordAttempt(id, choice, isCorrect)) {
                backend.recordAttempt(id, choice, isCorrect)
                onSaved()
            } else {
                quizError = "Ya no tienes intentos disponibles"
            }
        }
    }

    fun setImage(uri: Uri) {
        mediaError = ""
        viewModelScope.launch {
            try { form = form.copy(imagePath = repository.importImage(uri)) }
            catch (error: Exception) { mediaError = "No se pudo importar la imagen" }
        }
    }

    companion object {
        fun factory(repository: MPAZRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MPAZViewModel(repository) as T
        }
    }
}
