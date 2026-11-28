# ExploraPaz · MPAZ PRO 2.º — Evaluación Parcial 4 (DSY1105)

App Android didáctica para 2.º básico de la Escuela Escritora Marcela Paz (caso MPAZ PRO), con
microservicio propio en Spring Boot y consumo de una API externa. **Prototipo académico con datos 100 % ficticios**
(docente DOC-001, estudiante EST-001). La selección de perfil no es autenticación real.

## 1. Integrantes

| Integrante | Usuario GitHub | Aporte principal |
|---|---|---|
| Manuel Rodriguez | `mvnuuu` | Modelos, DataStore, validaciones, navegación, API externa, integración CRUD, pruebas y cobertura, README EP4 |
| Yerickson Rodriguez | `devyelo` | Interfaces UTP/Docente/Estudiante, microservicio Spring Boot, cliente Retrofit, pruebas Kotest iniciales, firma JKS y APK |

La planificación y el control de versiones se registran en GitHub (ramas, pull requests y commits de cada integrante).

## 2. Funcionalidades

- **Selección de perfil** (UTP, Docente, Estudiante) con pantallas restringidas por rol.
- **UTP:** crear, editar, autorizar, publicar, deshabilitar y eliminar unidades; validación por campo; imagen opcional desde galería o cámara. Editar devuelve la unidad a *Borrador*.
- **Docente:** ver unidades publicadas, asignar 1 a 5 intentos y fechas de disponibilidad, guardar observaciones y consultar el informe pedagógico.
- **Estudiante:** ver solo unidades asignadas y publicadas, leer la explicación y el ejemplo, marcar la lectura, responder el desafío y ver el resultado.
- **API externa:** pantalla *Explorar más* (estudiante y docente) con resúmenes de Wikipedia, que muestra estados de carga, error y reintento.
- Cada operación se envía al microservicio y luego la app vuelve a pedir los datos (GET) para mostrar lo que quedó en el servidor. Si el servidor no responde, la app avisa con un mensaje y guarda una copia local en DataStore.

## 3. Arquitectura (MVVM simple)

```
UI (Jetpack Compose + Navigation)  →  ViewModel (StateFlow)  →  Repository
                                                         ├─ BackendRepository  → Retrofit → Spring Boot + H2
                                                         ├─ ExternalContentRepository → Retrofit → Wikipedia
                                                         └─ MPAZRepository → DataStore (caché local)
```

La fuente de verdad es el microservicio. Los datos de Wikipedia no se guardan ni se mezclan con las unidades.

## 4. Endpoints utilizados

### Microservicio propio (Spring Boot 3.3.5 · Java 17 · H2 en `backend/data/`)

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/units` | Listar unidades |
| GET | `/api/units/{id}` | Consultar una unidad |
| POST | `/api/units` | Crear una unidad (el servidor asigna el id) |
| PUT | `/api/units/{id}` | Editar una unidad |
| PATCH | `/api/units/{id}/status` | Autorizar, publicar o deshabilitar |
| DELETE | `/api/units/{id}` | Eliminar una unidad creada |
| GET / PUT | `/api/assignments` · `/api/assignments/{unitId}` | Asignaciones (1–5 intentos y fechas) |
| GET | `/api/progress` | Progreso del estudiante |
| POST | `/api/progress/{unitId}/read` | Marcar lectura |
| POST | `/api/progress/{unitId}/attempt` | Registrar respuesta. **El servidor calcula si es correcta** y responde 409 si se superó el máximo de intentos |
| GET / PUT | `/api/notes` · `/api/notes/{unitId}` | Observaciones del docente |

Consola H2: `http://localhost:8080/h2-console` (JDBC `jdbc:h2:file:./data/explorapazdb`, usuario `sa`).

### API externa (pública, sin clave)

| Método | Endpoint |
|---|---|
| GET | `https://es.wikipedia.org/api/rest_v1/page/summary/{tema}` |

Se envía un header `User-Agent` propio porque Wikipedia rechaza (HTTP 403) las peticiones sin identificación.

## 5. Pasos para ejecutar

Requisitos: Android Studio (SDK 36), JDK 17 y Maven (o el Maven incluido en IntelliJ).

1. **Backend**
   ```
   cd backend
   mvn spring-boot:run
   ```
   Verificar en el navegador: `http://localhost:8080/api/units` (deben aparecer 4 unidades).
2. **App:** abrir la carpeta raíz en Android Studio y ejecutar `app` en un **emulador**.
   La app usa `http://10.0.2.2:8080/`, que desde el emulador apunta al localhost del PC.
   En un teléfono físico, cambiar `BACKEND_BASE_URL` en `RetrofitInstance.kt` por la IP local del PC (por ejemplo `http://192.168.1.10:8080/`) y usar la misma red Wi-Fi.
3. **Flujo de prueba:** UTP autoriza y publica → Docente asigna intentos → Estudiante lee y responde → Docente revisa el informe → *Explorar más* (Wikipedia).

## 6. Pruebas unitarias y cobertura

| Módulo | Herramientas | Comando |
|---|---|---|
| App (ViewModel, Repository, DTO, validaciones) | Kotest + JUnit 5 + MockK + coroutines-test | `./gradlew :app:jacocoLogicReport` |
| Backend (endpoints) | JUnit 5 + MockMvc, H2 en memoria | `cd backend && mvn test` |

- App: **33 pruebas, 0 fallas**. Backend: **6 pruebas, 0 fallas**.
- Cobertura JaCoCo de la lógica de la app: **96.7 % de líneas · 83.8 % de instrucciones**.
  Reporte: `app/build/reports/jacoco/jacocoLogicReport/html/index.html`.
- El reporte mide `viewmodel`, `BackendRepository`, `ExternalContentRepository`, `data/model`, `data/validation` y `model`.
  Quedan fuera las pantallas Compose (UI), `MainActivity`, `RetrofitInstance` (solo configuración) y `MPAZRepository`
  (depende de `Context`/DataStore de Android y se prueba de forma manual en el emulador).

## 7. APK firmado y llave (.jks)

- Llave: `app/keystore/explorapaz-release.jks` (alias `explorapaz`, RSA 2048), configurada en `app/build.gradle.kts` mediante `keystore.properties`.
- Generar el APK: `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (copia en `release/app-release.apk`).
- Verificar la firma: `apksigner verify --verbose --print-certs release/app-release.apk`
  ```
  Verifies
  Verified using v2 scheme (APK Signature Scheme v2): true
  Signer #1 certificate DN: CN=ExploraPaz, OU=Informatica, O=DuocUC, L=Santiago, ST=RM, C=CL
  Signer #1 certificate SHA-256 digest: 7444543f2a0b5dc2b6a5cf068c80df06aa70cb6dd63a56af0235a7434a39e842
  ```
- Captura del APK firmado y del .jks (salida de `apksigner` y archivos en el repositorio):

  ![APK firmado y .jks](docs/evidencias/apk-firmado.png)

> Esta es una llave **de demostración** para la evaluación. Sus credenciales están en el repositorio porque la pauta lo pide; no debe usarse para publicar una app real.
