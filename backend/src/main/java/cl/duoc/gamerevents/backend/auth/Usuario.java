package cl.duoc.gamerevents.backend.auth;

import java.time.LocalDateTime;

import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Cuenta del sitio. Al actualizar solo se envían las columnas que cambiaron (nombre y username). */
@Entity
@DynamicUpdate
public class Usuario {

    public static final String ROL_USER = "USER";
    public static final String ROL_EMPRESA = "EMPRESA";
    public static final String ROL_ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;

    /** Hash BCrypt. La contraseña en texto plano nunca se almacena. */
    @Column(name = "password_hash")
    private String passwordHash;

    private String nombre;

    private String email;

    private String rol;

    private boolean activo;

    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;

    public Usuario() {
    }

    public Usuario(String username, String passwordHash, String nombre, String email, String rol) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.nombre = nombre;
        this.email = email;
        this.rol = rol;
        this.activo = true;
        this.fechaRegistro = LocalDateTime.now();
    }

    public void cambiarIdentificacion(String nuevoUsername, String nuevoNombre) {
        this.username = nuevoUsername;
        this.nombre = nuevoNombre;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
}
