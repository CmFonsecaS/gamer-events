package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.ApiModels.Compartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaValoracion;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoComentario;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoCompartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoVideo;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.SesionExpiradaException;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.ComentarioForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.CompartirForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.FotoForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.ValoracionForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.VideoForm;

class ComunidadWebControllerTests {

    private static final FotoForm FOTO = new FotoForm("Mi foto");

    private final BackendClient backend = mock(BackendClient.class);
    private final ComunidadWebController controller = new ComunidadWebController(backend);
    private final RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
    private final BindingResult sinErrores = new BeanPropertyBindingResult(new Object(), "form");
    private final UsuarioSesion ana = new UsuarioSesion("ana", "Ana", "USER", "jwt", Instant.now().plusSeconds(60));

    private static MockMultipartFile archivo(String tipo, int bytes) {
        return new MockMultipartFile("archivo", "foto", tipo, new byte[bytes]);
    }

    private Object aviso(String clave) {
        return flash.getFlashAttributes().get(clave);
    }

    @Test
    void muestraElMuro() {
        when(backend.muro("jwt")).thenReturn(new Compartido[0]);
        var model = new ExtendedModelMap();
        assertEquals("comunidad", controller.muro(ana, model));
        assertEquals(List.of(), model.get("compartidos"));
    }

    @Test
    void sinSesionVigenteNoHayAcceso() {
        var model = new ExtendedModelMap();
        UsuarioSesion vencida = new UsuarioSesion("ana", "Ana", "USER", "jwt", Instant.now().minusSeconds(1));
        assertThrows(SesionExpiradaException.class, () -> controller.muro(null, model));
        assertThrows(SesionExpiradaException.class, () -> controller.muro(vencida, model));
        verifyNoInteractions(backend);
    }

    @Test
    void entregaSoloImagenes() {
        when(backend.foto(1, 2, "jwt")).thenReturn(new Imagen(new byte[] {1}, "image/png"));
        var r = controller.foto(1, 2, ana);
        assertEquals(MediaType.IMAGE_PNG, r.getHeaders().getContentType());
        assertArrayEquals(new byte[] {1}, r.getBody());
        Imagen[] noValidas = {new Imagen(null, "image/png"), new Imagen(new byte[] {1}, null),
                new Imagen(new byte[] {1}, "text/html")};
        for (Imagen img : noValidas) {
            when(backend.foto(1, 2, "jwt")).thenReturn(img);
            assertThrows(ResponseStatusException.class, () -> controller.foto(1, 2, ana));
        }
    }

    @Test
    void cadaAccionLlegaAlBackendYVuelveASuSeccion() {
        assertEquals("redirect:/eventos/1#comentarios",
                controller.comentar(1, new ComentarioForm("Hola"), sinErrores, ana, flash));
        verify(backend).comentar(1, new NuevoComentario("Hola"), "jwt");
        assertEquals("Comentario publicado.", aviso("ok"));
        assertEquals("redirect:/eventos/1#comentarios", controller.eliminarComentario(1, 5, ana, flash));
        verify(backend).eliminarComentario(1, 5, "jwt");
        assertEquals("redirect:/eventos/1#valoracion",
                controller.valorar(1, new ValoracionForm(1), sinErrores, ana, flash));
        verify(backend).valorar(1, new NuevaValoracion(1), "jwt");
        assertEquals("redirect:/eventos/1#videos",
                controller.agregarVideo(1, new VideoForm(" url ", "Tráiler"), sinErrores, ana, flash));
        verify(backend).agregarVideo(1, new NuevoVideo("url", "Tráiler"), "jwt");
        assertEquals("redirect:/eventos/1#compartir",
                controller.compartir(1, new CompartirForm("Vamos"), sinErrores, ana, flash));
        verify(backend).compartir(1, new NuevoCompartido("Vamos"), "jwt");
    }

    @Test
    void unFormularioInvalidoNoLlegaAlBackend() {
        BindingResult conErrores = new BeanPropertyBindingResult(new Object(), "form");
        conErrores.addError(new ObjectError("form", "Escribe un comentario."));
        controller.comentar(1, new ComentarioForm(""), conErrores, ana, flash);
        assertEquals("Escribe un comentario.", aviso("error"));
        controller.subirFoto(1, new FotoForm(""), conErrores, null, ana, flash);
        assertEquals("Escribe un comentario.", aviso("error"));
        verifyNoInteractions(backend);
    }

    @Test
    void siElBackendRechazaSeMuestraElMotivo() {
        doThrow(new AccionRechazadaException("Máximo de videos.")).when(backend).agregarVideo(anyLong(), any(), any());
        controller.agregarVideo(1, new VideoForm("url", "Tráiler"), sinErrores, ana, flash);
        assertEquals("Máximo de videos.", aviso("error"));
        assertNull(aviso("ok"));
    }

    @Test
    void subeUnaFoto() {
        assertEquals("redirect:/eventos/1#fotos",
                controller.subirFoto(1, FOTO, sinErrores, archivo("image/png", 3), ana, flash));
        verify(backend).subirFoto(1, new byte[3], "foto", "Mi foto", "jwt");
        assertEquals("Foto agregada al evento.", aviso("ok"));
    }

    @Test
    void siElArchivoNoSePuedeLeerSeAvisa() {
        var danado = new MockMultipartFile("archivo", "foto", "image/png", new byte[3]) {
            @Override
            public byte[] getBytes() throws IOException {
                throw new IOException("disco");
            }
        };
        controller.subirFoto(1, FOTO, sinErrores, danado, ana, flash);
        assertEquals("No se pudo leer la imagen. Inténtalo nuevamente.", aviso("error"));
    }

    @Test
    void revisaElArchivoAntesDeEnviarlo() {
        controller.subirFoto(1, FOTO, sinErrores, null, ana, flash);
        assertEquals("Selecciona una imagen JPG o PNG.", aviso("error"));
        verifyNoInteractions(backend);
        assertEquals("Selecciona una imagen JPG o PNG.",
                ComunidadWebController.problemaConArchivo(archivo("image/png", 0)));
        assertEquals("La imagen supera el tamaño máximo de 3 MB.", ComunidadWebController
                .problemaConArchivo(archivo("image/png", (int) ComunidadWebController.MAX_BYTES_FOTO + 1)));
        assertEquals("Solo se aceptan imágenes JPG o PNG.",
                ComunidadWebController.problemaConArchivo(archivo("image/gif", 3)));
        assertEquals("Solo se aceptan imágenes JPG o PNG.",
                ComunidadWebController.problemaConArchivo(archivo(null, 3)));
        assertNull(ComunidadWebController.problemaConArchivo(archivo("image/jpeg", 3)));
    }
}
