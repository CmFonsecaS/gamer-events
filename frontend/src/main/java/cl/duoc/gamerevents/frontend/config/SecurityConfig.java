package cl.duoc.gamerevents.frontend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.util.HttpSessionMutexListener;

import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;
import cl.duoc.gamerevents.frontend.auth.BackendAuthenticationProvider;
import cl.duoc.gamerevents.frontend.auth.GestorSesion;
import cl.duoc.gamerevents.frontend.auth.RenovacionTokenFilter;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;

/**
 * Seguridad del sitio web:
 * - Públicas: inicio (/, /home y /eventos), búsqueda (/eventos/buscar), login, registro, imágenes de
 *   portada y de publicidad, y recursos estáticos.
 * - Privadas (cualquier cuenta; sin sesión redirige al login): detalle y publicación de eventos,
 *   perfil, comunidad y las acciones POST sobre un evento.
 * - /empresa/** solo para el rol EMPRESA y los destacados solo para ADMIN.
 * - El JWT se renueva solo antes de vencer; al cerrar sesión también se revoca en el backend.
 * - CSRF activo para todos los formularios POST.
 * - Encabezados de seguridad (CSP, anti-clickjacking, referrer, permisos).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private static final String EMPRESA = "EMPRESA";
    private static final String ADMIN = "ADMIN";
    private static final String[] CUENTAS = {"USER", EMPRESA, ADMIN};

    private static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self'; "
            + "img-src 'self' data:; font-src 'self'; connect-src 'self'; object-src 'none'; "
            + "frame-src https://www.youtube-nocookie.com; "
            + "base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain webSecurity(HttpSecurity http, BackendAuthenticationProvider backendAuth,
            BackendClient backend, GestorSesion gestorSesion, SessionRegistry registro) throws Exception {
        http
            .authenticationProvider(backendAuth)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/", "/home", "/eventos", "/eventos/buscar", "/login",
                        "/registro", "/registro/empresa", "/eventos/*/portada", "/publicidad/*/imagen").permitAll()
                .requestMatchers(HttpMethod.POST, "/registro", "/registro/empresa").permitAll()
                .requestMatchers(HttpMethod.GET, "/css/**", "/img/**", "/favicon.ico").permitAll()
                .requestMatchers("/error").permitAll()
                // Autorización por rol: el rol viene del backend (dentro del login/JWT).
                .requestMatchers("/empresa", "/empresa/**").hasRole(EMPRESA)
                .requestMatchers(HttpMethod.POST, "/eventos/*/destacado").hasRole(ADMIN)
                .requestMatchers(HttpMethod.GET, "/eventos/*", "/eventos/*/fotos/*", "/comunidad", "/perfil")
                    .hasAnyRole(CUENTAS)
                .requestMatchers(HttpMethod.POST, "/eventos/nuevo", "/eventos/*/eliminar", "/perfil")
                    .hasAnyRole(CUENTAS)
                .requestMatchers(HttpMethod.POST, "/eventos/*/comentarios", "/eventos/*/comentarios/*/eliminar",
                        "/eventos/*/valoracion", "/eventos/*/videos", "/eventos/*/fotos", "/eventos/*/compartir")
                    .hasAnyRole(CUENTAS)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .failureHandler(fallaLogin())
                .defaultSuccessUrl("/eventos", false)
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler(cerrarEnBackend(backend))
                .logoutSuccessUrl("/eventos?salir")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("GE_SESSION"))
            .sessionManagement(s -> s
                // Nuevo identificador de sesión al iniciar sesión (evita fijación de sesión).
                .sessionFixation(f -> f.changeSessionId())
                .maximumSessions(1).sessionRegistry(registro).expiredUrl("/login?expirada"))
            .addFilterBefore(new RenovacionTokenFilter(backend, gestorSesion), AuthorizationFilter.class)
            .headers(h -> h
                .contentSecurityPolicy(c -> c.policyDirectives(CSP))
                .frameOptions(f -> f.deny())
                .referrerPolicy(r -> r.policy(ReferrerPolicy.SAME_ORIGIN))
                .permissionsPolicyHeader(p -> p.policy("camera=(), microphone=(), geolocation=(), payment=()")));
        return http.build();
    }

    /** Permite que el control de sesiones simultáneas sepa cuándo una sesión termina. */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Da a cada sesión un candado propio para renovar el token de a una petición. */
    @Bean
    HttpSessionMutexListener httpSessionMutexListener() {
        return new HttpSessionMutexListener();
    }

    /** Revoca los tokens en el backend. Si no responde, la sesión del sitio se cierra igual. */
    private static LogoutHandler cerrarEnBackend(BackendClient backend) {
        return (request, response, auth) -> {
            if (auth != null && auth.getPrincipal() instanceof UsuarioSesion u) {
                try {
                    backend.cerrarSesion(u.refreshToken());
                } catch (BackendNoDisponibleException e) {
                    log.warn("No se pudo revocar la sesión en el backend");
                }
            }
        };
    }

    /** Redirige al login indicando el motivo, sin revelar si el usuario existe. */
    private static AuthenticationFailureHandler fallaLogin() {
        return (request, response, ex) -> {
            String motivo = "error";
            if (ex instanceof LockedException) {
                motivo = "bloqueado";
            } else if (ex instanceof AuthenticationServiceException) {
                motivo = "servicio";
            }
            response.sendRedirect(request.getContextPath() + "/login?" + motivo);
        };
    }
}
