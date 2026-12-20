package cl.duoc.gamerevents.backend.evento;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioActual;
import cl.duoc.gamerevents.backend.common.TextoSeguro;
import cl.duoc.gamerevents.backend.comunidad.LimiteAlcanzadoException;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.NuevoEvento;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.NuevoOrganizador;

/** Publicación de eventos por usuarios registrados, y moderación (eliminar y destacar). */
@Service
public class PublicacionService {

    private static final Logger log = LoggerFactory.getLogger(PublicacionService.class);

    static final int MAX_EVENTOS_POR_DIA = 10;

    private final UsuarioActual usuarioActual;
    private final EventoRepository eventos;
    private final VideojuegoRepository videojuegos;
    private final CategoriaRepository categorias;
    private final OrganizadorRepository organizadores;

    public PublicacionService(UsuarioActual usuarioActual, EventoRepository eventos,
            VideojuegoRepository videojuegos, CategoriaRepository categorias, OrganizadorRepository organizadores) {
        this.usuarioActual = usuarioActual;
        this.eventos = eventos;
        this.videojuegos = videojuegos;
        this.categorias = categorias;
        this.organizadores = organizadores;
    }

    @Transactional
    public Long publicar(String username, NuevoEvento datos) {
        Usuario yo = usuarioActual.exigir(username);
        LocalDateTime ahora = LocalDateTime.now();
        exigirFechasYLugar(datos, ahora);
        if (eventos.countByUsuarioIdAndFechaPublicacionAfter(yo.getId(), ahora.minusDays(1)) >= MAX_EVENTOS_POR_DIA) {
            throw new LimiteAlcanzadoException("Alcanzaste el máximo de eventos que puedes publicar por día.");
        }
        Videojuego videojuego = videojuegos.findById(datos.videojuego())
                .orElseThrow(() -> new SolicitudInvalidaException("El videojuego elegido no existe."));
        Categoria categoria = categorias.findById(datos.categoria())
                .orElseThrow(() -> new SolicitudInvalidaException("La categoría elegida no existe."));
        NuevoOrganizador o = datos.organizador();
        Organizador organizador = organizadores.save(new Organizador(TextoSeguro.limpiar(o.nombre(), false),
                o.email().trim(), TextoSeguro.enlace(o.sitioWeb())));
        Evento evento = eventos.save(new Evento(datos, videojuego, categoria, organizador, yo));
        log.info("Evento publicado evento={} usuarioId={}", evento.getId(), yo.getId());
        return evento.getId();
    }

    /** Solo quien publicó el evento o un ADMIN pueden eliminarlo. */
    @Transactional
    public void eliminar(Long eventoId, String username) {
        Usuario yo = usuarioActual.exigir(username);
        Evento evento = eventos.findById(eventoId).orElseThrow(NoEncontradoException::new);
        boolean esAutor = evento.getUsuario() != null && evento.getUsuario().getId().equals(yo.getId());
        if (!esAutor && !Usuario.ROL_ADMIN.equals(yo.getRol())) {
            log.warn("Intento de eliminar evento ajeno evento={} usuarioId={}", eventoId, yo.getId());
            throw new SinPermisoException();
        }
        eventos.eliminarPorId(eventoId);
        log.info("Evento eliminado evento={} usuarioId={}", eventoId, yo.getId());
    }

    @Transactional
    public void destacar(Long eventoId, boolean destacado) {
        eventos.findById(eventoId).orElseThrow(NoEncontradoException::new).destacar(destacado);
        log.info("Evento destacado={} evento={}", destacado, eventoId);
    }

    private static void exigirFechasYLugar(NuevoEvento d, LocalDateTime ahora) {
        if (!d.fechaInicio().isAfter(ahora)) {
            throw new SolicitudInvalidaException("La fecha de inicio debe ser futura.");
        }
        if (d.fechaFin().isBefore(d.fechaInicio())) {
            throw new SolicitudInvalidaException("La fecha de término no puede ser anterior al inicio.");
        }
        if (d.modalidad() == Modalidad.PRESENCIAL && TextoSeguro.opcional(d.direccion()) == null) {
            throw new SolicitudInvalidaException("Un evento presencial necesita una dirección.");
        }
        if (d.modalidad() == Modalidad.ONLINE && TextoSeguro.enlace(d.enlaceAcceso()) == null) {
            throw new SolicitudInvalidaException("Un evento online necesita un enlace de acceso.");
        }
    }
}
