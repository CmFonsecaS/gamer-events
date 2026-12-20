package cl.duoc.gamerevents.frontend.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.server.ResponseStatusException;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import cl.duoc.gamerevents.frontend.api.ApiModels.CambiosPerfil;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosEmpresa;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosMarca;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosPublicidad;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaCuenta;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoEvento;
import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaValoracion;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoComentario;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoCompartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoVideo;
import cl.duoc.gamerevents.frontend.web.BusquedaForm;

/**
 * Prueba la comunicación real por HTTP: un servidor local hace de backend, guarda la última petición
 * recibida y responde lo que indica cada prueba.
 */
class BackendClientTests {

    private static final String TOKEN = "jwt-de-prueba";
    private static final String JSON = "application/json";
    private static final String PROBLEMA = "application/problem+json";

    private static final String EVENTO =
            "{\"id\":1,\"nombre\":\"Copa\",\"precio\":0,\"cupos\":100,\"inscritos\":40,\"destacado\":false}";

    private HttpServer servidor;
    private BackendClient cliente;

    private int estado = 200;
    private String tipo = JSON;
    private byte[] respuesta = new byte[0];

    private String metodo;
    private String uri;
    private Headers encabezados;
    private String cuerpo;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", this::atender);
        servidor.start();
        cliente = new BackendClient("http://" + servidor.getAddress().getAddress().getHostAddress() + ":"
                + servidor.getAddress().getPort());
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    private void atender(HttpExchange x) throws IOException {
        metodo = x.getRequestMethod();
        uri = x.getRequestURI().toString();
        encabezados = x.getRequestHeaders();
        cuerpo = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (tipo != null) {
            x.getResponseHeaders().set("Content-Type", tipo);
        }
        x.sendResponseHeaders(estado, respuesta.length == 0 ? -1 : respuesta.length);
        if (respuesta.length > 0) {
            x.getResponseBody().write(respuesta);
        }
        x.close();
    }

    private void responder(int nuevoEstado, String nuevoTipo, String texto) {
        estado = nuevoEstado;
        tipo = nuevoTipo;
        respuesta = texto.getBytes(StandardCharsets.UTF_8);
    }

    private void comprobarPeticion(String metodoEsperado, String uriEsperada) {
        assertEquals(metodoEsperado, metodo);
        assertEquals(uriEsperada, uri);
    }

    private void comprobarJwtYCsrf() {
        assertEquals("Bearer " + TOKEN, encabezados.getFirst("Authorization"));
        String csrf = encabezados.getFirst("X-XSRF-TOKEN");
        assertTrue(csrf.length() >= 43);
        assertEquals("XSRF-TOKEN=" + csrf, encabezados.getFirst("Cookie"));
    }

    // ---------- Login ----------

