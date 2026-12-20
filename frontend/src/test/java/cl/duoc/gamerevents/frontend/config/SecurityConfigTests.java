package cl.duoc.gamerevents.frontend.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTests {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    private void loginFallaCon(RuntimeException causa, String destino) throws Exception {
        when(backend.login(anyString(), anyString())).thenThrow(causa);
        mvc.perform(post("/login").param("username", "ana").param("password", "x").with(csrf()))
                .andExpect(redirectedUrl(destino));
    }

    @Test
    void cadaFalloDeLoginIndicaSuMotivoSinRevelarSiElUsuarioExiste() throws Exception {
        loginFallaCon(new BadCredentialsException("x"), "/login?error");
    }

    @Test
    void loginBloqueado() throws Exception {
        loginFallaCon(new LockedException("x"), "/login?bloqueado");
    }

    @Test
    void loginConElBackendApagado() throws Exception {
        loginFallaCon(new BackendNoDisponibleException("x", null), "/login?servicio");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/eventos/1", "/eventos/1/fotos/2", "/comunidad", "/perfil", "/empresa", "/eventos/nuevo", "/ruta-no-declarada"})
    void lasRutasPrivadasPidenIniciarSesion(String ruta) throws Exception {
        mvc.perform(get(ruta)).andExpect(redirectedUrl("/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"comentarios", "comentarios/2/eliminar", "valoracion", "videos", "fotos", "compartir", "eliminar", "destacado"})
    void lasAccionesPidenIniciarSesion(String accion) throws Exception {
        mvc.perform(post("/eventos/1/" + accion).with(csrf())).andExpect(redirectedUrl("/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/login", "/registro", "/registro/empresa", "/css/estilos.css", "/img/sin-imagen.svg"})
    void loginYRecursosEstaticosSonPublicos(String ruta) throws Exception {
        mvc.perform(get(ruta)).andExpect(status().isOk());
    }
}
