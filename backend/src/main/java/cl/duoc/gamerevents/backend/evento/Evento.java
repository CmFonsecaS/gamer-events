package cl.duoc.gamerevents.backend.evento;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.DynamicUpdate;

import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.common.TextoSeguro;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.NuevoEvento;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Evento gamer. Al actualizar solo se envía la columna que cambió (destacado). */
@Entity
@DynamicUpdate
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    private String resumen;

    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "videojuego_id")
    private Videojuego videojuego;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizador_id")
    private Organizador organizador;

    @Enumerated(EnumType.STRING)
    private Modalidad modalidad;

    @Column(name = "fecha_inicio")
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    private String pais;

    private String ciudad;

    private String direccion;

    @Column(name = "enlace_acceso")
    private String enlaceAcceso;

    private String requisitos;

    @Column(name = "info_inscripcion")
    private String infoInscripcion;

    private int precio;

    private int cupos;

    private int inscritos;

    @Column(name = "imagen_portada")
    private String imagenPortada;

    @Column(name = "fecha_publicacion")
    private LocalDateTime fechaPublicacion;

    /** Quién publicó el evento; null en los eventos del sitio. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    private boolean destacado;

    @Embedded
    private Servicios servicios;

    @ElementCollection
    @CollectionTable(name = "evento_expositor", joinColumns = @JoinColumn(name = "evento_id"))
    @OrderColumn(name = "orden")
    private List<Expositor> expositores = new ArrayList<>();

    public Evento() {
    }

    /** Evento publicado por un usuario registrado (los datos ya vienen validados). */
    public Evento(NuevoEvento datos, Videojuego videojuego, Categoria categoria, Organizador organizador,
            Usuario usuario) {
        this.nombre = TextoSeguro.limpiar(datos.nombre(), false);
        this.resumen = TextoSeguro.limpiar(datos.resumen(), false);
        this.descripcion = TextoSeguro.limpiar(datos.descripcion(), true);
        this.videojuego = videojuego;
        this.categoria = categoria;
        this.organizador = organizador;
        this.usuario = usuario;
        this.modalidad = datos.modalidad();
        this.fechaInicio = datos.fechaInicio();
        this.fechaFin = datos.fechaFin();
        this.pais = TextoSeguro.limpiar(datos.pais(), false);
        this.ciudad = TextoSeguro.limpiar(datos.ciudad(), false);
        this.direccion = TextoSeguro.opcional(datos.direccion());
        this.enlaceAcceso = TextoSeguro.enlace(datos.enlaceAcceso());
        this.requisitos = TextoSeguro.limpiar(datos.requisitos(), true);
        this.infoInscripcion = TextoSeguro.limpiar(datos.infoInscripcion(), true);
        this.precio = datos.precio();
        this.cupos = datos.cupos();
        this.fechaPublicacion = LocalDateTime.now();
        Servicios s = datos.servicios();
        this.servicios = new Servicios(s.estacionamiento(), s.locomocionColectiva(), s.comida(), s.alojamiento(),
                TextoSeguro.opcional(s.detalle()));
        datos.expositores().forEach(x -> expositores.add(new Expositor(
                TextoSeguro.limpiar(x.nombre(), false), TextoSeguro.limpiar(x.tema(), false))));
    }

    public void destacar(boolean valor) {
        this.destacado = valor;
    }

    /** Imagen de portada: la del sitio o, en los eventos de usuarios, la primera foto que subió su autor. */
    public String portada() {
        return imagenPortada != null ? imagenPortada : "/eventos/" + id + "/portada";
    }

    public Usuario getUsuario() { return usuario; }
    public boolean isDestacado() { return destacado; }
    public Servicios getServicios() { return servicios; }
    public List<Expositor> getExpositores() { return expositores; }
    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getResumen() { return resumen; }
    public String getDescripcion() { return descripcion; }
    public Videojuego getVideojuego() { return videojuego; }
    public Categoria getCategoria() { return categoria; }
    public Organizador getOrganizador() { return organizador; }
    public Modalidad getModalidad() { return modalidad; }
    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public LocalDateTime getFechaFin() { return fechaFin; }
    public String getPais() { return pais; }
    public String getCiudad() { return ciudad; }
    public String getDireccion() { return direccion; }
    public String getEnlaceAcceso() { return enlaceAcceso; }
    public String getRequisitos() { return requisitos; }
    public String getInfoInscripcion() { return infoInscripcion; }
    public int getPrecio() { return precio; }
    public int getCupos() { return cupos; }
    public int getInscritos() { return inscritos; }
    public LocalDateTime getFechaPublicacion() { return fechaPublicacion; }
}