    @Test
    void loginCorrecto() {
        responder(200, JSON, """
                {"token":"abc","tipo":"Bearer","expiraEnSegundos":1800,"nombre":"Ana","rol":"USER"}""");
        var r = cliente.login("ana", "clave");
        assertEquals("abc", r.token());
        assertEquals(1800, r.expiraEnSegundos());
        comprobarPeticion("POST", "/login");
        assertTrue(cuerpo.contains("\"username\":\"ana\""));
        // El token CSRF es distinto en cada petición.
        String primero = encabezados.getFirst("X-XSRF-TOKEN");
        cliente.login("ana", "clave");
        assertNotEquals(primero, encabezados.getFirst("X-XSRF-TOKEN"));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401})
    void loginRechazado(int codigo) {
        responder(codigo, PROBLEMA, "{\"detail\":\"x\"}");
        assertThrows(BadCredentialsException.class, () -> cliente.login("ana", "mala"));
    }

    @Test
    void loginBloqueado() {
        responder(429, PROBLEMA, "{}");
        assertThrows(LockedException.class, () -> cliente.login("ana", "mala"));
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 500})
    void loginConErrorDelBackend(int codigo) {
        responder(codigo, PROBLEMA, "{}");
        assertThrows(BackendNoDisponibleException.class, () -> cliente.login("ana", "clave"));
    }

    // ---------- API pública ----------

    @Test
    void inicioYFiltrosSonPublicosYNoEnvianCredenciales() {
        responder(200, JSON, "{\"proximos\":[" + EVENTO + "],\"destacados\":[]}");
        assertEquals("Copa", cliente.inicio().proximos().get(0).nombre());
        comprobarPeticion("GET", "/api/publico/inicio");
        assertFalse(encabezados.containsKey("Authorization"));
        assertFalse(encabezados.containsKey("X-XSRF-TOKEN"));
        responder(200, JSON, "{\"paises\":[\"Chile\",\"Perú\"]}");
        assertEquals("Perú", cliente.filtros().paises().get(1));
        comprobarPeticion("GET", "/api/publico/filtros");
    }

    @Test
    void laBusquedaSoloEnviaLosFiltrosConValor() {
        responder(200, JSON, "[" + EVENTO + "]");
        BusquedaForm f = new BusquedaForm();
        f.setNombre("  ");
        f.setVideojuego(3L);
        f.setDesde(LocalDate.of(2026, 12, 1));
        assertEquals("Copa", cliente.buscar(f)[0].nombre());
        comprobarPeticion("GET", "/api/publico/eventos?videojuego=3&desde=2026-12-01");
    }

    @Test
    void unTextoNoPuedeAgregarParametrosALaConsulta() {
        responder(200, JSON, "[]");
        BusquedaForm f = new BusquedaForm();
        f.setNombre("a&modalidad=ONLINE{x}");
        cliente.buscar(f);
        comprobarPeticion("GET", "/api/publico/eventos?nombre=a%26modalidad%3DONLINE%7Bx%7D");
    }

    @Test
    void siElBackendFallaSeInformaComoNoDisponible() {
        responder(500, JSON, "{}");
        assertThrows(BackendNoDisponibleException.class, () -> cliente.inicio());
        assertThrows(BackendNoDisponibleException.class, () -> cliente.detalle(1, TOKEN));
    }

    @Test
    void siElBackendEstaApagadoSeInformaComoNoDisponible() {
        servidor.stop(0);
        assertThrows(BackendNoDisponibleException.class, () -> cliente.filtros());
        assertThrows(BackendNoDisponibleException.class, () -> cliente.login("ana", "clave"));
    }

    // ---------- Sesión, registro e imágenes públicas ----------

    @Test
    void renovarEntregaTokensNuevosOVacio() {
        responder(200, JSON, "{\"token\":\"nuevo\",\"expiraEnSegundos\":900,\"refreshToken\":\"s.2\"}");
        assertEquals("nuevo", cliente.renovar("s.1").orElseThrow().token());
        comprobarPeticion("POST", "/api/sesion/renovar");
        assertEquals("{\"refreshToken\":\"s.1\"}", cuerpo);
        responder(401, PROBLEMA, "{}");
        assertTrue(cliente.renovar("s.1").isEmpty());
        responder(500, PROBLEMA, "{}");
        assertThrows(BackendNoDisponibleException.class, () -> cliente.renovar("s.1"));
    }

    @Test
    void cerrarSesionYRegistrar() {
        estado = 204;
        cliente.cerrarSesion("s.1");
        comprobarPeticion("POST", "/api/sesion/cerrar");
        cliente.registrar(new NuevaCuenta("Ana", "ana@example.com", "ana", "clave", new DatosEmpresa("SpA", null)));
        comprobarPeticion("POST", "/api/registro");
        assertTrue(cuerpo.contains("\"empresa\":{\"nombre\":\"SpA\""));
        assertFalse(encabezados.containsKey("Authorization"));
        responder(400, PROBLEMA, "{\"detail\":\"Ya existe.\"}");
        NuevaCuenta repetida = new NuevaCuenta("Ana", "ana@example.com", "ana", "clave", null);
        assertEquals("Ya existe.",
                assertThrows(AccionRechazadaException.class, () -> cliente.registrar(repetida)).getMessage());
    }

    @Test
    void publicidadEImagenesPublicas() {
        responder(200, JSON, "[{\"titulo\":\"Oferta\"}]");
        assertEquals("Oferta", cliente.publicidad("INICIO").get(0).titulo());
        comprobarPeticion("GET", "/api/publico/publicidad?seccion=INICIO");
        responder(200, "image/png", "datos");
        assertEquals("image/png", cliente.portada(4).orElseThrow().tipo());
        comprobarPeticion("GET", "/api/publico/eventos/4/portada");
        assertTrue(cliente.imagenPublicidad(5).isPresent());
        comprobarPeticion("GET", "/api/publico/publicidad/5/imagen");
        responder(404, PROBLEMA, "{}");
        assertTrue(cliente.portada(4).isEmpty());
        responder(500, PROBLEMA, "{}");
        assertThrows(BackendNoDisponibleException.class, () -> cliente.portada(4));
    }

    // ---------- Perfil, publicación y empresa ----------

    @Test
    void perfilYPublicacion() {
        responder(200, JSON, "{\"username\":\"ana\",\"avisarEventos\":true,\"avisarComentarios\":false,"
                + "\"avisarPromociones\":false}");
        assertEquals("ana", cliente.perfil(TOKEN).username());
        comprobarPeticion("GET", "/api/perfil");
        responder(200, JSON, "{\"sesion\":null}");
        assertNull(cliente.actualizarPerfil(
                new CambiosPerfil("ana", "Ana", "robot", List.of(1L), true, false, false), TOKEN).sesion());
        comprobarPeticion("PUT", "/api/perfil");
        comprobarJwtYCsrf();
        responder(201, JSON, "{\"id\":77}");
        NuevoEvento evento = new NuevoEvento("Copa", "R", "D", 1L, 2L, "ONLINE", LocalDateTime.of(2027, 1, 2, 10, 0),
                LocalDateTime.of(2027, 1, 2, 12, 0), "Chile", "Talca", null, "https://a.example", "Q", "I", 0, 10,
                null, List.of(), null);
        assertEquals(77, cliente.publicar(evento, TOKEN));
        comprobarPeticion("POST", "/api/eventos");
        assertTrue(cuerpo.contains("\"fechaInicio\":\"2027-01-02T10:00:00\""));
        responder(200, JSON, "{\"marcas\":[{\"nombre\":\"Tienda\"}]}");
        assertEquals("Tienda", cliente.presencia(1, TOKEN).marcas().get(0).nombre());
        comprobarPeticion("GET", "/api/eventos/1/marcas");
        responder(204, JSON, "");
        cliente.destacar(1, true, TOKEN);
        comprobarPeticion("PUT", "/api/eventos/1/destacado");
        cliente.eliminarEvento(1, TOKEN);
        comprobarPeticion("DELETE", "/api/eventos/1");
    }

    @Test
    void panelDeEmpresa() {
        responder(200, JSON, "{\"nombre\":\"Gamer Brands\"}");
        assertEquals("Gamer Brands", cliente.empresa(TOKEN).nombre());
        comprobarPeticion("GET", "/api/empresa");
        responder(204, JSON, "");
        DatosMarca marca = new DatosMarca("Tienda", "D", null, List.of(1L));
        cliente.guardarMarca(null, marca, TOKEN);
        comprobarPeticion("POST", "/api/empresa/marcas");
        cliente.guardarMarca(2L, marca, TOKEN);
        comprobarPeticion("PUT", "/api/empresa/marcas/2");
        cliente.eliminarMarca(2, TOKEN);
        comprobarPeticion("DELETE", "/api/empresa/marcas/2");
        DatosPublicidad publicidad = new DatosPublicidad(2L, "T", "X", true, List.of("INICIO"));
        cliente.guardarPublicidad(null, publicidad, TOKEN);
        comprobarPeticion("POST", "/api/empresa/publicidades");
        cliente.guardarPublicidad(3L, publicidad, TOKEN);
        comprobarPeticion("PUT", "/api/empresa/publicidades/3");
        cliente.subirImagenPublicidad(3, "bytes".getBytes(), TOKEN);
        comprobarPeticion("POST", "/api/empresa/publicidades/3/imagen");
        comprobarJwtYCsrf();
        cliente.eliminarPublicidad(3, TOKEN);
        comprobarPeticion("DELETE", "/api/empresa/publicidades/3");
    }

    // ---------- API privada ----------

    @Test
    void lasConsultasPrivadasEnvianElJwt() {
        responder(200, JSON, EVENTO);
        assertEquals("Copa", cliente.detalle(1, TOKEN).nombre());
        comprobarPeticion("GET", "/api/eventos/1");
        assertEquals("Bearer " + TOKEN, encabezados.getFirst("Authorization"));
        responder(200, JSON, "{\"vecesCompartido\":4}");
        assertEquals(4, cliente.comunidad(1, TOKEN).vecesCompartido());
        comprobarPeticion("GET", "/api/eventos/1/comunidad");
        responder(200, JSON, "[{\"id\":7,\"autor\":\"Ana\"}]");
        assertEquals("Ana", cliente.muro(TOKEN)[0].autor());
        comprobarPeticion("GET", "/api/comunidad/compartidos");
    }

    @Test
    void descargaUnaFoto() {
        responder(200, "image/png", "datos");
        Imagen img = cliente.foto(1, 2, TOKEN);
        assertEquals("image/png", img.tipo());
        assertArrayEquals("datos".getBytes(), img.contenido());
        comprobarPeticion("GET", "/api/eventos/1/fotos/2");
        tipo = null;
        assertNull(cliente.foto(1, 2, TOKEN).tipo());
    }

    @Test
    void lasAccionesEnvianJwtYTokenCsrf() {
        estado = 201;
        cliente.agregarVideo(1, new NuevoVideo("https://youtu.be/dQw4w9WgXcQ", "Tráiler"), TOKEN);
        comprobarPeticion("POST", "/api/eventos/1/videos");
        comprobarJwtYCsrf();
        cliente.comentar(1, new NuevoComentario("¡Qué buen evento! 🎮"), TOKEN);
        comprobarPeticion("POST", "/api/eventos/1/comentarios");
        assertTrue(cuerpo.contains("¡Qué buen evento! 🎮"));
        cliente.compartir(1, new NuevoCompartido("Vamos"), TOKEN);
        comprobarPeticion("POST", "/api/eventos/1/compartidos");
        estado = 204;
        cliente.valorar(1, new NuevaValoracion(5), TOKEN);
        comprobarPeticion("PUT", "/api/eventos/1/valoracion");
        assertEquals("{\"puntaje\":5}", cuerpo);
        cliente.eliminarComentario(1, 9, TOKEN);
        comprobarPeticion("DELETE", "/api/eventos/1/comentarios/9");
        comprobarJwtYCsrf();
    }

    @Test
    void subeUnaFotoConSuDescripcion() {
        estado = 201;
        cliente.subirFoto(1, "bytes-de-la-foto".getBytes(), "foto", "Mi foto", TOKEN);
        comprobarPeticion("POST", "/api/eventos/1/fotos");
        comprobarJwtYCsrf();
        assertTrue(encabezados.getFirst("Content-Type").startsWith("multipart/form-data"));
        assertTrue(cuerpo.contains("bytes-de-la-foto"));
        assertTrue(cuerpo.contains("filename=\"foto\""));
        assertTrue(cuerpo.contains("Mi foto"));
    }

    // ---------- Errores de la API privada ----------

    private String mensajeRechazo() {
        NuevoComentario c = new NuevoComentario("x");
        return assertThrows(AccionRechazadaException.class, () -> cliente.comentar(1, c, TOKEN)).getMessage();
    }

    @Test
    void jwtRechazadoORecursoInexistente() {
        responder(401, PROBLEMA, "{}");
        assertThrows(SesionExpiradaException.class, () -> cliente.detalle(1, TOKEN));
        responder(404, PROBLEMA, "{}");
        var e = assertThrows(ResponseStatusException.class, () -> cliente.detalle(99, TOKEN));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @ParameterizedTest
    @CsvSource({"400", "409", "413"})
    void muestraElMotivoQueEntregaElBackend(int codigo) {
        responder(codigo, PROBLEMA, "{\"detail\":\"Motivo para el usuario.\"}");
        assertEquals("Motivo para el usuario.", mensajeRechazo());
    }

    @Test
    void sinPermisoUsaUnMensajeFijo() {
        responder(403, PROBLEMA, "{\"detail\":\"detalle interno\"}");
        assertEquals("No tienes permiso para realizar esta acción.", mensajeRechazo());
    }

    @Test
    void unaRespuestaInesperadaUsaElMensajeGenerico() {
        String generico = "No se pudo completar la acción. Revisa los datos e inténtalo nuevamente.";
        responder(400, "text/html", "<h1>Error</h1>");
        assertEquals(generico, mensajeRechazo());
        responder(400, PROBLEMA, "{\"detail\":\"" + "x".repeat(201) + "\"}");
        assertEquals(generico, mensajeRechazo());
        responder(400, PROBLEMA, "{\"title\":\"sin detalle\"}");
        assertEquals(generico, mensajeRechazo());
        responder(400, PROBLEMA, "null");
        assertEquals(generico, mensajeRechazo());
    }
}
