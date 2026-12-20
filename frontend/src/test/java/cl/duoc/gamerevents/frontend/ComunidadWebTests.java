package cl.duoc.gamerevents.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.ApiModels.Comentario;
import cl.duoc.gamerevents.frontend.api.ApiModels.Compartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.ComunidadEvento;
import cl.duoc.gamerevents.frontend.api.ApiModels.EventoDetalle;
import cl.duoc.gamerevents.frontend.api.ApiModels.Foto;
import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaValoracion;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoComentario;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoCompartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.Organizador;
import cl.duoc.gamerevents.frontend.api.ApiModels.Valoracion;
import cl.duoc.gamerevents.frontend.api.ApiModels.Video;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;

/**
 * Pruebas de las funciones de comunidad con el backend simulado: acceso privado, CSRF, escape de
 * contenido de otros usuarios, validación de archivos y enlaces para redes sociales.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ComunidadWebTests {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 18, 10, 0);
    private static final String TOKEN = "token-de-prueba";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    private static UsernamePasswordAuthenticationToken sesion() {
        UsuarioSesion u = new UsuarioSesion("jugador1", "Jugador Uno", "USER", TOKEN, Instant.now().plusSeconds(600), "r");
        return UsernamePasswordAuthenticationToken.authenticated(u, null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @BeforeEach
    void datos() {
        EventoDetalle e = new EventoDetalle(1L, "Copa Andes & <Amigos>", "Resumen", "Descripción", "Valorant", "FPS",
                "Torneo", "PRESENCIAL", FECHA, FECHA.plusHours(8), "Chile", "Santiago", "Dirección", null,
                new Organizador("Org", "org@example.com", null), "Requisitos", "Inscripción", 0, 100, 40,
                "/img/eventos/copa-andes-valorant.svg",
                List.of(new Foto(10L, "/img/eventos/copa-andes-valorant-1.svg", "Foto del sitio", null, false),
                        new Foto(46L, null, "Foto subida", "Jugador Dos", true)),
                null, List.of(), null, false);
        when(backend.detalle(1L, TOKEN)).thenReturn(e);
        when(backend.comunidad(1L, TOKEN)).thenReturn(new ComunidadEvento(
                List.of(new Comentario(5L, "Jugador Dos", "<script>alert('xss')</script>", FECHA, false),
                        new Comentario(6L, "Jugador Uno", "Mi comentario", FECHA, true)),
                List.of(new Video(1L, "dQw4w9WgXcQ", "Final", "Jugador Uno")),
                new Valoracion(4.5, 2, 5), 3));
    }

    // ---------- Acceso ----------

    @Test
    void accionesDeComunidadSinSesionRedirigenAlLogin() throws Exception {
        mvc.perform(get("/comunidad")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/eventos/1/fotos/46")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/eventos/1/comentarios").param("texto", "hola").with(csrf()))
                .andExpect(redirectedUrl("/login"));
        verify(backend, never()).comentar(anyLong(), any(), anyString());
    }

    @Test
    void formulariosSinTokenCsrfSonRechazados() throws Exception {
        for (String ruta : new String[] {"/eventos/1/comentarios", "/eventos/1/valoracion", "/eventos/1/videos",
                "/eventos/1/compartir", "/eventos/1/comentarios/5/eliminar"}) {
            mvc.perform(post(ruta).param("texto", "x").param("puntaje", "5").with(authentication(sesion())))
                    .andExpect(status().isForbidden());
        }
        verify(backend, never()).comentar(anyLong(), any(), anyString());
        verify(backend, never()).valorar(anyLong(), any(), anyString());
        verify(backend, never()).eliminarComentario(anyLong(), anyLong(), anyString());
    }

    // ---------- Detalle con comunidad ----------

    @Test
    void detalleMuestraComunidadYEscapaElContenidoDeLosUsuarios() throws Exception {
        mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert('xss')</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(containsString("/eventos/1/fotos/46")))
                .andExpect(content().string(containsString("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ")))
                .andExpect(content().string(containsString("/eventos/1/comentarios/6/eliminar")))
                .andExpect(content().string(not(containsString("/eventos/1/comentarios/5/eliminar"))))
                .andExpect(content().string(containsString("4,5")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString(TOKEN))));
    }

    @Test
    void enlacesDeRedesSocialesVanCodificados() throws Exception {
        mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andExpect(content().string(containsString("https://wa.me/?text=")))
                .andExpect(content().string(containsString("https://www.facebook.com/sharer/sharer.php?u=http%3A%2F%2Flocalhost%3A8090%2Feventos%2F1")))
                .andExpect(content().string(containsString("Copa%20Andes%20%26%20%3CAmigos%3E")))
                .andExpect(content().string(containsString("rel=\"noopener noreferrer\"")));
    }

    @Test
    void cspPermiteSoloElReproductorDeYoutube() throws Exception {
        mvc.perform(get("/eventos/1").with(authentication(sesion())))
                .andExpect(header().string("Content-Security-Policy",
                        containsString("frame-src https://www.youtube-nocookie.com;")));
    }

    // ---------- Acciones ----------

    @Test
    void comentarioValidoSeEnviaConElTokenDeLaSesion() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "Nos vemos ahí").with(csrf())
                        .with(authentication(sesion())))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("ok", "Comentario publicado."));
        verify(backend).comentar(1L, new NuevoComentario("Nos vemos ahí"), TOKEN);
    }

    @Test
    void comentarioVacioNoLlegaAlBackend() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "  ").with(csrf()).with(authentication(sesion())))
                .andExpect(flash().attribute("error", "Escribe un comentario."));
        verify(backend, never()).comentar(anyLong(), any(), anyString());
    }

    @Test
    void valoracionFueraDeRangoNoLlegaAlBackend() throws Exception {
        mvc.perform(post("/eventos/1/valoracion").param("puntaje", "9").with(csrf()).with(authentication(sesion())))
                .andExpect(flash().attribute("error", "Elige de 1 a 5 estrellas."));
        verify(backend, never()).valorar(anyLong(), any(), anyString());
        mvc.perform(post("/eventos/1/valoracion").param("puntaje", "4").with(csrf()).with(authentication(sesion())))
                .andExpect(flash().attribute("ok", "¡Gracias por tu valoración!"));
        verify(backend).valorar(1L, new NuevaValoracion(4), TOKEN);
    }

    @Test
    void rechazoDelBackendSeMuestraComoMensaje() throws Exception {
        doThrow(new AccionRechazadaException("No tienes permiso para realizar esta acción."))
                .when(backend).eliminarComentario(1L, 5L, TOKEN);
        mvc.perform(post("/eventos/1/comentarios/5/eliminar").with(csrf()).with(authentication(sesion())))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "No tienes permiso para realizar esta acción."));
    }

    @Test
    void compartirPublicaEnElMuro() throws Exception {
        mvc.perform(post("/eventos/1/compartir").param("mensaje", "¿Quién va?").with(csrf())
                        .with(authentication(sesion())))
                .andExpect(redirectedUrl("/eventos/1#compartir"));
        verify(backend).compartir(1L, new NuevoCompartido("¿Quién va?"), TOKEN);
    }

    @Test
    void muroMuestraLosEventosCompartidosEscapados() throws Exception {
        when(backend.muro(TOKEN)).thenReturn(new Compartido[] {new Compartido(1L, 5L, "Pixel Fest", "Multijuego",
                "/img/eventos/pixel-fest-santiago.svg", "Jugador Tres", "<b>hola</b>", FECHA)});
        mvc.perform(get("/comunidad").with(authentication(sesion())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pixel Fest")))
                .andExpect(content().string(containsString("&lt;b&gt;hola&lt;/b&gt;")));
    }

    // ---------- Fotos ----------

    @Test
    void fotoQueNoEsJpgOPngNoLlegaAlBackend() throws Exception {
        MockMultipartFile svg = new MockMultipartFile("archivo", "x.svg", "image/svg+xml",
                "<svg onload=\"alert(1)\"/>".getBytes());
        mvc.perform(multipart("/eventos/1/fotos").file(svg).param("descripcion", "x").with(csrf())
                        .with(authentication(sesion())))
                .andExpect(redirectedUrl("/eventos/1#fotos"))
                .andExpect(flash().attribute("error", "Solo se aceptan imágenes JPG o PNG."));
        MockMultipartFile grande = new MockMultipartFile("archivo", "x.png", "image/png", new byte[3 * 1024 * 1024 + 1]);
        mvc.perform(multipart("/eventos/1/fotos").file(grande).param("descripcion", "x").with(csrf())
                        .with(authentication(sesion())))
                .andExpect(flash().attribute("error", "La imagen supera el tamaño máximo de 3 MB."));
        verify(backend, never()).subirFoto(anyLong(), any(), anyString(), anyString(), anyString());
    }

    @Test
    void fotoValidaSeEnviaAlBackend() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G'};
        mvc.perform(multipart("/eventos/1/fotos").file(new MockMultipartFile("archivo", "f.png", "image/png", png))
                        .param("descripcion", "Final").with(csrf()).with(authentication(sesion())))
                .andExpect(flash().attribute("ok", "Foto agregada al evento."));
        verify(backend).subirFoto(eq(1L), eq(png), eq("foto"), eq("Final"), eq(TOKEN));
    }

    @Test
    void fotoSubidaSeEntregaSoloSiEsImagen() throws Exception {
        when(backend.foto(1L, 46L, TOKEN)).thenReturn(new Imagen(new byte[] {1, 2}, "image/png"));
        mvc.perform(get("/eventos/1/fotos/46").with(authentication(sesion())))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        when(backend.foto(1L, 47L, TOKEN)).thenReturn(new Imagen(new byte[] {1, 2}, "text/html"));
        mvc.perform(get("/eventos/1/fotos/47").with(authentication(sesion())))
                .andExpect(status().isNotFound());
    }
}
