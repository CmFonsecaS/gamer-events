package cl.duoc.gamerevents.backend.perfil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;
import cl.duoc.gamerevents.backend.auth.SesionService;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioActual;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.common.TextoSeguro;
import cl.duoc.gamerevents.backend.comunidad.ComentarioRepository;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.empresa.PublicidadRepository;
import cl.duoc.gamerevents.backend.empresa.Seccion;
import cl.duoc.gamerevents.backend.evento.EventoRepository;
import cl.duoc.gamerevents.backend.evento.Videojuego;
import cl.duoc.gamerevents.backend.evento.VideojuegoRepository;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.Aviso;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.CambiosPerfil;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.PerfilActualizado;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.PerfilDto;

/** Perfil de la cuenta autenticada. Cada usuario solo puede ver y cambiar el suyo. */
@Service
@Transactional(readOnly = true)
public class PerfilService {

    private static final Limit MAX_AVISOS = Limit.of(5);

    private final UsuarioActual usuarioActual;
    private final UsuarioRepository usuarios;
    private final PerfilRepository perfiles;
    private final VideojuegoRepository videojuegos;
    private final EventoRepository eventos;
    private final ComentarioRepository comentarios;
    private final PublicidadRepository publicidad;
    private final SesionService sesiones;

    public PerfilService(UsuarioActual usuarioActual, UsuarioRepository usuarios, PerfilRepository perfiles,
            VideojuegoRepository videojuegos, EventoRepository eventos, ComentarioRepository comentarios,
            PublicidadRepository publicidad, SesionService sesiones) {
        this.usuarioActual = usuarioActual;
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.videojuegos = videojuegos;
        this.eventos = eventos;
        this.comentarios = comentarios;
        this.publicidad = publicidad;
        this.sesiones = sesiones;
    }

    public PerfilDto ver(String username) {
        Usuario yo = usuarioActual.exigir(username);
        Perfil p = perfilDe(yo);
        List<Long> juegos = p.getJuegos().stream().map(Videojuego::getId).sorted().toList();
        return new PerfilDto(yo.getUsername(), yo.getNombre(), yo.getEmail(), yo.getRol(), p.getAvatar(), juegos,
                p.isAvisarEventos(), p.isAvisarComentarios(), p.isAvisarPromociones(), Avatar.codigos(),
                avisos(yo, p, juegos));
    }

    @Transactional
    public PerfilActualizado actualizar(String username, CambiosPerfil cambios) {
        Usuario yo = usuarioActual.exigir(username);
        Avatar avatar = Avatar.desde(cambios.avatar())
                .orElseThrow(() -> new SolicitudInvalidaException("El avatar elegido no existe."));
        Set<Long> idsJuegos = new HashSet<>(cambios.juegos());
        List<Videojuego> juegos = videojuegos.findAllById(idsJuegos);
        if (juegos.size() != idsJuegos.size()) {
            throw new SolicitudInvalidaException("Uno de los videojuegos elegidos no existe.");
        }
        Perfil p = perfilDe(yo);
        p.cambiarAvatar(avatar);
        p.cambiarJuegos(juegos);
        p.cambiarAvisos(cambios.avisarEventos(), cambios.avisarComentarios(), cambios.avisarPromociones());
        perfiles.save(p);
        return new PerfilActualizado(cambiarIdentificacion(yo, cambios));
    }

    /** Devuelve los tokens nuevos si cambió la identificación, o null si quedó igual. */
    private LoginResponse cambiarIdentificacion(Usuario yo, CambiosPerfil cambios) {
        String nombre = TextoSeguro.limpiar(cambios.nombre(), false);
        if (yo.getUsername().equals(cambios.username()) && yo.getNombre().equals(nombre)) {
            return null;
        }
        boolean ocupado = usuarios.findByUsername(cambios.username())
                .filter(u -> !u.getId().equals(yo.getId())).isPresent();
        if (ocupado) {
            throw new SolicitudInvalidaException("Ese nombre de usuario ya está en uso.");
        }
        yo.cambiarIdentificacion(cambios.username(), nombre);
        usuarios.saveAndFlush(yo);
        return sesiones.reiniciar(yo);
    }

    private Perfil perfilDe(Usuario usuario) {
        return perfiles.findById(usuario.getId()).orElseGet(() -> new Perfil(usuario.getId()));
    }

    private List<Aviso> avisos(Usuario yo, Perfil p, List<Long> juegos) {
        List<Aviso> avisos = new ArrayList<>();
        if (p.isAvisarEventos() && !juegos.isEmpty()) {
            eventos.findByVideojuegoIdInAndFechaFinAfterOrderByFechaInicioAsc(juegos, LocalDateTime.now(), MAX_AVISOS)
                    .forEach(e -> avisos.add(new Aviso("EVENTO", e.getNombre(),
                            "Próximo evento de " + e.getVideojuego().getNombre(), e.getId(), e.getFechaInicio())));
        }
        if (p.isAvisarComentarios()) {
            comentarios.findEnEventosDe(yo.getId(), MAX_AVISOS)
                    .forEach(c -> avisos.add(new Aviso("COMENTARIO", c.getEvento().getNombre(),
                            c.getUsuario().getNombre() + " comentó tu evento", c.getEvento().getId(),
                            c.getFechaCreacion())));
        }
        if (p.isAvisarPromociones()) {
            publicidad.findActivasDe(Seccion.INICIO, MAX_AVISOS)
                    .forEach(x -> avisos.add(new Aviso("PROMOCION", x.titulo(), x.texto(), null, null)));
        }
        return avisos;
    }
}
