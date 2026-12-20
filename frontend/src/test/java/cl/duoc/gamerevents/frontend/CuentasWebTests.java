package cl.duoc.gamerevents.frontend;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.ApiModels.AvisoPerfil;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosMarca;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosPublicidad;
import cl.duoc.gamerevents.frontend.api.ApiModels.Filtros;
import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;
import cl.duoc.gamerevents.frontend.api.ApiModels.Marca;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaCuenta;
import cl.duoc.gamerevents.frontend.api.ApiModels.Opcion;
import cl.duoc.gamerevents.frontend.api.ApiModels.PanelEmpresa;
import cl.duoc.gamerevents.frontend.api.ApiModels.Perfil;
import cl.duoc.gamerevents.frontend.api.ApiModels.PerfilActualizado;
import cl.duoc.gamerevents.frontend.api.ApiModels.PublicidadEmpresa;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;

/** Registro, perfil, publicación de eventos y panel de empresa, con el backend simulado. */
@SpringBootTest
@AutoConfigureMockMvc
class CuentasWebTests {

    private static final String TOKEN = "token-de-prueba";
    private static final String RECHAZO = "Motivo del backend.";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    private static RequestPostProcessor como(String rol) {
        UsuarioSesion u = new UsuarioSesion("ana", "Ana", rol, TOKEN, Instant.now().plusSeconds(600), "s.1");
        return authentication(UsernamePasswordAuthenticationToken.authenticated(u, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    private static MockMultipartFile imagen(String campo, String tipo) {
        return new MockMultipartFile(campo, "f", tipo, new byte[] {1});
    }

    @BeforeEach
    void datos() {
        when(backend.filtros()).thenReturn(new Filtros(List.of(new Opcion(1L, "Valorant"), new Opcion(2L, "Tekken")),
                List.of(new Opcion(2L, "Torneo")), List.of(), List.of(), List.of()));
    }

    // ---------- Registro ----------

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B cuenta(B r) {
        return r.param("nombre", "Ana").param("email", "ana@example.com").param("username", "ana")
                .param("password", "Torneo#Final27").param("confirmacion", "Torneo#Final27").with(csrf());
    }

    @Test
    void registrarUnJugadorNoEnviaDatosDeEmpresa() throws Exception {
        mvc.perform(cuenta(post("/registro")).param("empresa", "Colada"))
                .andExpect(redirectedUrl("/login?registrado"));
        ArgumentCaptor<NuevaCuenta> c = ArgumentCaptor.forClass(NuevaCuenta.class);
        verify(backend).registrar(c.capture());
        assertEquals("ana@example.com", c.getValue().email());
        assertNull(c.getValue().empresa());
    }

    @Test
    void registrarUnaEmpresa() throws Exception {
        mvc.perform(cuenta(post("/registro/empresa"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Escribe el nombre de la empresa.")));
        mvc.perform(cuenta(post("/registro/empresa")).param("empresa", " ")).andExpect(status().isOk());
        verify(backend, never()).registrar(any());
        mvc.perform(cuenta(post("/registro/empresa")).param("empresa", "SpA"))
                .andExpect(redirectedUrl("/login?registrado"));
    }

    @Test
    void siElRegistroFallaConservaLosDatosPeroNoLasClaves() throws Exception {
        doThrow(new AccionRechazadaException(RECHAZO)).when(backend).registrar(any());
        mvc.perform(cuenta(post("/registro"))).andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString(RECHAZO), containsString("ana@example.com"),
                        not(containsString("Torneo#Final27")))));
        mvc.perform(post("/registro").param("nombre", "<b>x</b>").param("password", "a").param("confirmacion", "b")
                .with(csrf())).andExpect(content().string(allOf(containsString("Las contraseñas no coinciden."),
                        not(containsString("<b>x</b>")))));
    }

    @Test
    void registrarExigeCsrf() throws Exception {
        mvc.perform(post("/registro")).andExpect(status().isForbidden());
    }

    // ---------- Perfil ----------

    private void conPerfil() {
        when(backend.perfil(TOKEN)).thenReturn(new Perfil("ana", "Ana", "ana@example.com", "USER", "robot",
                List.of(1L), true, false, false, List.of("robot", "ninja"),
                List.of(new AvisoPerfil("EVENTO", "Copa", "Próximo evento", 5L, LocalDateTime.of(2027, 1, 1, 10, 0)),
                        new AvisoPerfil("PROMOCION", "Oferta", "20%", null, null))));
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B perfil(B r) {
        return r.param("username", "ana").param("nombre", "Ana").param("avatar", "ninja")
                .param("avisarEventos", "true").with(csrf()).with(como("USER"));
    }

    @Test
    void elPerfilMuestraOpcionesYNotificaciones() throws Exception {
        conPerfil();
        mvc.perform(get("/perfil").with(como("USER"))).andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("/img/avatares/robot.svg"),
                        containsString("Tekken"), containsString("/eventos/5"), containsString("Oferta"))));
    }

    @Test
    void guardarElPerfil() throws Exception {
        when(backend.actualizarPerfil(any(), eq(TOKEN))).thenReturn(new PerfilActualizado(null));
        mvc.perform(perfil(post("/perfil")).param("juegos", "1", "2")).andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attributeExists("ok"));
        // Al cambiar el usuario llegan tokens nuevos y la sesión pasa a usar el nombre nuevo.
        when(backend.actualizarPerfil(any(), eq(TOKEN))).thenReturn(new PerfilActualizado(
                new LoginResponse("otro", "Bearer", 900, "ana2", "Ana", "USER", "s.2")));
        mvc.perform(perfil(post("/perfil"))).andExpect(flash().attributeExists("ok"));
        mvc.perform(perfil(post("/perfil")).param("juegos", "abc"))
                .andExpect(flash().attribute("error", "Uno de los datos no tiene un formato válido."));
        when(backend.actualizarPerfil(any(), eq(TOKEN))).thenThrow(new AccionRechazadaException(RECHAZO));
        mvc.perform(perfil(post("/perfil"))).andExpect(flash().attribute("error", RECHAZO));
    }

