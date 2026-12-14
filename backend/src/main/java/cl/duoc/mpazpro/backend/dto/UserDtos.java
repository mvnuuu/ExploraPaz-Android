package cl.duoc.mpazpro.backend.dto;

import cl.duoc.mpazpro.backend.model.UserEntity;

/** Objetos que viajan entre la app y el microservicio. Nunca incluyen los hash. */
public final class UserDtos {
    private UserDtos() {}

    public record UserResponse(Integer id, String nombre, String email, String rol) {
        public static UserResponse from(UserEntity u) {
            return new UserResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRol());
        }
    }

    public record LoginRequest(String email, String password) {}

    public record RegisterRequest(String nombre, String email, String password, String rol, String respuestaSeguridad) {}

    public record RecoverRequest(String email, String respuestaSeguridad, String nuevaPassword) {}

    /** password vacío = no se cambia; rol null = no se cambia (solo el administrador lo envía). */
    public record UpdateUserRequest(String nombre, String email, String password, String rol) {}
}
