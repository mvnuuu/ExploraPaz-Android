package cl.duoc.mpazpro

import cl.duoc.mpazpro.data.model.*
import cl.duoc.mpazpro.data.remote.AuthApiService
import cl.duoc.mpazpro.data.validation.AuthValidator
import cl.duoc.mpazpro.model.*
import cl.duoc.mpazpro.repository.AuthRepository
import cl.duoc.mpazpro.repository.SessionRepository
import cl.duoc.mpazpro.viewmodel.AuthViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import retrofit2.HttpException
import java.io.IOException

/** Pruebas de roles (POO), validaciones, repositorio y ViewModel de cuentas. */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    beforeTest { Dispatchers.setMain(dispatcher) }
    afterTest { Dispatchers.resetMain() }

    // Se simula la excepción de Retrofit con MockK: solo importa su código HTTP.
    fun httpError(code: Int): HttpException = mockk { every { code() } returns code }

    // ---------- POO: herencia y polimorfismo ----------
    "Usuario.crear devuelve la subclase de cada rol y cada una tiene su panel" {
        Usuario.crear(1, "Ana", "a@b.cl", Rol.UTP).shouldBeInstanceOf<UsuarioUTP>().rutaPanel shouldBe "utp"
        Usuario.crear(2, "Luis", "l@b.cl", Rol.DOCENTE).shouldBeInstanceOf<Docente>().rutaPanel shouldBe "teacher"
        Usuario.crear(3, "Sofi", "s@b.cl", Rol.ESTUDIANTE).shouldBeInstanceOf<Estudiante>().rutaPanel shouldBe "student"
        Usuario.crear(4, "Root", "r@b.cl", Rol.ADMINISTRADOR).shouldBeInstanceOf<Administrador>().rutaPanel shouldBe "admin"
    }

    "puedeAcceder aplica privilegios distintos por rol (polimorfismo)" {
        val usuarios = Rol.entries.map { Usuario.crear(1, "Ana", "a@b.cl", it) }
        // Rutas comunes: todos pueden ver inicio y perfil.
        usuarios.all { it.puedeAcceder("home") && it.puedeAcceder("profile") }.shouldBeTrue()
        // Cada uno entra a su propio panel.
        usuarios.all { it.puedeAcceder(it.rutaPanel) }.shouldBeTrue()

        val estudiante = Usuario.crear(3, "Sofi", "s@b.cl", Rol.ESTUDIANTE)
        estudiante.puedeAcceder("lesson/2").shouldBeTrue()
        estudiante.puedeAcceder("reports").shouldBeFalse() // no ve informes pedagógicos
        estudiante.puedeAcceder("utp").shouldBeFalse()

        val docente = Usuario.crear(2, "Luis", "l@b.cl", Rol.DOCENTE)
        docente.puedeAcceder("reports").shouldBeTrue()
        docente.puedeAcceder("unit_editor/new").shouldBeFalse()
        Usuario.crear(4, "Root", "r@b.cl", Rol.ADMINISTRADOR).puedeAcceder("student").shouldBeFalse()
    }

    "saludo y descripcion se sobrescriben según la subclase" {
        Usuario.crear(1, "Ana", "a@b.cl", Rol.UTP).saludo() shouldBe "Hola, Ana"
        Usuario.crear(2, "Luis", "l@b.cl", Rol.DOCENTE).saludo() shouldBe "Bienvenido/a, docente Luis"
        Usuario.crear(3, "Sofi", "s@b.cl", Rol.ESTUDIANTE).saludo() shouldBe "¡Hola, Sofi! A aprender jugando"
        Rol.entries.map { Usuario.crear(1, "A", "a@b.cl", it).descripcion }.all { it.isNotBlank() }.shouldBeTrue()
    }

    "UserDto.toDomain crea el usuario y usa ESTUDIANTE si el rol es desconocido" {
        UserDto(5, "Ana", "a@b.cl", "DOCENTE").toDomain().shouldBeInstanceOf<Docente>()
        UserDto(6, "Ana", "a@b.cl", "OTRO").toDomain().rol shouldBe Rol.ESTUDIANTE
    }

    // ---------- Validaciones ----------
    "AuthValidator valida correo, nombre, contraseña y confirmación" {
        AuthValidator.email("") shouldBe "Ingresa tu correo"
        AuthValidator.email("ana@") shouldBe "Correo no válido (ej. nombre@colegio.cl)"
        AuthValidator.email("ana@colegio.cl") shouldBe ""
        AuthValidator.nombre("Al") shouldBe "El nombre debe tener 3 letras o más"
        AuthValidator.nombre("Ana99") shouldBe "El nombre solo puede tener letras y espacios"
        AuthValidator.nombre("Ana Pérez") shouldBe ""
        AuthValidator.password("abc12") shouldBe "La contraseña debe tener 8 caracteres o más"
        AuthValidator.password("solotexto") shouldBe "Usa al menos una letra y un número"
        AuthValidator.password("clave1234") shouldBe ""
        AuthValidator.confirmacion("clave1234", "otra") shouldBe "Las contraseñas no coinciden"
        AuthValidator.respuesta("ab").shouldNotBeEmpty()
    }

    "validateRegister exige rol y no permite auto-registrarse como Administrador" {
        val ok = RegisterForm("Ana Pérez", "ana@colegio.cl", "clave1234", "clave1234", Rol.DOCENTE, "Toby")
        AuthValidator.validateRegister(ok).isValid.shouldBeTrue()
        AuthValidator.validateRegister(ok.copy(rol = null)).rol shouldBe "Selecciona un rol"
        AuthValidator.validateRegister(ok.copy(rol = Rol.ADMINISTRADOR)).rol shouldBe "Este rol no se puede registrar desde la app"
    }

    "validateProfile acepta contraseña vacía y validateRecover/Login detectan errores" {
        AuthValidator.validateProfile(ProfileForm("Ana Pérez", "ana@colegio.cl")).isValid.shouldBeTrue()
        AuthValidator.validateProfile(ProfileForm("Ana Pérez", "ana@colegio.cl", "corta", "corta")).password.shouldNotBeEmpty()
        AuthValidator.validateRecover(RecoverForm("ana@colegio.cl", "Toby", "clave1234", "clave9999"))
            .confirmacion shouldBe "Las contraseñas no coinciden"
        AuthValidator.validateLogin(LoginForm("ana@colegio.cl", "")).password shouldBe "Ingresa tu contraseña"
    }

    // ---------- Repositorio remoto ----------
    "AuthRepository limpia los datos, llama al API y mapea la respuesta" {
        val api = mockk<AuthApiService>()
        val dto = UserDto(1, "Ana", "ana@colegio.cl", "UTP")
        coEvery { api.login(LoginRequest("ana@colegio.cl", "clave1234")) } returns dto
        coEvery { api.register(RegisterRequest("Ana", "ana@colegio.cl", "clave1234", "UTP", "toby")) } returns dto
        coEvery { api.recover(RecoverRequest("ana@colegio.cl", "toby", "nueva1234")) } returns dto
        coEvery { api.updateProfile(1, UpdateProfileRequest("Ana", "ana@colegio.cl", "")) } returns dto
        val repo = AuthRepository(api)
        runTest {
            repo.login(" ana@colegio.cl ", "clave1234").getOrThrow().shouldBeInstanceOf<UsuarioUTP>()
            repo.register(" Ana ", "ana@colegio.cl", "clave1234", Rol.UTP, " Toby ").isSuccess.shouldBeTrue()
            repo.recover("ana@colegio.cl", "TOBY", "nueva1234").isSuccess.shouldBeTrue()
            repo.updateProfile(1, "Ana", "ana@colegio.cl", "").isSuccess.shouldBeTrue()
        }
    }

    "AuthRepository devuelve failure cuando el servidor responde error" {
        val api = mockk<AuthApiService>()
        coEvery { api.login(any()) } throws httpError(401)
        runTest { AuthRepository(api).login("a@b.cl", "x").isFailure.shouldBeTrue() }
    }

    "mensajeDeError traduce cada excepción a un mensaje claro" {
        AuthViewModel.mensajeDeError(httpError(401)) shouldBe "Correo, contraseña o respuesta de seguridad incorrectos"
        AuthViewModel.mensajeDeError(httpError(404)) shouldBe "No existe una cuenta con ese correo"
        AuthViewModel.mensajeDeError(httpError(409)) shouldBe "Ese correo ya está registrado"
        AuthViewModel.mensajeDeError(httpError(400)) shouldBe "El servidor rechazó los datos enviados"
        AuthViewModel.mensajeDeError(httpError(500)) shouldBe "Error del servidor (código 500)"
        AuthViewModel.mensajeDeError(IOException("sin red")) shouldBe
            "No hay conexión con el servidor. Revisa que el microservicio esté encendido."
        AuthViewModel.mensajeDeError(IllegalStateException()) shouldBe "Ocurrió un error inesperado. Intenta nuevamente."
    }

    // ---------- ViewModel ----------
    fun buildVm(recordado: Usuario? = null): Triple<AuthViewModel, SessionRepository, AuthRepository> {
        val session = mockk<SessionRepository>(relaxed = true)
        coEvery { session.cargarRecordado() } returns recordado
        val repo = mockk<AuthRepository>()
        return Triple(AuthViewModel(session, repo), session, repo)
    }

    "al iniciar recupera la sesión recordada desde DataStore" {
        runTest {
            val docente = Usuario.crear(2, "Luis", "l@b.cl", Rol.DOCENTE)
            val (vm, _, _) = buildVm(docente)
            vm.sesionRevisada.value.shouldBeFalse()
            advanceUntilIdle()
            vm.sesionRevisada.value.shouldBeTrue()
            vm.usuario.value shouldBe docente
        }
    }

    "login inválido no llama al servidor y revalida al escribir" {
        runTest {
            val (vm, _, repo) = buildVm()
            advanceUntilIdle()
            vm.login()
            vm.loginErrors.email shouldBe "Ingresa tu correo"
            vm.updateLogin(vm.loginForm.copy(email = "ana@colegio.cl"))
            vm.loginErrors.email shouldBe ""
            coVerify(exactly = 0) { repo.login(any(), any()) }
        }
    }

    "login exitoso guarda la sesión con Recordarme y luego logout la cierra" {
        runTest {
            val (vm, session, repo) = buildVm()
            val utp = Usuario.crear(1, "Ana", "ana@colegio.cl", Rol.UTP)
            coEvery { repo.login("ana@colegio.cl", "clave1234") } returns Result.success(utp)
            advanceUntilIdle()

            vm.updateLogin(LoginForm("ana@colegio.cl", "clave1234", recordar = true))
            vm.login()
            vm.operacion.value shouldBe UiState.Cargando
            advanceUntilIdle()

            vm.operacion.value shouldBe UiState.Exito("Sesión iniciada")
            vm.usuario.value shouldBe utp
            coVerify { session.guardar(utp, true) }

            vm.logout()
            advanceUntilIdle()
            vm.usuario.value shouldBe null
            vm.operacion.value shouldBe UiState.Inicial
            coVerify { session.cerrar() }
        }
    }

    "login con credenciales incorrectas muestra el mensaje del 401" {
        runTest {
            val (vm, _, repo) = buildVm()
            coEvery { repo.login(any(), any()) } returns Result.failure(httpError(401))
            advanceUntilIdle()
            vm.updateLogin(LoginForm("ana@colegio.cl", "mala1234"))
            vm.login()
            advanceUntilIdle()
            vm.operacion.value shouldBe UiState.Error("Correo, contraseña o respuesta de seguridad incorrectos")
            vm.usuario.value shouldBe null
        }
    }

    "register valida, crea la cuenta e inicia sesión" {
        runTest {
            val (vm, session, repo) = buildVm()
            val estudiante = Usuario.crear(7, "Sofi Rojas", "sofi@colegio.cl", Rol.ESTUDIANTE)
            coEvery { repo.register("Sofi Rojas", "sofi@colegio.cl", "clave1234", Rol.ESTUDIANTE, "Toby") } returns
                Result.success(estudiante)
            advanceUntilIdle()

            vm.register()
            vm.registerErrors.isValid.shouldBeFalse()
            vm.updateRegister(RegisterForm("Sofi Rojas", "sofi@colegio.cl", "clave1234", "clave1234", Rol.ESTUDIANTE, "Toby"))
            vm.registerErrors.isValid.shouldBeTrue()
            vm.register()
            advanceUntilIdle()

            vm.usuario.value shouldBe estudiante
            vm.registerForm shouldBe RegisterForm()
            coVerify { session.guardar(estudiante, false) }
        }
    }

    "register con correo repetido muestra el mensaje del 409" {
        runTest {
            val (vm, _, repo) = buildVm()
            coEvery { repo.register(any(), any(), any(), any(), any()) } returns Result.failure(httpError(409))
            advanceUntilIdle()
            vm.updateRegister(RegisterForm("Sofi Rojas", "sofi@colegio.cl", "clave1234", "clave1234", Rol.DOCENTE, "Toby"))
            vm.register()
            advanceUntilIdle()
            vm.operacion.value shouldBe UiState.Error("Ese correo ya está registrado")
        }
    }

    "recover cambia la contraseña sin iniciar sesión" {
        runTest {
            val (vm, _, repo) = buildVm()
            coEvery { repo.recover("ana@colegio.cl", "Toby", "nueva1234") } returns
                Result.success(Usuario.crear(1, "Ana", "ana@colegio.cl", Rol.UTP))
            advanceUntilIdle()

            vm.recover()
            vm.recoverErrors.email.shouldNotBeEmpty()
            vm.updateRecover(RecoverForm("ana@colegio.cl", "Toby", "nueva1234", "nueva1234"))
            vm.recover()
            advanceUntilIdle()

            vm.operacion.value shouldBe UiState.Exito("Contraseña actualizada. Ya puedes iniciar sesión.")
            vm.usuario.value shouldBe null
            vm.limpiarOperacion()
            vm.operacion.value shouldBe UiState.Inicial
        }
    }

    "saveProfile carga los datos actuales, valida y actualiza el usuario" {
        runTest {
            val ana = Usuario.crear(1, "Ana", "ana@colegio.cl", Rol.UTP)
            val (vm, session, repo) = buildVm(ana)
            val actualizado = Usuario.crear(1, "Ana Pérez", "ana@colegio.cl", Rol.UTP)
            coEvery { repo.updateProfile(1, "Ana Pérez", "ana@colegio.cl", "") } returns Result.success(actualizado)
            advanceUntilIdle()

            vm.beginProfile()
            vm.profileForm shouldBe ProfileForm("Ana", "ana@colegio.cl")
            vm.updateProfile(vm.profileForm.copy(email = "malo"))
            vm.saveProfile()
            vm.profileErrors.email.shouldNotBeEmpty()
            vm.updateProfile(vm.profileForm.copy(nombre = "Ana Pérez", email = "ana@colegio.cl"))
            vm.saveProfile()
            advanceUntilIdle()

            vm.usuario.value shouldBe actualizado
            vm.operacion.value shouldBe UiState.Exito("Perfil actualizado")
            coVerify { session.guardar(actualizado, true) }
        }
    }

    "beginProfile y saveProfile no hacen nada sin sesión" {
        runTest {
            val (vm, _, repo) = buildVm()
            advanceUntilIdle()
            vm.beginProfile()
            vm.saveProfile()
            vm.profileForm shouldBe ProfileForm()
            coVerify(exactly = 0) { repo.updateProfile(any(), any(), any(), any()) }
        }
    }
})
