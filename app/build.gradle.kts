import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // JaCoCo (incluido en Gradle) para medir la cobertura de las pruebas unitarias (IE 3.2.1).
    jacoco
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "cl.duoc.mpazpro"
    compileSdk = 36

    defaultConfig {
        applicationId = "cl.duoc.mpazpro"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "EP4-1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val storePath = keystoreProps.getProperty("storeFile", "keystore/explorapaz-release.jks")
            val resolvedFile = file(storePath)
            if (resolvedFile.exists()) {
                storeFile = resolvedFile
                storePassword = keystoreProps.getProperty("storePassword", "")
                keyAlias = keystoreProps.getProperty("keyAlias", "")
                keyPassword = keystoreProps.getProperty("keyPassword", "")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }
    buildFeatures { compose = true }
}

dependencies {
    // Versiones base de las guías 10, 11, 12 y 13 (EA2).
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.activity:activity-ktx:1.9.1")

    // Guía 14: Retrofit y Gson Converter para consumo de microservicios y API externa.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Guía 15: Testing híbrido (Kotest + JUnit 5 + MockK + Coroutines Test + Compose UI Test).
    testImplementation("io.kotest:kotest-runner-junit5:5.8.0")
    testImplementation("io.kotest:kotest-assertions-core:5.8.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")
    testImplementation("io.mockk:mockk:1.13.10")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// Obligatorio para ejecutar Kotest y JUnit 5 (Guía 15).
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

// Reporte de cobertura de la LÓGICA de la app: ./gradlew :app:jacocoLogicReport
// Se miden ViewModels, repositorios remotos, DTO, validaciones y modelos.
// Se excluyen pantallas Compose (UI), MainActivity, RetrofitInstance (solo configuración)
// y MPAZRepository/SessionRepository (dependen de Context/DataStore de Android; se prueban en el emulador).
tasks.register<JacocoReport>("jacocoLogicReport") {
    dependsOn("testDebugUnitTest")
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
            include(
                "cl/duoc/mpazpro/viewmodel/**",
                "cl/duoc/mpazpro/repository/BackendRepository*",
                "cl/duoc/mpazpro/repository/ExternalContentRepository*",
                "cl/duoc/mpazpro/repository/AuthRepository*",
                "cl/duoc/mpazpro/data/model/**",
                "cl/duoc/mpazpro/data/validation/**",
                "cl/duoc/mpazpro/model/**"
            )
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
}
