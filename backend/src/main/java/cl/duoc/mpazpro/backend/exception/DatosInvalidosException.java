package cl.duoc.mpazpro.backend.exception;

/** 400: faltan datos o vienen con un valor no permitido. */
public class DatosInvalidosException extends RuntimeException {
    public DatosInvalidosException(String mensaje) { super(mensaje); }
}
