package cl.duoc.gamerevents.backend;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

/**
 * Pruebas de integración de fotos, videos, comentarios, valoraciones y compartidos contra MySQL local
 * (Docker debe estar levantado). Cada prueba se revierte al terminar, así la base queda igual.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ComunidadApiTests {

    @Autowired
    MockMvc mvc;

    // Las peticiones que cambian datos llevan token CSRF; las pruebas que verifican su ausencia
    // usan MockMvcRequestBuilders directamente.
    // Se envía igual que el frontend: el mismo valor en la cookie XSRF-TOKEN y en el encabezado.
    private static final RequestPostProcessor CSRF = r -> {
        r.setCookies(new Cookie("XSRF-TOKEN", "token-csrf-de-prueba"));
        r.addHeader("X-XSRF-TOKEN", "token-csrf-de-prueba");
        return r;
    };

    private static MockHttpServletRequestBuilder post(String url, Object... vars) {
        return MockMvcRequestBuilders.post(url, vars).with(CSRF);
    }

    private static MockHttpServletRequestBuilder put(String url, Object... vars) {
        return MockMvcRequestBuilders.put(url, vars).with(CSRF);
    }

    private static MockHttpServletRequestBuilder delete(String url, Object... vars) {
        return MockMvcRequestBuilders.delete(url, vars).with(CSRF);
    }

    private static MockMultipartHttpServletRequestBuilder multipart(String url, Object... vars) {
        MockMultipartHttpServletRequestBuilder b = MockMvcRequestBuilders.multipart(url, vars);
        b.with(CSRF);
        return b;
    }

    @Autowired
    JwtEncoder jwtEncoder;

    @Autowired
    JwtDecoder jwtDecoder;

    @Value("${app.jwt.issuer}")
    String issuer;

    private String login(String user, String pass) throws Exception {
        String body = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private String jugador1() throws Exception {
        return login("jugador1", "Gamer#2026");
    }

    private static String json(String campo, String valor) {
        return "{\"" + campo + "\":\"" + valor + "\"}";
    }

    private static byte[] png() throws Exception {
        BufferedImage img = new BufferedImage(40, 30, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    // ---------- Acceso ----------

    @Test
    void sinTokenLasRutasDeComunidadSeRechazan() throws Exception {
        mvc.perform(get("/api/eventos/1/comunidad")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/comunidad/compartidos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/eventos/1/fotos/1")).andExpect(status().isUnauthorized());
        // Las que cambian datos, sin JWT ni token CSRF, se rechazan con 403.
        mvc.perform(MockMvcRequestBuilders.post("/api/eventos/1/comentarios").contentType(MediaType.APPLICATION_JSON)
                .content(json("texto", "hola"))).andExpect(status().isForbidden());
        mvc.perform(MockMvcRequestBuilders.put("/api/eventos/1/valoracion").contentType(MediaType.APPLICATION_JSON)
                .content("{\"puntaje\":5}")).andExpect(status().isForbidden());
        mvc.perform(MockMvcRequestBuilders.delete("/api/eventos/1/comentarios/1")).andExpect(status().isForbidden());
    }

    @Test
    void tokenFalsoEnPeticionQueCambiaDatosResponde401() throws Exception {
        mvc.perform(post("/api/eventos/1/comentarios").header("Authorization", "Bearer x.y.z")
                .contentType(MediaType.APPLICATION_JSON).content(json("texto", "hola")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSoloDeLecturaNoPuedeEscribir() throws Exception {
        String sesionAbierta = jwtDecoder.decode(jugador1().substring(7)).getClaimAsString("sid");
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject("jugador1").claim("sid", sesionAbierta)
                .issuedAt(ahora).expiresAt(ahora.plus(5, ChronoUnit.MINUTES))
                .claim("scope", "eventos.leer").build();
        String soloLectura = "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mvc.perform(get("/api/eventos/1/comunidad").header("Authorization", soloLectura))
                .andExpect(status().isOk());
        mvc.perform(post("/api/eventos/1/comentarios").header("Authorization", soloLectura)
                .contentType(MediaType.APPLICATION_JSON).content(json("texto", "hola")))
                .andExpect(status().isForbidden());
    }

    // ---------- Comentarios ----------

    @Test
    void comentarioSoloLoEliminaSuAutorOUnModerador() throws Exception {
        String autor = jugador1();
        String otro = login("jugador2", "Duoc#Seguro26");
        String moderador = login("moderador", "Mod#Gamer2026");

        String creado = mvc.perform(post("/api/eventos/2/comentarios").header("Authorization", autor)
                        .contentType(MediaType.APPLICATION_JSON).content(json("texto", "Nos vemos en la LAN")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creado, "$.id");

        mvc.perform(get("/api/eventos/2/comunidad").header("Authorization", autor))
                .andExpect(jsonPath("$.comentarios[0].texto", is("Nos vemos en la LAN")))
                .andExpect(jsonPath("$.comentarios[0].puedeEliminar", is(true)));
        mvc.perform(get("/api/eventos/2/comunidad").header("Authorization", otro))
                .andExpect(jsonPath("$.comentarios[0].puedeEliminar", is(false)));

        mvc.perform(delete("/api/eventos/2/comentarios/" + id).header("Authorization", otro))
                .andExpect(status().isForbidden());
        // Un comentario no se puede eliminar indicando otro evento en la ruta.
        mvc.perform(delete("/api/eventos/1/comentarios/" + id).header("Authorization", autor))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/eventos/2/comentarios/" + id).header("Authorization", moderador))
                .andExpect(status().isNoContent());
    }

    @Test
    void comentarioVacioLargoOEnEventoInexistenteSeRechaza() throws Exception {
        String token = jugador1();
        mvc.perform(post("/api/eventos/1/comentarios").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json("texto", "   ")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/eventos/1/comentarios").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json("texto", "x".repeat(501))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/eventos/9999/comentarios").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json("texto", "hola")))
                .andExpect(status().isNotFound());
    }

    // ---------- Valoraciones ----------

    @Test
    void valoracionEsUnaPorUsuarioYSeValidaElRango() throws Exception {
        String token = login("jugador3", "Arena#Pixel26");
        mvc.perform(put("/api/eventos/3/valoracion").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"puntaje\":6}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/eventos/3/valoracion").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"puntaje\":4}"))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/eventos/3/valoracion").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"puntaje\":2}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/eventos/3/comunidad").header("Authorization", token))
                .andExpect(jsonPath("$.valoracion.total", is(1)))
                .andExpect(jsonPath("$.valoracion.miPuntaje", is(2)))
                .andExpect(jsonPath("$.valoracion.promedio", is(2.0)));
    }

    // ---------- Videos ----------

    @Test
    void videoSoloAceptaEnlacesDeYoutubeYGuardaElIdentificador() throws Exception {
        String token = jugador1();
        for (String malo : new String[] {"javascript:alert(1)", "https://youtube.com.evil.example/watch?v=dQw4w9WgXcQ",
                "http://www.youtube.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com/watch?v=<script>",
                "https://evil.example/?u=https://youtu.be/dQw4w9WgXcQ"}) {
            mvc.perform(post("/api/eventos/4/videos").header("Authorization", token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"url\":\"" + malo + "\",\"titulo\":\"Final\"}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/eventos/4/videos").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"https://youtu.be/dQw4w9WgXcQ?si=abc\",\"titulo\":\"Final 2025\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/eventos/4/comunidad").header("Authorization", token))
                .andExpect(jsonPath("$.videos[*].youtubeId", hasItem("dQw4w9WgXcQ")));
    }

    // ---------- Fotos ----------

    @Test
    void fotoValidaSeGuardaRecodificadaYSeEntregaConSuTipo() throws Exception {
        String token = jugador1();
        // PNG válido con HTML agregado al final (archivo "políglota"): tras recodificar no queda el HTML.
        byte[] original = png();
        byte[] conHtml = new byte[original.length + 30];
        System.arraycopy(original, 0, conHtml, 0, original.length);
        System.arraycopy("<script>alert(1)</script>     ".getBytes(StandardCharsets.US_ASCII), 0, conHtml,
                original.length, 30);

        String creado = mvc.perform(multipart("/api/eventos/5/fotos")
                        .file(new MockMultipartFile("archivo", "foto.png", "image/png", conHtml))
                        .param("descripcion", "Zona retro").header("Authorization", token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creado, "$.id");

        byte[] guardada = mvc.perform(get("/api/eventos/5/fotos/" + id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn().getResponse().getContentAsByteArray();
        assertFalse(new String(guardada, StandardCharsets.ISO_8859_1).contains("<script>"));

        mvc.perform(get("/api/eventos/5").header("Authorization", token))
                .andExpect(jsonPath("$.fotos[-1].subida", is(true)))
                .andExpect(jsonPath("$.fotos[-1].autor", is("Jugador Uno")));
        // La foto no se puede pedir desde otro evento.
        mvc.perform(get("/api/eventos/1/fotos/" + id).header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void archivosQueNoSonImagenJpgOPngSeRechazan() throws Exception {
        String token = jugador1();
        byte[][] malos = {
            "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8),
            "<svg xmlns=\"http://www.w3.org/2000/svg\" onload=\"alert(1)\"/>".getBytes(StandardCharsets.UTF_8),
            {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3}, // firma PNG con contenido corrupto
        };
        for (byte[] malo : malos) {
            mvc.perform(multipart("/api/eventos/5/fotos")
                            .file(new MockMultipartFile("archivo", "foto.png", "image/png", malo))
                            .param("descripcion", "x").header("Authorization", token))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string(not(containsString("Exception"))));
        }
    }

    // ---------- Compartir ----------

    @Test
    void eventoCompartidoApareceEnElMuro() throws Exception {
        String token = login("jugador3", "Arena#Pixel26");
        mvc.perform(post("/api/eventos/7/compartidos").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json("mensaje", "¿Quién va a Buenos Aires?")))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/comunidad/compartidos").header("Authorization", token))
                .andExpect(jsonPath("$[0].eventoId", is(7)))
                .andExpect(jsonPath("$[0].autor", is("Jugador Tres")))
                .andExpect(jsonPath("$[0].mensaje", is("¿Quién va a Buenos Aires?")));
        mvc.perform(post("/api/eventos/7/compartidos").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json("mensaje", "x".repeat(281))))
                .andExpect(status().isBadRequest());
    }
}