    // ---------- Publicación de eventos ----------

    private static MockMultipartHttpServletRequestBuilder evento() {
        MockMultipartHttpServletRequestBuilder r = multipart("/eventos/nuevo");
        String[][] datos = {{"nombre", "Copa " + "x".repeat(100)}, {"resumen", "R"}, {"descripcion", "D"},
                {"videojuego", "1"}, {"categoria", "2"}, {"modalidad", "PRESENCIAL"},
                {"fechaInicio", LocalDateTime.now().plusDays(3).withNano(0).toString()},
                {"fechaFin", LocalDateTime.now().plusDays(4).withNano(0).toString()}, {"pais", "Chile"},
                {"ciudad", "Talca"}, {"direccion", "Calle 1"}, {"requisitos", "Q"}, {"infoInscripcion", "I"},
                {"precio", "0"}, {"cupos", "10"}, {"organizadorNombre", "Club"},
                {"organizadorEmail", "club@example.com"}};
        for (String[] d : datos) {
            r.param(d[0], d[1]);
        }
        r.with(csrf()).with(como("USER"));
        return r;
    }

    @Test
    void elFormularioOfreceLasOpcionesDelBackend() throws Exception {
        mvc.perform(get("/eventos/nuevo").with(como("EMPRESA"))).andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Valorant"), containsString("Torneo"))));
    }

    @Test
    void publicarConFotosYVideo() throws Exception {
        when(backend.publicar(any(), eq(TOKEN))).thenReturn(77L);
        mvc.perform(evento().file(imagen("fotos", "image/png")).file(new MockMultipartFile("fotos", new byte[0]))
                .param("videoUrl", "https://youtu.be/dQw4w9WgXcQ"))
                .andExpect(redirectedUrl("/eventos/77")).andExpect(flash().attributeCount(1));
        verify(backend).subirFoto(eq(77L), any(), anyString(), anyString(), eq(TOKEN));
        verify(backend).agregarVideo(eq(77L), any(), eq(TOKEN));
        mvc.perform(evento()).andExpect(redirectedUrl("/eventos/77"));
    }

