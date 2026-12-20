package cl.duoc.gamerevents.backend.auth;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Sesión abierta de un usuario. Del token de renovación solo se guarda su hash SHA-256: quien lea la
 * base de datos no puede usarlo.
 */
@Entity
public class Sesion {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "refresh_hash")
    private String refreshHash;

    private LocalDateTime creada;

    private LocalDateTime expira;

    private boolean revocada;

    protected Sesion() {
    }

    public Sesion(String id, Usuario usuario, String refreshHash, LocalDateTime creada, LocalDateTime expira) {
        this.id = id;
        this.usuario = usuario;
        this.refreshHash = refreshHash;
        this.creada = creada;
        this.expira = expira;
    }

    /** Reemplaza el token de renovación: el anterior deja de servir. */
    void rotar(String nuevoHash) {
        this.refreshHash = nuevoHash;
    }

    void revocar() {
        this.revocada = true;
    }

    boolean vigente(LocalDateTime ahora) {
        return !revocada && ahora.isBefore(expira);
    }

    public String getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getRefreshHash() { return refreshHash; }
    public LocalDateTime getCreada() { return creada; }
    public LocalDateTime getExpira() { return expira; }
    public boolean isRevocada() { return revocada; }
}
