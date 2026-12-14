package cl.duoc.mpazpro.backend.controller;

import cl.duoc.mpazpro.backend.dto.UserDtos.*;
import cl.duoc.mpazpro.backend.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD de usuarios (panel del Administrador) y edición de perfil (PUT). */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserResponse> listar() {
        return service.listar();
    }

    @PostMapping
    public UserResponse crear(@RequestBody RegisterRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}")
    public UserResponse actualizar(@PathVariable Integer id, @RequestBody UpdateUserRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
