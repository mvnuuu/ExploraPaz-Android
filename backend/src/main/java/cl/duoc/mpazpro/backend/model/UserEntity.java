package cl.duoc.mpazpro.backend.model;

import jakarta.persistence.*;

/** Cuenta de usuario. Contraseña y respuesta de seguridad se guardan solo como hash SHA-256. */
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String rol;

    @Column(nullable = false)
    private String respuestaHash;

    public UserEntity() {}

    public UserEntity(String nombre, String email, String passwordHash, String rol, String respuestaHash) {
        this.nombre = nombre;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.respuestaHash = respuestaHash;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getRespuestaHash() { return respuestaHash; }
    public void setRespuestaHash(String respuestaHash) { this.respuestaHash = respuestaHash; }
}
