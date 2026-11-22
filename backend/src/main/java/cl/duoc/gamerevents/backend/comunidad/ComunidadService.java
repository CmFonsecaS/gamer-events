package cl.duoc.gamerevents.backend.comunidad;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.common.LogSeguro;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ComentarioDto;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.CompartidoDto;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ComunidadEvento;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ValoracionDto;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.VideoDto;
import cl.duoc.gamerevents.backend.evento.Evento;
import cl.duoc.gamerevents.backend.evento.EventoFoto;
import cl.duoc.gamerevents.backend.evento.EventoFotoRepository;
import cl.duoc.gamerevents.backend.evento.EventoRepository;
import cl.duoc.gamerevents.backend.evento.FotoContenido;

/**
 * Fachada de las funciones de comunidad: fotos y videos de los eventos, comentarios, valoraciones y
 * eventos compartidos. El usuario siempre se obtiene del JWT validado (nunca de los datos enviados),
 * y se vuelve a comprobar en la base de datos que exista y esté activo.
 */
@Service
@Transactional(readOnly = true)
public class ComunidadService {

    private static final Logger log = LoggerFactory.getLogger(ComunidadService.class);

    static final int MAX_FOTOS_POR_EVENTO = 30;
    static final int MAX_VIDEOS_POR_EVENTO = 20;
    private static final int MAX_MURO = 30;

    private final EventoRepository eventos;
    private final UsuarioRepository usuarios;
    private final EventoFotoRepository fotos;
    private final EventoVideoRepository videos;
    private final ComentarioRepository comentarios;
    private final ValoracionRepository valoraciones;
    private final CompartidoRepository compartidos;
    private final ImagenSegura imagenSegura;

    public ComunidadService(EventoRepository eventos, UsuarioRepository usuarios, EventoFotoRepository fotos,
            EventoVideoRepository videos, ComentarioRepository comentarios, ValoracionRepository valoraciones,
            CompartidoRepository compartidos, ImagenSegura imagenSegura) {
        this.eventos = eventos;
        this.usuarios = usuarios;
        this.fotos = fotos;
        this.videos = videos;
        this.comentarios = comentarios;
        this.valoraciones = valoraciones;
        this.compartidos = compartidos;
        this.imagenSegura = imagenSegura;
    }

    // ---------- Lectura ----------

    public ComunidadEvento deEvento(Long eventoId, String username) {
        exigirEvento(eventoId);
        Usuario yo = usuarioActivo(username);
        boolean esAdmin = "ADMIN".equals(yo.getRol());

        List<ComentarioDto> lista = comentarios.findByEventoIdOrderByFechaCreacionDescIdDesc(eventoId).stream()
                .map(c -> new ComentarioDto(c.getId(), c.getUsuario().getNombre(), c.getTexto(), c.getFechaCreacion(),
                        esAdmin || c.getUsuario().getId().equals(yo.getId())))
                .toList();
        List<VideoDto> listaVideos = videos.findByEventoIdOrderByIdAsc(eventoId).stream()
                .map(v -> new VideoDto(v.getId(), v.getYoutubeId(), v.getTitulo(), v.getUsuario().getNombre()))
                .toList();
        ResumenValoracion resumen = valoraciones.resumen(eventoId);
        Integer miPuntaje = valoraciones.findById(new Valoracion.Clave(eventoId, yo.getId()))
                .map(Valoracion::getPuntaje).orElse(null);
        Double promedio = resumen.promedio() == null ? null : Math.round(resumen.promedio() * 10) / 10.0;

        return new ComunidadEvento(lista, listaVideos, new ValoracionDto(promedio, resumen.total(), miPuntaje),
                compartidos.countByEventoId(eventoId));
    }

    public Optional<FotoContenido> fotoSubida(Long eventoId, Long fotoId) {
        return fotos.findContenido(eventoId, fotoId);
    }

    public List<CompartidoDto> muro() {
        return compartidos.findAllByOrderByFechaCreacionDescIdDesc(PageRequest.of(0, MAX_MURO)).stream()
                .map(c -> new CompartidoDto(c.getId(), c.getEvento().getId(), c.getEvento().getNombre(),
                        c.getEvento().getVideojuego().getNombre(), c.getEvento().getImagenPortada(),
                        c.getUsuario().getNombre(), c.getMensaje(), c.getFechaCreacion()))
                .toList();
    }

    // ---------- Escritura ----------

    @Transactional
    public Long agregarFoto(Long eventoId, String username, byte[] archivo, String descripcion) {
        Evento evento = exigirEvento(eventoId);
        Usuario yo = usuarioActivo(username);
        if (fotos.countByEventoId(eventoId) >= MAX_FOTOS_POR_EVENTO) {
            throw new LimiteAlcanzadoException("Este evento alcanzó el máximo de fotos permitidas.");
        }
        ImagenSegura.Imagen imagen = imagenSegura.validarYLimpiar(archivo);
        EventoFoto foto = fotos.save(new EventoFoto(evento, yo, imagen.contenido(), imagen.tipo(),
                textoLimpio(descripcion, false), fotos.maxOrden(eventoId) + 1));
        log.info("Foto agregada evento={} foto={} usuario={}", eventoId, foto.getId(), LogSeguro.limpiar(username));
        return foto.getId();
    }

