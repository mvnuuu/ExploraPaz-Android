package cl.duoc.mpazpro.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.R
import cl.duoc.mpazpro.model.Rol
import cl.duoc.mpazpro.model.UiState
import cl.duoc.mpazpro.ui.components.*
import cl.duoc.mpazpro.viewmodel.AuthViewModel

/** Logo propio de la app, usado en las pantallas de acceso. */
@Composable
private fun Logo() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = "Logo ExploraPaz", Modifier.size(110.dp))
    }
}

@Composable
fun LoginScreen(vm: AuthViewModel, onRegister: () -> Unit, onRecover: () -> Unit) {
    val f = vm.loginForm
    val e = vm.loginErrors
    val operacion by vm.operacion.collectAsState()
    Page {
        Logo()
        Heading("ExploraPaz", "Apoyo didáctico para 2.º básico · inicia sesión con tu cuenta")
        ValidationField(f.email, "Correo", e.email, { vm.updateLogin(f.copy(email = it)) })
        ValidationField(f.password, "Contraseña", e.password, { vm.updateLogin(f.copy(password = it)) }, isPassword = true)
        Row(
            Modifier.fillMaxWidth().toggleable(value = f.recordar, onValueChange = { vm.updateLogin(f.copy(recordar = it)) }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = f.recordar, onCheckedChange = null)
            Text("Recordarme en este dispositivo")
        }
        Button(onClick = vm::login, enabled = operacion !is UiState.Cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Iniciar sesión")
        }
        OperationFeedback(operacion)
        TextButton(onClick = { vm.limpiarOperacion(); onRecover() }, Modifier.fillMaxWidth()) { Text("¿Olvidaste tu contraseña?") }
        OutlinedButton(onClick = { vm.limpiarOperacion(); onRegister() }, Modifier.fillMaxWidth()) { Text("Crear una cuenta") }
        Text("Prototipo académico: usa solo datos ficticios.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun RegisterScreen(vm: AuthViewModel) {
    val f = vm.registerForm
    val e = vm.registerErrors
    val operacion by vm.operacion.collectAsState()
    Page {
        Heading("Crear cuenta", "Completa tus datos. Todos los campos son obligatorios.")
        ValidationField(f.nombre, "Nombre", e.nombre, { vm.updateRegister(f.copy(nombre = it)) })
        ValidationField(f.email, "Correo", e.email, { vm.updateRegister(f.copy(email = it)) })
        ValidationField(f.password, "Contraseña (8+ caracteres, letra y número)", e.password,
            { vm.updateRegister(f.copy(password = it)) }, isPassword = true)
        ValidationField(f.confirmacion, "Repite la contraseña", e.confirmacion,
            { vm.updateRegister(f.copy(confirmacion = it)) }, isPassword = true)
        Text("Rol", style = MaterialTheme.typography.titleMedium)
        // El Administrador no aparece: esas cuentas las crea otro administrador.
        listOf(Rol.ESTUDIANTE, Rol.DOCENTE, Rol.UTP).forEach { rol ->
            // Toda la fila es seleccionable (más fácil de tocar), no solo el círculo.
            Row(
                Modifier.fillMaxWidth().selectable(selected = f.rol == rol, onClick = { vm.updateRegister(f.copy(rol = rol)) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = f.rol == rol, onClick = null)
                Text(rol.label)
            }
        }
        if (e.rol.isNotEmpty()) Text(e.rol, color = MaterialTheme.colorScheme.error)
        ValidationField(f.respuesta, "Pregunta de seguridad: ¿nombre de tu primera mascota?", e.respuesta,
            { vm.updateRegister(f.copy(respuesta = it)) })
        Button(onClick = vm::register, enabled = operacion !is UiState.Cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Registrarme")
        }
        OperationFeedback(operacion)
    }
}

@Composable
fun RecoverScreen(vm: AuthViewModel, onBackToLogin: () -> Unit) {
    val f = vm.recoverForm
    val e = vm.recoverErrors
    val operacion by vm.operacion.collectAsState()
    Page {
        Heading("Recuperar contraseña", "Responde tu pregunta de seguridad y elige una contraseña nueva.")
        ValidationField(f.email, "Correo de tu cuenta", e.email, { vm.updateRecover(f.copy(email = it)) })
        ValidationField(f.respuesta, "¿Nombre de tu primera mascota?", e.respuesta, { vm.updateRecover(f.copy(respuesta = it)) })
        ValidationField(f.nuevaPassword, "Nueva contraseña", e.password,
            { vm.updateRecover(f.copy(nuevaPassword = it)) }, isPassword = true)
        ValidationField(f.confirmacion, "Repite la nueva contraseña", e.confirmacion,
            { vm.updateRecover(f.copy(confirmacion = it)) }, isPassword = true)
        Button(onClick = vm::recover, enabled = operacion !is UiState.Cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Cambiar contraseña")
        }
        OperationFeedback(operacion)
        if (operacion is UiState.Exito) {
            Button(onClick = { vm.limpiarOperacion(); onBackToLogin() }, Modifier.fillMaxWidth()) { Text("Ir a iniciar sesión") }
        }
    }
}

@Composable
fun ProfileScreen(vm: AuthViewModel) {
    val usuario by vm.usuario.collectAsState()
    val operacion by vm.operacion.collectAsState()
    LaunchedEffect(Unit) { vm.beginProfile() }
    val f = vm.profileForm
    val e = vm.profileErrors
    Page {
        Heading("Mi perfil", "Rol: ${usuario?.rol?.label.orEmpty()} · el rol solo lo cambia un administrador")
        ValidationField(f.nombre, "Nombre", e.nombre, { vm.updateProfile(f.copy(nombre = it)) })
        ValidationField(f.email, "Correo", e.email, { vm.updateProfile(f.copy(email = it)) })
        Text("Cambiar contraseña (opcional)", style = MaterialTheme.typography.titleMedium)
        ValidationField(f.nuevaPassword, "Nueva contraseña", e.password,
            { vm.updateProfile(f.copy(nuevaPassword = it)) }, isPassword = true)
        ValidationField(f.confirmacion, "Repite la nueva contraseña", e.confirmacion,
            { vm.updateProfile(f.copy(confirmacion = it)) }, isPassword = true)
        Button(onClick = vm::saveProfile, enabled = operacion !is UiState.Cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Guardar cambios")
        }
        OperationFeedback(operacion)
    }
}