    @Test
    void siUnaFotoFallaElEventoQuedaPublicadoYSeInforma() throws Exception {
        when(backend.publicar(any(), eq(TOKEN))).thenReturn(77L);
        doThrow(new AccionRechazadaException(RECHAZO)).when(backend)
                .subirFoto(anyLong(), any(), anyString(), anyString(), anyString());
        mvc.perform(evento().file(imagen("fotos", "image/png"))).andExpect(redirectedUrl("/eventos/77"))
                .andExpect(flash().attribute("error", containsString(RECHAZO)));
    }

    @Test
    void datosOFotosNoValidosNoPublican() throws Exception {
        mvc.perform(evento().file(imagen("fotos", "image/gif")))
                .andExpect(content().string(containsString("Solo se aceptan imágenes JPG o PNG.")));
        MockMultipartHttpServletRequestBuilder muchas = evento();
        for (int i = 0; i < 3; i++) {
            muchas.file(imagen("fotos", "image/png"));
        }
        mvc.perform(muchas).andExpect(content().string(containsString("hasta 2 fotos")));
        mvc.perform(multipart("/eventos/nuevo").param("cupos", "muchos").with(csrf()).with(como("USER")))
                .andExpect(content().string(allOf(containsString("Escribe el nombre del evento."),
                        containsString("no tiene un formato válido"), not(containsString("NumberFormat")))));
        verify(backend, never()).publicar(any(), anyString());
        when(backend.publicar(any(), eq(TOKEN))).thenThrow(new AccionRechazadaException(RECHAZO));
        mvc.perform(evento()).andExpect(content().string(containsString(RECHAZO)));
    }

    @Test
    void eliminarYDestacar() throws Exception {
        mvc.perform(post("/eventos/5/eliminar").with(csrf()).with(como("USER")))
                .andExpect(redirectedUrl("/eventos/buscar"));
        verify(backend).eliminarEvento(5, TOKEN);
        mvc.perform(post("/eventos/5/destacado").param("destacado", "true").with(csrf()).with(como("USER")))
                .andExpect(status().isForbidden());
        for (String valor : List.of("true", "false")) {
            mvc.perform(post("/eventos/5/destacado").param("destacado", valor).with(csrf()).with(como("ADMIN")))
                    .andExpect(redirectedUrl("/eventos/5"));
            verify(backend).destacar(5, Boolean.parseBoolean(valor), TOKEN);
        }
    }

    @Test
    void portadaEImagenDePublicidadSonPublicas() throws Exception {
        Imagen png = new Imagen(new byte[] {1}, "image/png");
        when(backend.portada(5)).thenReturn(Optional.of(png));
        when(backend.portada(6)).thenReturn(Optional.empty());
        when(backend.imagenPublicidad(7)).thenReturn(Optional.of(png));
        when(backend.imagenPublicidad(8)).thenReturn(Optional.of(new Imagen(new byte[] {1}, "text/html")));
        mvc.perform(get("/eventos/5/portada")).andExpect(status().isOk());
        mvc.perform(get("/eventos/6/portada")).andExpect(redirectedUrl("/img/sin-imagen.svg"));
        mvc.perform(get("/publicidad/7/imagen")).andExpect(status().isOk());
        mvc.perform(get("/publicidad/8/imagen")).andExpect(status().isNotFound());
    }

    // ---------- Empresa ----------

