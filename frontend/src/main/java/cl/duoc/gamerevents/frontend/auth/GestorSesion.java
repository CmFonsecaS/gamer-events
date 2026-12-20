package cl.duoc.gamerevents.frontend.auth;

import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Reemplaza los datos del usuario en la sesión HTTP cuando el backend entrega tokens nuevos. */
@Component
public class GestorSesion {

    private final HttpSessionSecurityContextRepository repositorio = new HttpSessionSecurityContextRepository();
    private final SessionRegistry registro;

    public GestorSesion(SessionRegistry registro) {
        this.registro = registro;
    }

    public void reemplazar(LoginResponse respuesta, HttpServletRequest request, HttpServletResponse response) {
        UsuarioSesion usuario = UsuarioSesion.desde(respuesta);
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion(usuario));
        SecurityContextHolder.setContext(contexto);
        repositorio.saveContext(contexto, request, response);
        HttpSession sesion = request.getSession();
        registro.removeSessionInformation(sesion.getId());
        registro.registerNewSession(sesion.getId(), usuario);
    }

    /** La contraseña no se conserva en la sesión (credentials = null). */
    static Authentication autenticacion(UsuarioSesion usuario) {
        return UsernamePasswordAuthenticationToken.authenticated(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol())));
    }
}
