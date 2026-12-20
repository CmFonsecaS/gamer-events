package cl.duoc.gamerevents.backend;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

/**
 * Pruebas de integración de registro, sesiones, perfil, publicación de eventos y empresas contra MySQL
 * local, con los permisos reales del usuario de la aplicación. Cada prueba se revierte al terminar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CuentasApiTests {

    private static final RequestPostProcessor CSRF = r -> {
        r.setCookies(new Cookie("XSRF-TOKEN", "token-csrf-de-prueba"));
        r.addHeader("X-XSRF-TOKEN", "token-csrf-de-prueba");
        return r;
    };

    @Autowired
    MockMvc mvc;

    @Autowired
    EntityManager em;

    private ResultActions enviar(HttpMethod metodo, String url, String token, String json) throws Exception {
        var r = MockMvcRequestBuilders.request(metodo, url).with(CSRF).contentType(MediaType.APPLICATION_JSON)
                .content(json);
        if (token != null) {
            r.header("Authorization", "Bearer " + token);
        }
        ResultActions resultado = mvc.perform(r);
        // Envía los cambios a MySQL y descarta la caché, como si cada petición fuera una transacción propia.
        em.flush();
        em.clear();
        return resultado;
    }

    private ResultActions leer(String url, String token) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    private String sesion(String usuario, String clave) throws Exception {
        return enviar(HttpMethod.POST, "/login", null,
                "{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String token(String usuario, String clave) throws Exception {
        return JsonPath.read(sesion(usuario, clave), "$.token");
    }

    private static int id(ResultActions r) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static MockMultipartFile png() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB), "png", out);
        return new MockMultipartFile("archivo", "f.png", "image/png", out.toByteArray());
    }

    // ---------- Registro ----------

    private static String cuenta(String extra) {
        return "{\"nombre\":\"Ana\",\"email\":\"ana.eft@example.com\",\"username\":\"ana.eft\","
                + "\"password\":\"Torneo#Final27\"" + extra + "}";
    }

    @Test
    void unJugadorSeRegistraEIniciaSesionConSuCorreo() throws Exception {
        enviar(HttpMethod.POST, "/api/registro", null, cuenta("")).andExpect(status().isCreated());
        String token = token("ana.eft@example.com", "Torneo#Final27");
        leer("/api/perfil", token).andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("ana.eft"))).andExpect(jsonPath("$.rol", is("USER")));
        enviar(HttpMethod.POST, "/api/registro", null, cuenta("")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("ya está en uso")));
    }

    /** El rol enviado por el cliente se ignora o se rechaza, pero nunca se aplica. */
    @Test
    void nadiePuedeRegistrarseComoAdmin() throws Exception {
        enviar(HttpMethod.POST, "/api/registro", null, cuenta(",\"rol\":\"ADMIN\",\"activo\":true"));
        Object admins = em.createQuery("select count(u) from Usuario u where u.username='ana.eft' and u.rol='ADMIN'")
                .getSingleResult();
        org.junit.jupiter.api.Assertions.assertEquals(0L, admins);
    }

    @Test
    void elRegistroExigeCsrfYDatosValidos() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/registro").contentType(MediaType.APPLICATION_JSON)
                .content(cuenta(""))).andExpect(status().isForbidden());
        enviar(HttpMethod.POST, "/api/registro", null, cuenta("").replace("Torneo#Final27", "debil"))
                .andExpect(status().isBadRequest());
        enviar(HttpMethod.POST, "/api/registro", null, cuenta("").replace("ana.eft@example.com", "sin-arroba"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Sesiones ----------

    @Test
    void renovarRotaLosTokensYReutilizarCierraLaSesion() throws Exception {
        String s = sesion("jugador1", "Gamer#2026");
        String r1 = "{\"refreshToken\":\"" + JsonPath.read(s, "$.refreshToken") + "\"}";
        String nueva = enviar(HttpMethod.POST, "/api/sesion/renovar", null, r1).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(nueva, "$.token");
        leer("/api/perfil", token).andExpect(status().isOk());
        enviar(HttpMethod.POST, "/api/sesion/renovar", null, r1).andExpect(status().isUnauthorized());
        leer("/api/perfil", token).andExpect(status().isUnauthorized());
    }

    @Test
    void cerrarSesionInvalidaElJwtDeInmediato() throws Exception {
        String s = sesion("jugador1", "Gamer#2026");
        String token = JsonPath.read(s, "$.token");
        leer("/api/eventos/1", token).andExpect(status().isOk());
        enviar(HttpMethod.POST, "/api/sesion/cerrar", null,
                "{\"refreshToken\":\"" + JsonPath.read(s, "$.refreshToken") + "\"}").andExpect(status().isNoContent());
        leer("/api/eventos/1", token).andExpect(status().isUnauthorized());
    }

    // ---------- Perfil ----------

    private static String perfil(String username) {
        return "{\"username\":\"" + username + "\",\"nombre\":\"Jugador Uno\",\"avatar\":\"ninja\",\"juegos\":[2,12],"
                + "\"avisarEventos\":true,\"avisarComentarios\":false,\"avisarPromociones\":false}";
    }

    @Test
    void elPerfilSeGuardaYCambiarElUsuarioRenuevaLaSesion() throws Exception {
        String token = token("jugador1", "Gamer#2026");
        enviar(HttpMethod.PUT, "/api/perfil", token, perfil("jugador1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion", nullValue()));
        leer("/api/perfil", token).andExpect(jsonPath("$.avatar", is("ninja")))
                .andExpect(jsonPath("$.juegos", contains(2, 12)))
                .andExpect(jsonPath("$.avisos[*].tipo", hasItem("EVENTO")));
        String r = enviar(HttpMethod.PUT, "/api/perfil", token, perfil("renombrado")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        leer("/api/perfil", token).andExpect(status().isUnauthorized());
        String nuevo = JsonPath.read(r, "$.sesion.token");
        leer("/api/perfil", nuevo).andExpect(jsonPath("$.username", is("renombrado")));
        enviar(HttpMethod.PUT, "/api/perfil", nuevo, perfil("jugador2")).andExpect(status().isBadRequest());
    }

    // ---------- Publicación de eventos ----------

    private static String evento(String nombre) {
        LocalDateTime inicio = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.SECONDS);
        return """
                {"nombre":"%s","resumen":"Resumen","descripcion":"Descripción","videojuego":1,"categoria":1,
                 "modalidad":"PRESENCIAL","fechaInicio":"%s","fechaFin":"%s","pais":"Chile","ciudad":"Talca",
                 "direccion":"Calle 1","requisitos":"Ninguno","infoInscripcion":"Gratis","precio":0,"cupos":20,
                 "servicios":{"estacionamiento":true,"locomocionColectiva":true,"comida":false,"alojamiento":false,
                 "detalle":"Metro"},"expositores":[{"nombre":"Kiri","tema":"Final"}],
                 "organizador":{"nombre":"Club","email":"club@example.com"}}"""
                .formatted(nombre, inicio, inicio.plusHours(3));
    }

    @Test
    void unUsuarioPublicaUnEventoConPortadaYSoloElLoElimina() throws Exception {
        String autor = token("jugador1", "Gamer#2026");
        int id = id(enviar(HttpMethod.POST, "/api/eventos", autor, evento("Copa Talca")).andExpect(status().isCreated()));
        leer("/api/eventos/" + id, autor).andExpect(jsonPath("$.publicadoPor", is("jugador1")))
                .andExpect(jsonPath("$.servicios.detalle", is("Metro")))
                .andExpect(jsonPath("$.expositores[0].nombre", is("Kiri")))
                .andExpect(jsonPath("$.imagenPortada", is("/eventos/" + id + "/portada")));
        mvc.perform(get("/api/publico/eventos/" + id + "/portada")).andExpect(status().isNotFound());
        mvc.perform(MockMvcRequestBuilders.multipart("/api/eventos/" + id + "/fotos").file(png())
                .param("descripcion", "Afiche").header("Authorization", "Bearer " + autor).with(CSRF))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/publico/eventos/" + id + "/portada")).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
        mvc.perform(get("/api/publico/inicio")).andExpect(jsonPath("$.recientes[0].nombre", is("Copa Talca")));

        enviar(HttpMethod.DELETE, "/api/eventos/" + id, token("jugador2", "Duoc#Seguro26"), "")
                .andExpect(status().isForbidden());
        enviar(HttpMethod.DELETE, "/api/eventos/" + id, autor, "").andExpect(status().isNoContent());
        leer("/api/eventos/" + id, autor).andExpect(status().isNotFound());
    }

    @Test
    void publicarExigeSesionYDatosCompletos() throws Exception {
        enviar(HttpMethod.POST, "/api/eventos", null, evento("X")).andExpect(status().isUnauthorized());
        enviar(HttpMethod.POST, "/api/eventos", token("jugador1", "Gamer#2026"), "{\"nombre\":\"X\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void soloUnAdminDestacaEventos() throws Exception {
        enviar(HttpMethod.PUT, "/api/eventos/10/destacado", token("jugador1", "Gamer#2026"), "{\"destacado\":true}")
                .andExpect(status().isForbidden());
        enviar(HttpMethod.PUT, "/api/eventos/10/destacado", token("moderador", "Mod#Gamer2026"), "{\"destacado\":true}")
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/publico/inicio")).andExpect(jsonPath("$.destacados[*].id", hasItem(10)));
    }

    // ---------- Empresas ----------

    private static final String MARCA =
            "{\"nombre\":\"Marca EFT\",\"descripcion\":\"Sillas\",\"sitioWeb\":\"https://eft.example\",\"eventos\":[1]}";

    @Test
    void unaEmpresaPublicaEnLaSeccionYElEventoQueElige() throws Exception {
        enviar(HttpMethod.POST, "/api/registro", null, cuenta(",\"empresa\":{\"nombre\":\"EFT SpA\"}"))
                .andExpect(status().isCreated());
        String token = token("ana.eft", "Torneo#Final27");
        int marca = id(enviar(HttpMethod.POST, "/api/empresa/marcas", token, MARCA).andExpect(status().isCreated()));
        String datos = "{\"marcaId\":" + marca + ",\"titulo\":\"Aviso EFT\",\"texto\":\"Texto\",\"activo\":true,"
                + "\"secciones\":[\"BUSQUEDA\",\"EVENTO\"]}";
        int aviso = id(enviar(HttpMethod.POST, "/api/empresa/publicidades", token, datos)
                .andExpect(status().isCreated()));
        mvc.perform(get("/api/publico/publicidad/" + aviso + "/imagen")).andExpect(status().isNotFound());
        mvc.perform(MockMvcRequestBuilders.multipart("/api/empresa/publicidades/" + aviso + "/imagen").file(png())
                .header("Authorization", "Bearer " + token).with(CSRF)).andExpect(status().isNoContent());
        em.flush();
        mvc.perform(get("/api/publico/publicidad/" + aviso + "/imagen")).andExpect(status().isOk());
        mvc.perform(get("/api/publico/publicidad").param("seccion", "BUSQUEDA"))
                .andExpect(jsonPath("$[*].titulo", hasItem("Aviso EFT")));
        mvc.perform(get("/api/publico/publicidad").param("seccion", "INICIO"))
                .andExpect(jsonPath("$[*].titulo", not(hasItem("Aviso EFT"))));
        leer("/api/eventos/1/marcas", token).andExpect(jsonPath("$.marcas[*].nombre", hasItem("Marca EFT")))
                .andExpect(jsonPath("$.publicidad[*].titulo", hasItem("Aviso EFT")));
        leer("/api/eventos/2/marcas", token).andExpect(jsonPath("$.marcas", hasSize(0)));

        enviar(HttpMethod.PUT, "/api/empresa/publicidades/" + aviso, token, datos.replace("true", "false"))
                .andExpect(status().isNoContent());
        leer("/api/empresa", token).andExpect(jsonPath("$.publicidades[0].activo", is(false)));
        enviar(HttpMethod.PUT, "/api/empresa/marcas/" + marca, token, MARCA.replace("Sillas", "Mesas"))
                .andExpect(status().isNoContent());
        enviar(HttpMethod.DELETE, "/api/empresa/publicidades/" + aviso, token, "").andExpect(status().isNoContent());
        enviar(HttpMethod.DELETE, "/api/empresa/marcas/" + marca, token, "").andExpect(status().isNoContent());
        leer("/api/empresa", token).andExpect(jsonPath("$.marcas", hasSize(0)));
    }

    @Test
    void elPanelDeEmpresaRechazaJugadoresYDatosDeOtraEmpresa() throws Exception {
        leer("/api/empresa", token("jugador1", "Gamer#2026")).andExpect(status().isForbidden());
        String token = token("empresa2", "Rival#Brand26");
        // La marca 1 pertenece a empresa1.
        enviar(HttpMethod.PUT, "/api/empresa/marcas/1", token, MARCA).andExpect(status().isNotFound());
        enviar(HttpMethod.DELETE, "/api/empresa/publicidades/1", token, "").andExpect(status().isNotFound());
        String panel = leer("/api/empresa", token).andReturn().getResponse().getContentAsString();
        assertFalse(panel.contains("HyperByte"));
    }
}
