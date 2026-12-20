package cl.duoc.gamerevents.backend.empresa;

import cl.duoc.gamerevents.backend.auth.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

@Entity
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    private String nombre;

    @Column(name = "sitio_web")
    private String sitioWeb;

    protected Empresa() {
    }

    public Empresa(Usuario usuario, String nombre, String sitioWeb) {
        this.usuario = usuario;
        this.nombre = nombre;
        this.sitioWeb = sitioWeb;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getNombre() { return nombre; }
    public String getSitioWeb() { return sitioWeb; }
}
