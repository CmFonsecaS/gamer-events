package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class LoginControllerTests {

    private final LoginController controller = new LoginController();
    private final List<SimpleGrantedAuthority> roles = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    @Test
    void sinSesionMuestraElFormulario() {
        assertEquals("login", controller.login(null));
        assertEquals("login", controller.login(new AnonymousAuthenticationToken("k", "anonimo", roles)));
        assertEquals("login", controller.login(UsernamePasswordAuthenticationToken.unauthenticated("ana", "x")));
    }

    @Test
    void conSesionIniciadaVuelveAlInicio() {
        assertEquals("redirect:/",
                controller.login(UsernamePasswordAuthenticationToken.authenticated("ana", null, roles)));
    }
}