    @Test
    void elPanelDeEmpresaEsSoloParaEmpresas() throws Exception {
        mvc.perform(get("/empresa").with(como("USER"))).andExpect(status().isForbidden());
        mvc.perform(get("/empresa").with(como("ADMIN"))).andExpect(status().isForbidden());
        when(backend.empresa(TOKEN)).thenReturn(new PanelEmpresa("Gamer Brands", null,
                List.of(new Marca(2L, "Tienda", "Sillas", null, List.of(1L))),
                List.of(new PublicidadEmpresa(3L, 2L, "Tienda", "Oferta", "20%", null, true, List.of("INICIO"))),
                List.of(new Opcion(1L, "Copa Andes")), List.of("INICIO", "BUSQUEDA", "EVENTO", "COMUNIDAD")));
        mvc.perform(get("/empresa").with(como("EMPRESA"))).andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Copa Andes"), containsString("Oferta"),
                        containsString("Agregar publicidad"))));
        when(backend.empresa(TOKEN)).thenReturn(new PanelEmpresa("Nueva", null, List.of(), List.of(), List.of(),
                List.of()));
        mvc.perform(get("/empresa").with(como("EMPRESA")))
                .andExpect(content().string(containsString("Crea primero una marca")));
    }

    private void accion(String ruta, String destino, String... parametros) throws Exception {
        var r = post(ruta).with(csrf()).with(como("EMPRESA"));
        for (int i = 0; i < parametros.length; i += 2) {
            r.param(parametros[i], parametros[i + 1]);
        }
        mvc.perform(r).andExpect(redirectedUrl("/empresa#" + destino)).andExpect(flash().attributeExists("ok"));
    }

    @Test
    void gestionaMarcasYPublicidad() throws Exception {
        String[] marca = {"nombre", "Tienda", "descripcion", "Sillas"};
        accion("/empresa/marcas", "marcas", marca);
        verify(backend).guardarMarca(isNull(), eq(new DatosMarca("Tienda", "Sillas", null, List.of())), eq(TOKEN));
        accion("/empresa/marcas/2", "marcas", "nombre", "Tienda", "descripcion", "Sillas", "eventos", "1");
        verify(backend).guardarMarca(eq(2L), eq(new DatosMarca("Tienda", "Sillas", null, List.of(1L))), eq(TOKEN));
        accion("/empresa/marcas/2/eliminar", "marcas");
        verify(backend).eliminarMarca(2, TOKEN);
        String[] aviso = {"marcaId", "2", "titulo", "Oferta", "texto", "20%", "secciones", "INICIO"};
        DatosPublicidad datos = new DatosPublicidad(2L, "Oferta", "20%", false, List.of("INICIO"));
        accion("/empresa/publicidades", "publicidad", aviso);
        verify(backend).guardarPublicidad(isNull(), eq(datos), eq(TOKEN));
        accion("/empresa/publicidades/3", "publicidad", aviso);
        verify(backend).guardarPublicidad(eq(3L), eq(datos), eq(TOKEN));
        accion("/empresa/publicidades/3/eliminar", "publicidad");
        verify(backend).eliminarPublicidad(3, TOKEN);
    }

    @Test
    void subeLaImagenDeUnaPublicidad() throws Exception {
        mvc.perform(multipart("/empresa/publicidades/3/imagen").file(imagen("archivo", "image/png"))
                .with(csrf()).with(como("EMPRESA"))).andExpect(flash().attributeExists("ok"));
        verify(backend).subirImagenPublicidad(eq(3L), any(), eq(TOKEN));
        mvc.perform(multipart("/empresa/publicidades/3/imagen").with(csrf()).with(como("EMPRESA")))
                .andExpect(flash().attributeExists("error"));
    }

    // ---------- Cierre de sesión ----------

    @Test
    void alCerrarSesionSeRevocanLosTokensEnElBackend() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(como("USER"))).andExpect(redirectedUrl("/eventos?salir"));
        verify(backend).cerrarSesion("s.1");
        doThrow(new BackendNoDisponibleException("x", null)).when(backend).cerrarSesion("s.1");
        mvc.perform(post("/logout").with(csrf()).with(como("USER"))).andExpect(redirectedUrl("/eventos?salir"));
    }
}
