package cl.duoc.mpazpro.model

/** Los 4 roles del sistema. El nombre coincide con el texto que guarda el microservicio. */
enum class Rol(val label: String) {
    UTP("Jefatura UTP"),
    DOCENTE("Docente"),
    ESTUDIANTE("Estudiante"),
    ADMINISTRADOR("Administrador")
}

/**
 * Clase base (abstracta) de todos los usuarios: aplica herencia y polimorfismo (POO).
 * Cada subclase define SUS privilegios sobrescribiendo [rutasPermitidas] y [rutaPanel].
 * La navegación solo pregunta usuario.puedeAcceder(ruta) sin saber qué tipo de usuario es.
 */
abstract class Usuario(
    val id: Int,
    val nombre: String,
    val email: String
) {
    abstract val rol: Rol

    /** Pantalla principal del rol (su panel de trabajo). */
    abstract val rutaPanel: String

    /** Qué hace este rol en la app, se muestra en la pantalla de inicio. */
    abstract val descripcion: String

    /** Rutas propias del rol; las comunes (inicio y perfil) se agregan en [puedeAcceder]. */
    protected abstract val rutasPermitidas: Set<String>

    fun puedeAcceder(ruta: String): Boolean {
        // "lesson/{unitId}" -> "lesson": se compara solo la base de la ruta.
        val base = ruta.substringBefore("/")
        return base in RUTAS_COMUNES || base in rutasPermitidas
    }

    open fun saludo(): String = "Hola, $nombre"

    companion object {
        private val RUTAS_COMUNES = setOf("home", "profile")

        /** Fábrica: crea la subclase correcta según el rol que entrega el servidor. */
        fun crear(id: Int, nombre: String, email: String, rol: Rol): Usuario = when (rol) {
            Rol.UTP -> UsuarioUTP(id, nombre, email)
            Rol.DOCENTE -> Docente(id, nombre, email)
            Rol.ESTUDIANTE -> Estudiante(id, nombre, email)
            Rol.ADMINISTRADOR -> Administrador(id, nombre, email)
        }
    }
}

class UsuarioUTP(id: Int, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val rol = Rol.UTP
    override val rutaPanel = "utp"
    override val descripcion = "Crea, autoriza y publica unidades didácticas."
    override val rutasPermitidas = setOf("utp", "unit_editor")
}

class Docente(id: Int, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val rol = Rol.DOCENTE
    override val rutaPanel = "teacher"
    override val descripcion = "Asigna unidades, configura intentos y revisa informes."
    override val rutasPermitidas = setOf("teacher", "reports", "explore")
    override fun saludo() = "Bienvenido/a, docente $nombre"
}

class Estudiante(id: Int, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val rol = Rol.ESTUDIANTE
    override val rutaPanel = "student"
    override val descripcion = "Lee, practica y responde las actividades asignadas."
    // Sin "reports": el estudiante no accede a informes pedagógicos (regla del caso).
    override val rutasPermitidas = setOf("student", "lesson", "quiz", "result", "explore")
    override fun saludo() = "¡Hola, $nombre! A aprender jugando"
}

class Administrador(id: Int, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val rol = Rol.ADMINISTRADOR
    override val rutaPanel = "admin"
    override val descripcion = "Gestiona las cuentas y roles de usuario."
    override val rutasPermitidas = setOf("admin")
}
