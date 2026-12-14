# Contrato del microservicio de usuarios (tarea de Yerickson)

La app ya consume estos endpoints (`AuthApiService.kt`). El backend debe respetar **exactamente**
estos nombres de campo y códigos HTTP, porque `AuthViewModel.mensajeDeError` muestra un mensaje según el código.

## Entidad `UserEntity` (tabla `users`, H2)

| Campo | Tipo | Regla |
|---|---|---|
| `id` | Integer | Autogenerado |
| `nombre` | String | `@NotBlank` |
| `email` | String | `@NotBlank`, único |
| `passwordHash` | String | Hash SHA-256 de la contraseña (`MessageDigest`), **nunca** la contraseña en texto plano |
| `rol` | String | `UTP`, `DOCENTE`, `ESTUDIANTE` o `ADMINISTRADOR` |
| `respuestaHash` | String | Hash SHA-256 de la respuesta de seguridad (la app la envía en minúsculas) |

**Respuesta `UserDto` en todos los endpoints:** `{"id":1,"nombre":"Ana","email":"ana@colegio.cl","rol":"UTP"}`.
Nunca debe incluir los hash.

## Endpoints

| Método | Ruta | Cuerpo | Éxito | Errores |
|---|---|---|---|---|
| POST | `/api/auth/login` | `{"email","password"}` | 200 + UserDto | **401** si el correo o la contraseña no coinciden |
| POST | `/api/auth/register` | `{"nombre","email","password","rol","respuestaSeguridad"}` | 200 + UserDto | **409** si el correo ya existe · **400** si `rol` es `ADMINISTRADOR` o hay campos vacíos |
| POST | `/api/auth/recover` | `{"email","respuestaSeguridad","nuevaPassword"}` | 200 + UserDto | **404** si no existe el correo · **401** si la respuesta no coincide |
| PUT | `/api/users/{id}` | `{"nombre","email","password"}` (`password` vacío = no se cambia) | 200 + UserDto | **404** si no existe · **409** si el correo nuevo ya es de otra cuenta |

## Para la tarea 4 (Administrador, CRUD de usuarios)
`GET /api/users`, `POST /api/users`, `PUT /api/users/{id}` (incluye cambiar el `rol`) y `DELETE /api/users/{id}`.
La pantalla `AdminScreen` (en `HomeScreen.kt`) ya está enrutada y protegida por rol: falta llenarla.

## Usuarios de demostración (sembrar en `DataSeeder`, datos ficticios)

| Rol | Correo | Contraseña | Respuesta de seguridad |
|---|---|---|---|
| ADMINISTRADOR | admin@explorapaz.cl | Admin2026 | toby |
| UTP | utp@explorapaz.cl | Utp2026x | toby |
| DOCENTE | doc001@explorapaz.cl | Docente2026 | toby |
| ESTUDIANTE | est001@explorapaz.cl | Estudiante2026 | toby |
