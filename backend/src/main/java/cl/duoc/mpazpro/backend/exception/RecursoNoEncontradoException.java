package cl.duoc.mpazpro.backend.exception;

/** 404: el usuario (u otro recurso) no existe. */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) { super(mensaje); }
}
