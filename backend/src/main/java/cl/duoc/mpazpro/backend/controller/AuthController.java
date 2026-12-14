package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.dto.UserDtos.*;
import cl.duoc.mpazpro.backend.service.UserService;
import org.springframework.web.bind.annotation.*;

/** Inicio de sesión, registro y recuperación de contraseña. Errores: ver GlobalExceptionHandler. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService service;

    public AuthController(UserService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public UserResponse login(@RequestBody LoginRequest req) {
        return service.login(req);
    }

    @PostMapping("/register")
    public UserResponse register(@RequestBody RegisterRequest req) {
        return service.register(req);
    }

    @PostMapping("/recover")
    public UserResponse recover(@RequestBody RecoverRequest req) {
        return service.recover(req);
    }
}
