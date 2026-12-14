package cl.duoc.mpazpro.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.model.Rol
import cl.duoc.mpazpro.model.UiState
import cl.duoc.mpazpro.model.Usuario
import cl.duoc.mpazpro.ui.components.OperationFeedback
import cl.duoc.mpazpro.ui.components.ValidationField
import cl.duoc.mpazpro.viewmodel.AdminViewModel
import cl.duoc.mpazpro.ui.components.Heading
import cl.duoc.mpazpro.ui.components.Page

/** Inicio después de iniciar sesión: cada tipo de Usuario muestra su propio saludo y panel. */
@Composable
fun HomeScreen(usuario: Usuario, onPanel: () -> Unit, onProfile: () -> Unit, onLogout: () -> Unit) {
    Page {
        Heading(usuario.saludo(), "${usuario.rol.label} · ${usuario.email}")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mi panel de trabajo", style = MaterialTheme.typography.titleMedium)
                Text(usuario.descripcion)
                Button(onClick = onPanel, Modifier.fillMaxWidth()) { Text("Ir a mi panel") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mi cuenta", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onProfile, Modifier.fillMaxWidth()) { Text("Editar mi perfil") }
                TextButton(onClick = onLogout, Modifier.fillMaxWidth()) {
                    Text("Cerrar sesión", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Text("Prototipo académico con datos ficticios. Las cuentas se guardan en el microservicio Spring Boot.",
            style = MaterialTheme.typography.bodySmall)
    }
}

/** Panel del Administrador: listar, crear, editar (incluido el rol) y eliminar cuentas. */
@Composable
fun AdminScreen(vm: AdminViewModel, idPropio: Int) {
    val usuarios by vm.usuarios.collectAsState()
    val operacion by vm.operacion.collectAsState()
    var porEliminar by remember { mutableStateOf<Usuario?>(null) }
    val f = vm.form
    val e = vm.errors
    Page {
        Heading("Administración", "Gestión de cuentas y roles de usuario")
        Text(if (f.id == null) "Nueva cuenta" else "Editando cuenta #${f.id}", style = MaterialTheme.typography.titleMedium)
        ValidationField(f.nombre, "Nombre", e.nombre, { vm.updateForm(f.copy(nombre = it)) })
        ValidationField(f.email, "Correo", e.email, { vm.updateForm(f.copy(email = it)) })
        ValidationField(f.password, if (f.id == null) "Contraseña" else "Nueva contraseña (opcional)", e.password,
            { vm.updateForm(f.copy(password = it)) }, isPassword = true)
        if (f.id == null) {
            ValidationField(f.respuesta, "Respuesta de seguridad (mascota)", e.respuesta, { vm.updateForm(f.copy(respuesta = it)) })
        }
        Rol.entries.forEach { rol ->
            // Toda la fila es seleccionable (más fácil de tocar), no solo el círculo.
            Row(
                Modifier.fillMaxWidth().selectable(selected = f.rol == rol, onClick = { vm.updateForm(f.copy(rol = rol)) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = f.rol == rol, onClick = null)
                Text(rol.label)
            }
        }
        if (e.rol.isNotEmpty()) Text(e.rol, color = MaterialTheme.colorScheme.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = vm::guardar, enabled = operacion !is UiState.Cargando) {
                Text(if (f.id == null) "Crear cuenta" else "Guardar cambios")
            }
            if (f.id != null) OutlinedButton(onClick = vm::nuevo) { Text("Cancelar") }
        }
        OperationFeedback(operacion)

        Text("Cuentas registradas", style = MaterialTheme.typography.titleMedium)
        when (val estado = usuarios) {
            is UiState.Inicial, is UiState.Cargando -> CircularProgressIndicator()
            is UiState.Error -> {
                Text(estado.mensaje, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = vm::cargar) { Text("Reintentar") }
            }
            is UiState.Exito -> estado.data.forEach { u ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(u.nombre, style = MaterialTheme.typography.titleMedium)
                        Text("${u.rol.label} · ${u.email}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { vm.editar(u) }) { Text("Editar") }
                            // El administrador no puede borrar su propia cuenta.
                            if (u.id != idPropio) TextButton(onClick = { porEliminar = u }) {
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
    porEliminar?.let { u ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar cuenta") },
            text = { Text("¿Eliminar la cuenta de ${u.nombre}? Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = { vm.eliminar(u); porEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}