    @Transactional
    public Long agregarVideo(Long eventoId, String username, String url, String titulo) {
        Evento evento = exigirEvento(eventoId);
        Usuario yo = usuarioActivo(username);
        String youtubeId = YoutubeUrl.extraerId(url).orElseThrow(() -> new SolicitudInvalidaException(
                "Ingresa un enlace válido de YouTube (https://www.youtube.com/watch?v=... o https://youtu.be/...)."));
        if (videos.countByEventoId(eventoId) >= MAX_VIDEOS_POR_EVENTO) {
            throw new LimiteAlcanzadoException("Este evento alcanzó el máximo de videos permitidos.");
        }
        EventoVideo video = videos.save(new EventoVideo(evento, yo, youtubeId, textoLimpio(titulo, false)));
        log.info("Video agregado evento={} video={} usuario={}", eventoId, video.getId(), LogSeguro.limpiar(username));
        return video.getId();
    }

    @Transactional
    public Long comentar(Long eventoId, String username, String texto) {
        Evento evento = exigirEvento(eventoId);
        Usuario yo = usuarioActivo(username);
        Comentario c = comentarios.save(new Comentario(evento, yo, textoLimpio(texto, true)));
        log.info("Comentario creado evento={} comentario={} usuario={}", eventoId, c.getId(),
                LogSeguro.limpiar(username));
        return c.getId();
    }

    /** Solo el autor del comentario o un ADMIN pueden eliminarlo. */
    @Transactional
    public void eliminarComentario(Long eventoId, Long comentarioId, String username) {
        Usuario yo = usuarioActivo(username);
        Comentario c = comentarios.findById(comentarioId)
                .filter(x -> x.getEvento().getId().equals(eventoId))
                .orElseThrow(NoEncontradoException::new);
        boolean esAutor = c.getUsuario().getId().equals(yo.getId());
        if (!esAutor && !"ADMIN".equals(yo.getRol())) {
            log.warn("Intento de eliminar comentario ajeno comentario={} usuario={}", comentarioId,
                    LogSeguro.limpiar(username));
            throw new SinPermisoException();
        }
        comentarios.delete(c);
        log.info("Comentario eliminado evento={} comentario={} usuario={}", eventoId, comentarioId,
                LogSeguro.limpiar(username));
    }

    @Transactional
    public void valorar(Long eventoId, String username, int puntaje) {
        exigirEvento(eventoId);
        Usuario yo = usuarioActivo(username);
        Valoracion.Clave clave = new Valoracion.Clave(eventoId, yo.getId());
        valoraciones.findById(clave).ifPresentOrElse(
                v -> v.cambiarPuntaje(puntaje),
                () -> valoraciones.save(new Valoracion(clave, puntaje)));
        log.info("Valoración evento={} puntaje={} usuario={}", eventoId, puntaje, LogSeguro.limpiar(username));
    }

    @Transactional
    public Long compartir(Long eventoId, String username, String mensaje) {
        Evento evento = exigirEvento(eventoId);
        Usuario yo = usuarioActivo(username);
        String limpio = mensaje == null || mensaje.isBlank() ? null : textoLimpio(mensaje, true);
        Compartido c = compartidos.save(new Compartido(evento, yo, limpio));
        log.info("Evento compartido evento={} usuario={}", eventoId, LogSeguro.limpiar(username));
        return c.getId();
    }

    // ---------- Apoyo ----------

    private Evento exigirEvento(Long eventoId) {
        return eventos.findById(eventoId).orElseThrow(NoEncontradoException::new);
    }

    private Usuario usuarioActivo(String username) {
        return usuarios.findByUsername(username).filter(Usuario::isActivo).orElseThrow(SinPermisoException::new);
    }

    /**
     * Quita caracteres de control (se permiten saltos de línea si multilinea es true) y espacios sobrantes.
     * El texto se guarda tal cual lo escribió el usuario: el escape HTML lo hace Thymeleaf al mostrarlo.
     */
    static String textoLimpio(String texto, boolean multilinea) {
        if (texto == null) {
            throw new SolicitudInvalidaException("El texto es obligatorio.");
        }
        String normalizado = texto.replace("\r\n", "\n").replace('\r', '\n');
        String limpio = multilinea
                ? normalizado.replaceAll("[\\p{Cntrl}&&[^\n]]", "").replaceAll("\n{3,}", "\n\n")
                : normalizado.replaceAll("\\p{Cntrl}", " ");
        limpio = limpio.strip();
        if (limpio.isEmpty()) {
            throw new SolicitudInvalidaException("El texto es obligatorio.");
        }
        return limpio;
    }
}
