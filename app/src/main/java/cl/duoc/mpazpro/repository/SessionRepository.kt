package cl.duoc.mpazpro.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.mpazpro.model.Rol
import cl.duoc.mpazpro.model.Usuario
import kotlinx.coroutines.flow.first

private val Context.sessionDataStore by preferencesDataStore(name = "sesion")

/**
 * ALMACENAMIENTO LOCAL de la sesión (DataStore Preferences, Guía 12).
 * Solo guarda datos del propio dispositivo: quién inició sesión y si pidió "Recordarme".
 * La contraseña NUNCA se guarda aquí; las cuentas viven en la base de datos del microservicio.
 */
class SessionRepository(private val context: Context) {
    private val idKey = intPreferencesKey("usuario_id")
    private val nombreKey = stringPreferencesKey("usuario_nombre")
    private val emailKey = stringPreferencesKey("usuario_email")
    private val rolKey = stringPreferencesKey("usuario_rol")
    private val recordarKey = booleanPreferencesKey("recordarme")

    suspend fun guardar(usuario: Usuario, recordar: Boolean) {
        context.sessionDataStore.edit { p ->
            p[idKey] = usuario.id
            p[nombreKey] = usuario.nombre
            p[emailKey] = usuario.email
            p[rolKey] = usuario.rol.name
            p[recordarKey] = recordar
        }
    }

    /** Devuelve el usuario guardado solo si marcó "Recordarme"; si no, null (debe iniciar sesión). */
    suspend fun cargarRecordado(): Usuario? {
        val p = context.sessionDataStore.data.first()
        if (p[recordarKey] != true) return null
        val id = p[idKey] ?: return null
        val rol = Rol.entries.firstOrNull { it.name == p[rolKey] } ?: return null
        return Usuario.crear(id, p[nombreKey].orEmpty(), p[emailKey].orEmpty(), rol)
    }

    suspend fun cerrar() {
        context.sessionDataStore.edit { it.clear() }
    }
}
