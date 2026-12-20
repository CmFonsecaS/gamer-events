package cl.duoc.gamerevents.backend.empresa;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Publicidad de una marca y las secciones del sitio donde se muestra. */
@Entity
public class Publicidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marca_id")
    private Marca marca;

    private String titulo;

    private String texto;

    private String imagen;

    private boolean activo;

    @ElementCollection
    @CollectionTable(name = "publicidad_seccion", joinColumns = @JoinColumn(name = "publicidad_id"))
    @Column(name = "seccion")
    @Enumerated(EnumType.STRING)
    private Set<Seccion> secciones = EnumSet.noneOf(Seccion.class);

    protected Publicidad() {
    }

    public Publicidad(Marca marca) {
        this.marca = marca;
    }

    public void actualizar(Marca nuevaMarca, String nuevoTitulo, String nuevoTexto, boolean nuevoActivo,
            Collection<Seccion> nuevasSecciones) {
        this.marca = nuevaMarca;
        this.titulo = nuevoTitulo;
        this.texto = nuevoTexto;
        this.activo = nuevoActivo;
        secciones.clear();
        secciones.addAll(nuevasSecciones);
    }

    /** Muestra la imagen que subió la empresa en lugar de la del sitio. */
    public void usarImagenSubida() {
        this.imagen = "/publicidad/" + id + "/imagen";
    }

    public Long getId() { return id; }
    public Marca getMarca() { return marca; }
    public String getTitulo() { return titulo; }
    public String getTexto() { return texto; }
    public String getImagen() { return imagen; }
    public boolean isActivo() { return activo; }
    public Set<Seccion> getSecciones() { return secciones; }
}
