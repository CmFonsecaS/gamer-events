package cl.duoc.gamerevents.backend.empresa;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import cl.duoc.gamerevents.backend.evento.Evento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;

/** Marca de una empresa y los eventos en los que estará presente. */
@Entity
public class Marca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    private String nombre;

    private String descripcion;

    @Column(name = "sitio_web")
    private String sitioWeb;

    @ManyToMany
    @JoinTable(name = "marca_evento", joinColumns = @JoinColumn(name = "marca_id"),
            inverseJoinColumns = @JoinColumn(name = "evento_id"))
    private Set<Evento> eventos = new LinkedHashSet<>();

    protected Marca() {
    }

    public Marca(Empresa empresa) {
        this.empresa = empresa;
    }

    public void actualizar(String nuevoNombre, String nuevaDescripcion, String nuevoSitio,
            Collection<Evento> nuevosEventos) {
        this.nombre = nuevoNombre;
        this.descripcion = nuevaDescripcion;
        this.sitioWeb = nuevoSitio;
        eventos.clear();
        eventos.addAll(nuevosEventos);
    }

    public Long getId() { return id; }
    public Empresa getEmpresa() { return empresa; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getSitioWeb() { return sitioWeb; }
    public Set<Evento> getEventos() { return eventos; }
}
