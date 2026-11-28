package cl.duoc.mpazpro

import cl.duoc.mpazpro.data.model.ExternalArticleDto
import cl.duoc.mpazpro.data.remote.ExternalApiService
import cl.duoc.mpazpro.repository.ExternalContentRepository
import cl.duoc.mpazpro.viewmodel.ExternalContentViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Pruebas de la API externa (Wikipedia) usando un ExternalApiService simulado con MockK. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExternalContentTest : StringSpec({

    val dispatcher = StandardTestDispatcher()
    beforeTest { Dispatchers.setMain(dispatcher) }
    afterTest { Dispatchers.resetMain() }

    val article = ExternalArticleDto("Fotosíntesis", "proceso de las plantas", "Las plantas usan la luz del sol.")

    "el repositorio reemplaza espacios por guion bajo y devuelve el artículo" {
        val api = mockk<ExternalApiService>()
        coEvery { api.getEducationalSummary("Sistema_solar") } returns article
        runTest {
            val result = ExternalContentRepository(api).fetchEducationalTopic(" Sistema solar ")
            result.getOrThrow() shouldBe article
        }
        coVerify(exactly = 1) { api.getEducationalSummary("Sistema_solar") }
    }

    "el repositorio devuelve failure si la API falla o viene sin contenido" {
        val api = mockk<ExternalApiService>()
        coEvery { api.getEducationalSummary("Error") } throws RuntimeException("Sin internet")
        coEvery { api.getEducationalSummary("Vacio") } returns ExternalArticleDto("Vacio", null, "")
        runTest {
            val repo = ExternalContentRepository(api)
            repo.fetchEducationalTopic("Error").isFailure.shouldBeTrue()
            repo.fetchEducationalTopic("Vacio").isFailure.shouldBeTrue()
        }
    }

    "el ViewModel muestra el artículo cuando la consulta es exitosa" {
        runTest {
            val repo = mockk<ExternalContentRepository>()
            coEvery { repo.fetchEducationalTopic("Fotosíntesis") } returns Result.success(article)
            val vm = ExternalContentViewModel(repo)

            vm.loadTopic("Fotosíntesis")
            vm.ui.value.loading.shouldBeTrue()
            advanceUntilIdle()

            vm.ui.value.loading.shouldBeFalse()
            vm.ui.value.article shouldBe article
            vm.ui.value.error shouldBe ""
        }
    }

    "el ViewModel muestra error y permite reintentar el último tema" {
        runTest {
            val repo = mockk<ExternalContentRepository>()
            coEvery { repo.fetchEducationalTopic("Suma") } returnsMany
                listOf(Result.failure(RuntimeException("timeout")), Result.success(article))
            val vm = ExternalContentViewModel(repo)

            vm.loadTopic("Suma")
            advanceUntilIdle()
            vm.ui.value.error.shouldNotBeEmpty()
            vm.ui.value.article shouldBe null

            vm.retry()
            advanceUntilIdle()
            vm.ui.value.article shouldBe article
            coVerify(exactly = 2) { repo.fetchEducationalTopic("Suma") }
        }
    }

    "el ViewModel no consulta la API si el tema está vacío" {
        runTest {
            val repo = mockk<ExternalContentRepository>()
            val vm = ExternalContentViewModel(repo)
            vm.loadTopic("   ")
            advanceUntilIdle()
            vm.ui.value.error shouldBe "Escribe o elige un tema"
            vm.suggestedTopics.size shouldBe 4
            coVerify(exactly = 0) { repo.fetchEducationalTopic(any()) }
        }
    }
})
