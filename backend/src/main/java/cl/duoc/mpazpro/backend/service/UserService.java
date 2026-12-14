package cl.duoc.mpazpro.backend.service;

import cl.duoc.mpazpro.backend.dto.UserDtos.*;
import cl.duoc.mpazpro.backend.exception.*;
import cl.duoc.mpazpro.backend.model.UserEntity;
import cl.duoc.mpazpro.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/** Reglas de negocio de las cuentas: login, registro, recuperación y CRUD del administrador. */
@Service
public class UserService {

    public static final Set<String> ROLES = Set.of("UTP", "DOCENTE", "ESTUDIANTE", "ADMINISTRADOR");

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    /** Hash SHA-256 en hexadecimal: la contraseña real nunca se guarda. */
    public static String hash(String texto) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private static String normalizarRespuesta(String respuesta) {
        return respuesta.trim().toLowerCase();
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private UserEntity buscar(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
    }

    public UserResponse login(LoginRequest req) {
        if (vacio(req.email()) || vacio(req.password())) throw new DatosInvalidosException("Correo y contraseña son obligatorios");
        UserEntity user = repository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new CredencialesInvalidasException("Correo o contraseña incorrectos"));
        if (!user.getPasswordHash().equals(hash(req.password()))) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }
        return UserResponse.from(user);
    }

    /** Registro desde la app: no permite crear administradores. */
    public UserResponse register(RegisterRequest req) {
        if ("ADMINISTRADOR".equals(req.rol())) throw new DatosInvalidosException("El rol Administrador no se puede auto-registrar");
        return crear(req);
    }

    /** Creación por parte del administrador: permite cualquiera de los 4 roles. */
    public UserResponse crear(RegisterRequest req) {
        if (vacio(req.nombre()) || vacio(req.email()) || vacio(req.password()) || vacio(req.respuestaSeguridad())) {
            throw new DatosInvalidosException("Todos los campos son obligatorios");
        }
        if (!ROLES.contains(req.rol())) throw new DatosInvalidosException("Rol no válido: " + req.rol());
        if (repository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new CorreoDuplicadoException("Ese correo ya está registrado");
        }
        UserEntity user = new UserEntity(req.nombre().trim(), req.email().trim().toLowerCase(), hash(req.password()),
                req.rol(), hash(normalizarRespuesta(req.respuestaSeguridad())));
        return UserResponse.from(repository.save(user));
    }

    public UserResponse recover(RecoverRequest req) {
        if (vacio(req.email()) || vacio(req.respuestaSeguridad()) || vacio(req.nuevaPassword())) {
            throw new DatosInvalidosException("Todos los campos son obligatorios");
        }
        UserEntity user = repository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));
        if (!user.getRespuestaHash().equals(hash(normalizarRespuesta(req.respuestaSeguridad())))) {
            throw new CredencialesInvalidasException("La respuesta de seguridad no coincide");
        }
        user.setPasswordHash(hash(req.nuevaPassword()));
        return UserResponse.from(repository.save(user));
    }

    public List<UserResponse> listar() {
        return repository.findAll().stream().map(UserResponse::from).toList();
    }

    public UserResponse actualizar(Integer id, UpdateUserRequest req) {
        UserEntity user = buscar(id);
        if (vacio(req.nombre()) || vacio(req.email())) throw new DatosInvalidosException("Nombre y correo son obligatorios");
        String email = req.email().trim().toLowerCase();
        repository.findByEmailIgnoreCase(email)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> { throw new CorreoDuplicadoException("Ese correo ya está registrado"); });
        if (req.rol() != null) {
            if (!ROLES.contains(req.rol())) throw new DatosInvalidosException("Rol no válido: " + req.rol());
            user.setRol(req.rol());
        }
        user.setNombre(req.nombre().trim());
        user.setEmail(email);
        if (!vacio(req.password())) user.setPasswordHash(hash(req.password()));
        return UserResponse.from(repository.save(user));
    }

    public void eliminar(Integer id) {
        repository.delete(buscar(id));
    }
}
