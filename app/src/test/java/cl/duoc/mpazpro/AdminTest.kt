package cl.duoc.mpazpro

import cl.duoc.mpazpro.data.model.RegisterRequest
import cl.duoc.mpazpro.data.model.UpdateProfileRequest
import cl.duoc.mpazpro.data.model.UserDto
import cl.duoc.mpazpro.data.remote.AuthApiService
import cl.duoc.mpazpro.data.validation.AuthValidator
import cl.duoc.mpazpro.model.AdminUserForm
import cl.duoc.mpazpro.model.Rol
import cl.duoc.mpazpro.model.UiState
import cl.duoc.mpazpro.model.Usuario
import cl.duoc.mpazpro.repository.AuthRepository
import cl.duoc.mpazpro.viewmodel.AdminViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

/** Pruebas del CRUD de usuarios del Administrador (validación, repositorio y ViewModel). */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    beforeTest { Dispatchers.setMain(dispatcher) }
    afterTest { Dispatchers.resetMain() }

    val ana = Usuario.crear(1, "Ana", "ana@colegio.cl", Rol.UTP)
    val luis = Usuario.crear(2, "Luis", "luis@colegio.cl", Rol.DOCENTE)

    "validateAdminUser exige contraseña y respuesta solo al crear" {
        val nueva = AdminUserForm(null, "Ana Pérez", "ana@colegio.cl", "", Rol.ADMINISTRADOR, "")
        val errores = AuthValidator.validateAdminUser(nueva)
        errores.password.shouldNotBeEmpty()
        errores.respuesta.shouldNotBeEmpty()
        AuthValidator.validateAdminUser(nueva.copy(id = 3)).isValid.shouldBeTrue()
        AuthValidator.validateAdminUser(nueva.copy(id = 3, rol = null)).rol shouldBe "Selecciona un rol"
    }

    "AuthRepository llama a los endpoints del CRUD y envía el rol" {
        val api = mockk<AuthApiService>()
        coEvery { api.listUsers() } returns listOf(UserDto(1, "Ana", "ana@colegio.cl", "UTP"))
        coEvery { api.createUser(RegisterRequest("Root", "r@b.cl", "clave1234", "ADMINISTRADOR", "toby")) } returns
            UserDto(9, "Root", "r@b.cl", "ADMINISTRADOR")
        coEvery { api.updateProfile(2, UpdateProfileRequest("Luis", "l@b.cl", "", "UTP")) } returns
            UserDto(2, "Luis", "l@b.cl", "UTP")
        coEvery { api.deleteUser(2) } just runs
        val repo = AuthRepository(api)
        runTest {
            repo.listUsers().getOrThrow().single().shouldBeInstanceOf<cl.duoc.mpazpro.model.UsuarioUTP>()
            repo.createUser("Root", "r@b.cl", "clave1234", Rol.ADMINISTRADOR, " Toby ").getOrThrow().rol shouldBe Rol.ADMINISTRADOR
            repo.updateUser(2, "Luis", "l@b.cl", "", Rol.UTP).getOrThrow().rol shouldBe Rol.UTP
            repo.deleteUser(2).isSuccess.shouldBeTrue()
        }
    }

    "al abrir carga la lista y muestra error si no hay conexión" {
        runTest {
            val repo = mockk<AuthRepository>()
            coEvery { repo.listUsers() } returns Result.failure(IOException()) andThen Result.success(listOf(ana))
            val vm = AdminViewModel(repo)
            vm.usuarios.value shouldBe UiState.Cargando
            advanceUntilIdle()
            (vm.usuarios.value is UiState.Error).shouldBeTrue()
            vm.cargar()
            advanceUntilIdle()
            vm.usuarios.value shouldBe UiState.Exito(listOf(ana))
        }
    }

    "guardar crea una cuenta nueva solo si el formulario es válido" {
        runTest {
            val repo = mockk<AuthRepository>()
            coEvery { repo.listUsers() } returns Result.success(listOf(ana))
            coEvery { repo.createUser("Root Demo", "root@colegio.cl", "clave1234", Rol.ADMINISTRADOR, "toby") } returns
                Result.success(Usuario.crear(5, "Root Demo", "root@colegio.cl", Rol.ADMINISTRADOR))
            val vm = AdminViewModel(repo)
            advanceUntilIdle()

            vm.guardar()
            vm.errors.isValid.shouldBeFalse()
            vm.updateForm(AdminUserForm(null, "Root Demo", "root@colegio.cl", "clave1234", Rol.ADMINISTRADOR, "toby"))
            vm.errors.isValid.shouldBeTrue()
            vm.guardar()
            advanceUntilIdle()

            vm.operacion.value shouldBe UiState.Exito("Cuenta creada")
            vm.form shouldBe AdminUserForm()
            coVerify(exactly = 2) { repo.listUsers() }
        }
    }

    "editar carga los datos, guardar actualiza el rol y un 409 muestra mensaje" {
        runTest {
            val repo = mockk<AuthRepository>()
            coEvery { repo.listUsers() } returns Result.success(listOf(ana, luis))
            coEvery { repo.updateUser(2, "Luis", "luis@colegio.cl", "", Rol.UTP) } returns
                Result.success(Usuario.crear(2, "Luis", "luis@colegio.cl", Rol.UTP))
            coEvery { repo.updateUser(2, "Luis", "ana@colegio.cl", "", Rol.UTP) } returns
                Result.failure(retrofit2.HttpException(retrofit2.Response.error<Any>(409, okhttp3.ResponseBody.create(null, ""))))
            val vm = AdminViewModel(repo)
            advanceUntilIdle()

            vm.editar(luis)
            vm.form shouldBe AdminUserForm(2, "Luis", "luis@colegio.cl", "", Rol.DOCENTE)
            vm.updateForm(vm.form.copy(rol = Rol.UTP))
            vm.guardar()
            advanceUntilIdle()
            vm.operacion.value shouldBe UiState.Exito("Cuenta actualizada")

            vm.editar(luis)
            vm.updateForm(vm.form.copy(email = "ana@colegio.cl", rol = Rol.UTP))
            vm.guardar()
            advanceUntilIdle()
            vm.operacion.value shouldBe UiState.Error("Ese correo ya está registrado")

            vm.nuevo()
            vm.form shouldBe AdminUserForm()
            vm.operacion.value shouldBe UiState.Inicial
        }
    }

    "eliminar borra la cuenta y recarga, o muestra el error" {
        runTest {
            val repo = mockk<AuthRepository>()
            coEvery { repo.listUsers() } returns Result.success(listOf(ana, luis))
            coEvery { repo.deleteUser(2) } returns Result.success(Unit)
            coEvery { repo.deleteUser(1) } returns Result.failure(IOException())
            val vm = AdminViewModel(repo)
            advanceUntilIdle()

            vm.eliminar(luis)
            advanceUntilIdle()
            vm.operacion.value shouldBe UiState.Exito("Cuenta de Luis eliminada")

            vm.eliminar(ana)
            advanceUntilIdle()
            (vm.operacion.value as UiState.Error).mensaje.shouldNotBeEmpty()
        }
    }
})
