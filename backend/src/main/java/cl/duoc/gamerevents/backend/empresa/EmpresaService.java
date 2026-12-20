package cl.duoc.gamerevents.backend.empresa;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.auth.UsuarioActual;
import cl.duoc.gamerevents.backend.common.TextoSeguro;
import cl.duoc.gamerevents.backend.comunidad.ImagenSegura;
import cl.duoc.gamerevents.backend.comunidad.LimiteAlcanzadoException;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.DatosMarca;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.DatosPublicidad;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.EventoElegible;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.MarcaDto;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.PanelEmpresa;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.PublicidadDto;
import cl.duoc.gamerevents.backend.evento.Evento;
import cl.duoc.gamerevents.backend.evento.EventoRepository;

/**
 * Marcas y publicidad de una empresa. Todas las búsquedas incluyen la empresa de la cuenta autenticada:
 * el identificador de una marca o publicidad ajena responde igual que uno inexistente.
 */
@Service
@Transactional(readOnly = true)
public class EmpresaService {

    private static final Logger log = LoggerFactory.getLogger(EmpresaService.class);

    static final int MAX_MARCAS = 10;
    static final int MAX_PUBLICIDADES = 20;
    private static final int MAX_EVENTOS = 100;

    private final UsuarioActual usuarioActual;
    private final EmpresaRepository empresas;
    private final MarcaRepository marcas;
    private final PublicidadRepository publicidades;
    private final PublicidadImagenRepository imagenes;
    private final EventoRepository eventos;
    private final ImagenSegura imagenSegura;

    public EmpresaService(UsuarioActual usuarioActual, EmpresaRepository empresas, MarcaRepository marcas,
            PublicidadRepository publicidades, PublicidadImagenRepository imagenes, EventoRepository eventos,
            ImagenSegura imagenSegura) {
        this.usuarioActual = usuarioActual;
        this.empresas = empresas;
        this.marcas = marcas;
        this.publicidades = publicidades;
        this.imagenes = imagenes;
        this.eventos = eventos;
        this.imagenSegura = imagenSegura;
    }

    public PanelEmpresa panel(String username) {
        Empresa empresa = empresaDe(username);
        List<MarcaDto> listaMarcas = marcas.findByEmpresaIdOrderByNombreAsc(empresa.getId()).stream()
                .map(m -> new MarcaDto(m.getId(), m.getNombre(), m.getDescripcion(), m.getSitioWeb(),
                        m.getEventos().stream().map(Evento::getId).sorted().toList()))
                .toList();
        List<PublicidadDto> listaPublicidad = publicidades.findByMarcaEmpresaIdOrderByIdAsc(empresa.getId()).stream()
                .map(p -> new PublicidadDto(p.getId(), p.getMarca().getId(), p.getMarca().getNombre(), p.getTitulo(),
                        p.getTexto(), p.getImagen(), p.isActivo(), p.getSecciones().stream().sorted().toList()))
                .toList();
        List<EventoElegible> elegibles = eventos
                .findByFechaFinAfterOrderByFechaInicioAsc(LocalDateTime.now(), PageRequest.of(0, MAX_EVENTOS)).stream()
                .map(e -> new EventoElegible(e.getId(), e.getNombre())).toList();
        return new PanelEmpresa(empresa.getNombre(), empresa.getSitioWeb(), listaMarcas, listaPublicidad, elegibles,
                List.of(Seccion.values()));
    }

    @Transactional
    public Long crearMarca(String username, DatosMarca datos) {
        Empresa empresa = empresaDe(username);
        if (marcas.findByEmpresaIdOrderByNombreAsc(empresa.getId()).size() >= MAX_MARCAS) {
            throw new LimiteAlcanzadoException("Tu empresa alcanzó el máximo de marcas permitidas.");
        }
        Marca marca = marcas.save(completar(new Marca(empresa), datos));
        log.info("Marca creada marca={} empresa={}", marca.getId(), empresa.getId());
        return marca.getId();
    }

    @Transactional
    public void actualizarMarca(String username, Long id, DatosMarca datos) {
        completar(marcaPropia(empresaDe(username), id), datos);
    }

    /** Al eliminar una marca también se elimina su publicidad (en cascada en la base). */
    @Transactional
    public void eliminarMarca(String username, Long id) {
        marcas.delete(marcaPropia(empresaDe(username), id));
        log.info("Marca eliminada marca={}", id);
    }

    @Transactional
    public Long crearPublicidad(String username, DatosPublicidad datos) {
        Empresa empresa = empresaDe(username);
        if (publicidades.countByMarcaEmpresaId(empresa.getId()) >= MAX_PUBLICIDADES) {
            throw new LimiteAlcanzadoException("Tu empresa alcanzó el máximo de publicidades permitidas.");
        }
        Marca marca = marcaPropia(empresa, datos.marcaId());
        Publicidad publicidad = publicidades.save(completar(new Publicidad(marca), marca, datos));
        log.info("Publicidad creada publicidad={} empresa={}", publicidad.getId(), empresa.getId());
        return publicidad.getId();
    }

    @Transactional
    public void actualizarPublicidad(String username, Long id, DatosPublicidad datos) {
        Empresa empresa = empresaDe(username);
        completar(publicidadPropia(empresa, id), marcaPropia(empresa, datos.marcaId()), datos);
    }

    @Transactional
    public void eliminarPublicidad(String username, Long id) {
        publicidades.delete(publicidadPropia(empresaDe(username), id));
        log.info("Publicidad eliminada publicidad={}", id);
    }

    @Transactional
    public void cambiarImagen(String username, Long id, byte[] archivo) {
        Publicidad publicidad = publicidadPropia(empresaDe(username), id);
        ImagenSegura.Imagen imagen = imagenSegura.validarYLimpiar(archivo);
        imagenes.save(new PublicidadImagen(id, imagen.contenido(), imagen.tipo()));
        publicidad.usarImagenSubida();
    }

    private Empresa empresaDe(String username) {
        return empresas.findByUsuarioId(usuarioActual.exigir(username).getId()).orElseThrow(SinPermisoException::new);
    }

    private Marca marcaPropia(Empresa empresa, Long id) {
        return marcas.findByIdAndEmpresaId(id, empresa.getId()).orElseThrow(NoEncontradoException::new);
    }

    private Publicidad publicidadPropia(Empresa empresa, Long id) {
        return publicidades.findByIdAndMarcaEmpresaId(id, empresa.getId()).orElseThrow(NoEncontradoException::new);
    }

    private Marca completar(Marca marca, DatosMarca datos) {
        Set<Long> ids = datos.eventos();
        List<Evento> elegidos = new ArrayList<>(eventos.findAllById(ids));
        if (elegidos.size() != ids.size()) {
            throw new SolicitudInvalidaException("Uno de los eventos elegidos no existe.");
        }
        marca.actualizar(TextoSeguro.limpiar(datos.nombre(), false), TextoSeguro.limpiar(datos.descripcion(), false),
                TextoSeguro.enlace(datos.sitioWeb()), elegidos);
        return marca;
    }

    private static Publicidad completar(Publicidad publicidad, Marca marca, DatosPublicidad datos) {
        publicidad.actualizar(marca, TextoSeguro.limpiar(datos.titulo(), false),
                TextoSeguro.limpiar(datos.texto(), false), datos.activo(), datos.secciones());
        return publicidad;
    }
}
