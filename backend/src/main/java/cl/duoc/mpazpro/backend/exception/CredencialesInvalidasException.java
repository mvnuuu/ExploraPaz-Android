package cl.duoc.mpazpro.backend.exception;

/** 401: contraseña o respuesta de seguridad incorrecta. */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException(String mensaje) { super(mensaje); }
}
