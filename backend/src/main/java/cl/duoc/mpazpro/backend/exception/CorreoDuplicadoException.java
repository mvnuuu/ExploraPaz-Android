package cl.duoc.mpazpro.backend.exception;

/** 409: ya existe una cuenta con ese correo. */
public class CorreoDuplicadoException extends RuntimeException {
    public CorreoDuplicadoException(String mensaje) { super(mensaje); }
}
