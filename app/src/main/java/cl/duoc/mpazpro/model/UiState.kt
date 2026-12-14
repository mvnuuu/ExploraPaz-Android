package cl.duoc.mpazpro.model

/**
 * Estado de una operación que tarda (llamada de red).
 * sealed class: solo existen estos 4 casos, y el `when` de la pantalla obliga a dibujarlos todos.
 */
sealed class UiState<out T> {
    object Inicial : UiState<Nothing>()
    object Cargando : UiState<Nothing>()
    data class Exito<T>(val data: T) : UiState<T>()
    data class Error(val mensaje: String) : UiState<Nothing>()
}
