package cl.duoc.mpazpro.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.model.Usuario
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

/** Panel del Administrador. La gestión de usuarios (CRUD) la implementa Yerickson (tarea 4). */
@Composable
fun AdminScreen() {
    Page {
        Heading("Administración", "Gestión de cuentas y roles de usuario")
        Text("Aquí el administrador podrá crear, editar y eliminar cuentas.")
    }
}
