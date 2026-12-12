package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ComentarioDto;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.CompartidoDto;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ComunidadEvento;
import cl.duoc.gamerevents.backend.evento.Evento;
import cl.duoc.gamerevents.backend.evento.EventoFoto;
import cl.duoc.gamerevents.backend.evento.EventoFotoRepository;
import cl.duoc.gamerevents.backend.evento.EventoRepository;
import cl.duoc.gamerevents.backend.evento.FotoContenido;

class ComunidadServiceTests {

    private static final long EVENTO = 1L;
    private static final String VIDEO = "https://youtu.be/dQw4w9WgXcQ";

    private final EventoRepository eventos = mock(EventoRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final EventoFotoRepository fotos = mock(EventoFotoRepository.class);
    private final EventoVideoRepository videos = mock(EventoVideoRepository.class);
    private final ComentarioRepository comentarios = mock(ComentarioRepository.class);
    private final ValoracionRepository valoraciones = mock(ValoracionRepository.class);
    private final CompartidoRepository compartidos = mock(CompartidoRepository.class);
    private final ImagenSegura imagenes = mock(ImagenSegura.class);
    private final ComunidadService service = new ComunidadService(eventos, usuarios, fotos, videos, comentarios,
            valoraciones, compartidos, imagenes);

    private final Evento evento = Datos.evento(EVENTO);
    private final Usuario ana = Datos.usuario(10L, "ana", "USER", true);
    private final Usuario benja = Datos.usuario(11L, "benja", "USER", true);

    @BeforeEach
    void preparar() {
        when(eventos.findById(EVENTO)).thenReturn(Optional.of(evento));
        registrar(ana);
        registrar(benja);
        registrar(Datos.usuario(12L, "admin", "ADMIN", true));
        registrar(Datos.usuario(13L, "inactiva", "USER", false));
        when(comentarios.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 100L));
        when(videos.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 101L));
        when(fotos.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 102L));
        when(compartidos.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 103L));
        when(imagenes.validarYLimpiar(any())).thenReturn(new ImagenSegura.Imagen(new byte[] {7}, "image/png"));
    }

    private void registrar(Usuario u) {
        when(usuarios.findByUsername(u.getUsername())).thenReturn(Optional.of(u));
    }

    private Comentario comentarioDe(Usuario autor) {
        Comentario c = Datos.con(new Comentario(evento, autor, "Hola"), "id", 50L);
        when(comentarios.findById(50L)).thenReturn(Optional.of(c));
        return c;
    }

    private String textoGuardado() {
        ArgumentCaptor<Comentario> c = ArgumentCaptor.forClass(Comentario.class);
        verify(comentarios).save(c.capture());
        return c.getValue().getTexto();
    }

    // ---------- Lectura ----------

    private ComunidadEvento comunidadVistaPor(String username) {
        when(comentarios.findByEventoIdOrderByFechaCreacionDescIdDesc(EVENTO)).thenReturn(List.of(
                new Comentario(evento, ana, "De Ana"), new Comentario(evento, benja, "De Benja")));
        when(videos.findByEventoIdOrderByIdAsc(EVENTO))
                .thenReturn(List.of(new EventoVideo(evento, ana, "dQw4w9WgXcQ", "Tráiler")));
        when(valoraciones.resumen(EVENTO)).thenReturn(new ResumenValoracion(4.26, 3L));
        when(valoraciones.findById(new Valoracion.Clave(EVENTO, 10L)))
                .thenReturn(Optional.of(new Valoracion(new Valoracion.Clave(EVENTO, 10L), 4)));
        when(compartidos.countByEventoId(EVENTO)).thenReturn(2L);
        return service.deEvento(EVENTO, username);
    }

    @ParameterizedTest
    @CsvSource({"ana,true,false", "benja,false,true", "admin,true,true"})
    void cadaPersonaSoloPuedeEliminarLoSuyoSalvoElModerador(String quien, boolean deAna, boolean deBenja) {
        List<ComentarioDto> lista = comunidadVistaPor(quien).comentarios();
        assertEquals(List.of(deAna, deBenja), lista.stream().map(ComentarioDto::puedeEliminar).toList());
    }

    @Test
    void muestraPromedioRedondeadoVideosYVecesCompartido() {
        ComunidadEvento c = comunidadVistaPor("ana");
        assertEquals(4.3, c.valoracion().promedio());
        assertEquals(3, c.valoracion().total());
        assertEquals(4, c.valoracion().miPuntaje());
        assertEquals("dQw4w9WgXcQ", c.videos().get(0).youtubeId());
        assertEquals(2, c.vecesCompartido());
        assertNull(comunidadVistaPor("benja").valoracion().miPuntaje());
    }

    @Test
    void sinValoracionesNoHayPromedio() {
        when(valoraciones.resumen(EVENTO)).thenReturn(new ResumenValoracion(null, 0L));
        assertNull(service.deEvento(EVENTO, "ana").valoracion().promedio());
    }

    @Test
    void elMuroMuestraEventoYAutor() {
        when(compartidos.findAllByOrderByFechaCreacionDescIdDesc(any()))
                .thenReturn(List.of(new Compartido(evento, ana, "¿Quién va?")));
        CompartidoDto c = service.muro().get(0);
        assertEquals("Copa Andes", c.evento());
        assertEquals("Valorant", c.videojuego());
        assertEquals("Nombre de ana", c.autor());
        assertEquals("¿Quién va?", c.mensaje());
    }

    @Test
    void entregaLaFotoGuardada() {
        Optional<FotoContenido> foto = Optional.of(new FotoContenido(new byte[] {1}, "image/png"));
        when(fotos.findContenido(EVENTO, 5L)).thenReturn(foto);
        assertEquals(foto, service.fotoSubida(EVENTO, 5L));
    }

    // ---------- Reglas comunes ----------

    @Test
    void eventoInexistente() {
        assertThrows(NoEncontradoException.class, () -> service.comentar(99L, "ana", "Hola"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"inactiva", "noexiste"})
    void unaCuentaInactivaOInexistenteNoPuedeParticipar(String username) {
        assertThrows(SinPermisoException.class, () -> service.comentar(EVENTO, username, "Hola"));
        verify(comentarios, never()).save(any());
    }

    // ---------- Fotos y videos ----------

    @Test
    void guardaLaImagenYaLimpiaAlFinalDeLaGaleria() {
        when(fotos.maxOrden(EVENTO)).thenReturn(3);
        assertEquals(102L, service.agregarFoto(EVENTO, "ana", new byte[] {1}, "Mi\nfoto"));
        ArgumentCaptor<EventoFoto> f = ArgumentCaptor.forClass(EventoFoto.class);
        verify(fotos).save(f.capture());
        assertEquals("image/png", f.getValue().getTipoContenido());
        assertEquals("Mi foto", f.getValue().getDescripcion());
        assertEquals(4, f.getValue().getOrden());
    }

    @Test
    void respetaElMaximoDeFotosYVideos() {
        when(fotos.countByEventoId(EVENTO)).thenReturn((long) ComunidadService.MAX_FOTOS_POR_EVENTO);
        when(videos.countByEventoId(EVENTO)).thenReturn((long) ComunidadService.MAX_VIDEOS_POR_EVENTO);
        byte[] datos = {1};
        assertThrows(LimiteAlcanzadoException.class, () -> service.agregarFoto(EVENTO, "ana", datos, "Foto"));
        assertThrows(LimiteAlcanzadoException.class, () -> service.agregarVideo(EVENTO, "ana", VIDEO, "Video"));
        verify(imagenes, never()).validarYLimpiar(any());
    }

    @Test
    void guardaSoloElIdentificadorDelVideo() {
        assertEquals(101L, service.agregarVideo(EVENTO, "ana", VIDEO, "Tráiler"));
        ArgumentCaptor<EventoVideo> v = ArgumentCaptor.forClass(EventoVideo.class);
        verify(videos).save(v.capture());
        assertEquals("dQw4w9WgXcQ", v.getValue().getYoutubeId());
    }

    @Test
    void rechazaVideosDeOtrosSitios() {
        assertThrows(SolicitudInvalidaException.class,
                () -> service.agregarVideo(EVENTO, "ana", "https://evil.example/x", "Video"));
    }

    // ---------- Comentarios ----------

    /** Se acepta cualquier idioma o escritura: el texto se guarda tal como lo escribió la persona. */
    @ParameterizedTest
    @ValueSource(strings = {"¡Qué buen evento, ñandú!", "Küme antü, peñi", "素晴らしい大会", "بطولة رائعة", "Vamos 🎮🔥",
            "<b>5 < 6</b>"})
    void conservaElTextoEnCualquierIdioma(String texto) {
        assertEquals(100L, service.comentar(EVENTO, "ana", texto));
        assertEquals(texto, textoGuardado());
    }

    @Test
    void quitaCaracteresDeControlYSaltosSobrantes() {
        service.comentar(EVENTO, "ana", "  uno\r\n\r\n\r\n\r\ndos\rtres\u0007  ");
        assertEquals("uno\n\ndos\ntres", textoGuardado());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  \u0007 "})
    void rechazaComentariosSinTexto(String texto) {
        assertThrows(SolicitudInvalidaException.class, () -> service.comentar(EVENTO, "ana", texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana", "admin"})
    void elAutorYElModeradorPuedenEliminar(String username) {
        Comentario c = comentarioDe(ana);
        service.eliminarComentario(EVENTO, 50L, username);
        verify(comentarios).delete(c);
    }

    @Test
    void nadieMasPuedeEliminarUnComentario() {
        comentarioDe(ana);
        assertThrows(SinPermisoException.class, () -> service.eliminarComentario(EVENTO, 50L, "benja"));
        verify(comentarios, never()).delete(any());
    }

    @Test
    void noEliminaUnComentarioDeOtroEventoOInexistente() {
        comentarioDe(ana);
        assertThrows(NoEncontradoException.class, () -> service.eliminarComentario(2L, 50L, "ana"));
        assertThrows(NoEncontradoException.class, () -> service.eliminarComentario(EVENTO, 51L, "ana"));
    }

    // ---------- Valoraciones y compartidos ----------

    /** Una persona, un voto: valorar otra vez cambia el voto anterior en lugar de sumar otro. */
    @Test
    void valorarDeNuevoReemplazaElVotoAnterior() {
        Valoracion.Clave clave = new Valoracion.Clave(EVENTO, 10L);
        when(valoraciones.findById(clave)).thenReturn(Optional.empty());
        service.valorar(EVENTO, "ana", 2);
        ArgumentCaptor<Valoracion> v = ArgumentCaptor.forClass(Valoracion.class);
        verify(valoraciones).save(v.capture());
        when(valoraciones.findById(clave)).thenReturn(Optional.of(v.getValue()));
        service.valorar(EVENTO, "ana", 5);
        assertEquals(5, v.getValue().getPuntaje());
        verify(valoraciones).save(any());
    }

    @ParameterizedTest
    @CsvSource(value = {"NULO,NULO", "'  ',NULO", "' Vamos ',Vamos"}, nullValues = "NULO")
    void elMensajeAlCompartirEsOpcional(String mensaje, String esperado) {
        assertEquals(103L, service.compartir(EVENTO, "ana", mensaje));
        ArgumentCaptor<Compartido> c = ArgumentCaptor.forClass(Compartido.class);
        verify(compartidos).save(c.capture());
        assertEquals(esperado, c.getValue().getMensaje());
    }
}
