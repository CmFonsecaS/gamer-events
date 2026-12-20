package cl.duoc.gamerevents.frontend.auth;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Renueva el JWT de la sesión poco antes de que venza, sin que el usuario lo note. El navegador puede
 * pedir varias páginas e imágenes a la vez y el token de renovación sirve una sola vez, así que cada
 * sesión renueva de a una petición: las demás esperan y usan el token que ya quedó guardado.
 */
public class RenovacionTokenFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RenovacionTokenFilter.class);

    private final BackendClient backend;
    private final GestorSesion gestor;

    public RenovacionTokenFilter(BackendClient backend, GestorSesion gestor) {
        this.backend = backend;
        this.gestor = gestor;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws ServletException, IOException {
        HttpSession sesion = request.getSession(false);
        if (sesion != null && debeRenovar(SecurityContextHolder.getContext())) {
            synchronized (WebUtils.getSessionMutex(sesion)) {
                renovar(sesion, request, response);
            }
        }
        cadena.doFilter(request, response);
    }

    private void renovar(HttpSession sesion, HttpServletRequest request, HttpServletResponse response) {
        Object guardado = sesion.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        if (!(guardado instanceof SecurityContext contexto)) {
            return;
        }
        if (!debeRenovar(contexto)) {
            // Otra petición de la misma sesión ya renovó mientras esta esperaba.
            SecurityContextHolder.setContext(contexto);
            return;
        }
        UsuarioSesion usuario = (UsuarioSesion) contexto.getAuthentication().getPrincipal();
        try {
            backend.renovar(usuario.refreshToken())
                    .ifPresent(nueva -> gestor.reemplazar(nueva, request, response));
        } catch (BackendNoDisponibleException e) {
            log.warn("No se pudo renovar la sesión: backend no disponible");
        }
    }

    private static boolean debeRenovar(SecurityContext contexto) {
        return contexto.getAuthentication() != null
                && contexto.getAuthentication().getPrincipal() instanceof UsuarioSesion u && u.porVencer();
    }
}
