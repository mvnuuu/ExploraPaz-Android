package cl.duoc.mpazpro.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.duoc.mpazpro.model.Usuario
import cl.duoc.mpazpro.ui.components.Page
import cl.duoc.mpazpro.ui.screens.*
import cl.duoc.mpazpro.viewmodel.AdminViewModel
import cl.duoc.mpazpro.viewmodel.AuthViewModel
import cl.duoc.mpazpro.viewmodel.ExternalContentViewModel
import cl.duoc.mpazpro.viewmodel.MPAZViewModel

/** Rutas que se pueden ver sin iniciar sesión. */
private val RUTAS_PUBLICAS = setOf("login", "register", "recover")

/** Rutas con NavHost/NavController, siguiendo Guías 10 y 11. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(vm: MPAZViewModel, authVm: AuthViewModel) {
    val nav = rememberNavController()
    val state by vm.state.collectAsState()
    val usuario by authVm.usuario.collectAsState()
    val sesionRevisada by authVm.sesionRevisada.collectAsState()
    val current by nav.currentBackStackEntryAsState()
    val route = current?.destination?.route.orEmpty()
    val enInicio = route == "home" || route == "login"

    // Si cambia la sesión, se mueve al usuario: login -> inicio, o cierre de sesión -> login.
    LaunchedEffect(usuario, sesionRevisada, route) {
        if (!sesionRevisada || route.isEmpty()) return@LaunchedEffect
        val publica = route.substringBefore("/") in RUTAS_PUBLICAS
        if (usuario != null && publica) nav.navigate("home") { popUpTo(0) }
        if (usuario == null && !publica) nav.navigate("login") { popUpTo(0) }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("ExploraPaz") },
            navigationIcon = {
                if (!enInicio) TextButton(onClick = { nav.popBackStack() }) { Text("Atrás") }
            }, actions = {
                if (usuario != null && route != "home") TextButton(onClick = {
                    nav.navigate("home") { popUpTo("home") { inclusive = true } }
                }) { Text("Inicio") }
            })
    }) { padding ->
        if (!sesionRevisada || !state.loaded) {
            Box(Modifier.padding(padding)) {
                Page { CircularProgressIndicator(); Text("Cargando...") }
            }
        } else {
            // Transiciones: la pantalla nueva entra deslizándose desde la derecha y al volver sale hacia la derecha.
            NavHost(navController = nav, startDestination = "login", modifier = Modifier.padding(padding),
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(300)) + fadeIn() },
                exitTransition = { fadeOut(tween(200)) },
                popEnterTransition = { fadeIn(tween(200)) },
                popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(300)) + fadeOut() }
            ) {
                composable("login") {
                    LoginScreen(authVm, onRegister = { nav.navigate("register") }, onRecover = { nav.navigate("recover") })
                }
                composable("register") { RegisterScreen(authVm) }
                composable("recover") { RecoverScreen(authVm) { nav.popBackStack() } }

                composable("home") {
                    Protegida(usuario, "home") { u ->
                        HomeScreen(u,
                            onPanel = { nav.navigate(u.rutaPanel) },
                            onProfile = { nav.navigate("profile") },
                            onLogout = authVm::logout)
                    }
                }
                composable("profile") { Protegida(usuario, "profile") { ProfileScreen(authVm) } }
                composable("admin") {
                    Protegida(usuario, "admin") { u ->
                        val adminVm: AdminViewModel = viewModel()
                        AdminScreen(adminVm, u.id)
                    }
                }
                composable("utp") {
                    Protegida(usuario, "utp") {
                        UTPScreen(state, vm,
                            onEdit = { nav.navigate("unit_editor/$it") },
                            onNew = { nav.navigate("unit_editor/new") })
                    }
                }
                composable("unit_editor/{unitId}") {
                    Protegida(usuario, "unit_editor") { UnitFormScreen(vm) { nav.popBackStack() } }
                }
                composable("teacher") {
                    Protegida(usuario, "teacher") {
                        TeacherScreen(state, vm, onReports = { nav.navigate("reports") },
                            onExplore = { nav.navigate("explore") })
                    }
                }
                composable("reports") { Protegida(usuario, "reports") { ReportScreen(state) } }
                composable("student") {
                    Protegida(usuario, "student") {
                        StudentScreen(state, onExplore = { nav.navigate("explore") }) { nav.navigate("lesson/$it") }
                    }
                }
                // API externa (IE 3.1.4): apoyo opcional para estudiante y docente.
                composable("explore") {
                    Protegida(usuario, "explore") {
                        val externalVm: ExternalContentViewModel = viewModel()
                        ExternalExploreScreen(externalVm)
                    }
                }
                composable("lesson/{unitId}") { entry ->
                    Protegida(usuario, "lesson") {
                        val id = entry.arguments?.getString("unitId")?.toIntOrNull() ?: -1
                        LessonScreen(state.units.firstOrNull { it.id == id }, state, vm) { nav.navigate("quiz/$id") }
                    }
                }
                composable("quiz/{unitId}") { entry ->
                    Protegida(usuario, "quiz") {
                        val id = entry.arguments?.getString("unitId")?.toIntOrNull() ?: -1
                        QuizScreen(state.units.firstOrNull { it.id == id }, vm) {
                            nav.navigate("result/$id") { popUpTo("quiz/{unitId}") { inclusive = true } }
                        }
                    }
                }
                composable("result/{unitId}") { entry ->
                    Protegida(usuario, "result") {
                        val id = entry.arguments?.getString("unitId")?.toIntOrNull() ?: -1
                        val unit = state.units.firstOrNull { it.id == id }
                        if (unit == null || state.assignment(id) == null || state.progress(id).lastChoice < 0) {
                            Restricted()
                        } else ResultScreen(unit, state) {
                            nav.navigate("student") { popUpTo("student") { inclusive = true } }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Control de privilegios: muestra la pantalla solo si el usuario (cualquier subclase) puede acceder.
 * Aquí se usa el polimorfismo: cada rol responde puedeAcceder() a su manera.
 */
@Composable
private fun Protegida(usuario: Usuario?, ruta: String, contenido: @Composable (Usuario) -> Unit) {
    if (usuario != null && usuario.puedeAcceder(ruta)) contenido(usuario) else Restricted()
}

@Composable
private fun Restricted() {
    Page { Text("Esta pantalla no está disponible para tu rol.") }
}
