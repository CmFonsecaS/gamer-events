package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;

import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ComunidadEvento;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.Creado;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevaValoracion;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoComentario;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoCompartido;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoVideo;
import cl.duoc.gamerevents.backend.evento.FotoContenido;

/** El controlador siempre actúa en nombre del usuario del token, nunca de un dato enviado. */
class ComunidadControllerTests {

    private final ComunidadService service = mock(ComunidadService.class);
    private final ComunidadController controller = new ComunidadController(service);
    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("jugador1").build();

    @Test
    void entregaLaComunidadYElMuro() {
        ComunidadEvento datos = new ComunidadEvento(List.of(), List.of(), null, 0);
        when(service.deEvento(1L, "jugador1")).thenReturn(datos);
        when(service.muro()).thenReturn(List.of());
        assertSame(datos, controller.comunidad(1L, jwt));
        assertEquals(List.of(), controller.muro());
    }

    @Test
    void laFotoSeEntregaConSuTipoYSinCachePublica() {
        when(service.fotoSubida(1L, 2L)).thenReturn(Optional.of(new FotoContenido(new byte[] {1}, "image/png")));
        var r = controller.foto(1L, 2L);
        assertEquals(MediaType.IMAGE_PNG, r.getHeaders().getContentType());
        assertEquals("nosniff", r.getHeaders().getFirst("X-Content-Type-Options"));
        assertEquals("max-age=600, private", r.getHeaders().getCacheControl());
        assertArrayEquals(new byte[] {1}, r.getBody());
    }

    @Test
    void fotoInexistente() {
        when(service.fotoSubida(1L, 2L)).thenReturn(Optional.empty());
        assertThrows(NoEncontradoException.class, () -> controller.foto(1L, 2L));
    }

    @Test
    void subeUnaFotoDentroDelLimite() throws IOException {
        byte[] datos = {1, 2, 3};
        when(service.agregarFoto(1L, "jugador1", datos, "Foto")).thenReturn(9L);
        assertEquals(new Creado(9L), controller.subirFoto(1L, jwt, new MockMultipartFile("archivo", datos), "Foto"));
    }

    @Test
    void unaFotoDemasiadoGrandeNoLlegaAlServicio() {
        var archivo = new MockMultipartFile("archivo", new byte[ImagenSegura.MAX_BYTES + 1]);
        assertThrows(SolicitudInvalidaException.class, () -> controller.subirFoto(1L, jwt, archivo, "Foto"));
        verifyNoInteractions(service);
    }

    @Test
    void accionesDeEscrituraUsanElUsuarioDelToken() {
        when(service.agregarVideo(1L, "jugador1", "url", "Título")).thenReturn(2L);
        when(service.comentar(1L, "jugador1", "Hola")).thenReturn(3L);
        when(service.compartir(1L, "jugador1", "Vamos")).thenReturn(4L);
        assertEquals(2L, controller.agregarVideo(1L, jwt, new NuevoVideo("url", "Título")).id());
        assertEquals(3L, controller.comentar(1L, jwt, new NuevoComentario("Hola")).id());
        assertEquals(4L, controller.compartir(1L, jwt, new NuevoCompartido("Vamos")).id());
        controller.valorar(1L, jwt, new NuevaValoracion(5));
        controller.eliminarComentario(1L, 3L, jwt);
        verify(service).valorar(1L, "jugador1", 5);
        verify(service).eliminarComentario(1L, 3L, "jugador1");
    }
}
