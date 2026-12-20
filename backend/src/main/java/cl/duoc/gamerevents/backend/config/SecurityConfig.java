package cl.duoc.gamerevents.backend.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import cl.duoc.gamerevents.backend.auth.JwtService;
import cl.duoc.gamerevents.backend.auth.ValidadorSesion;

/**
 * Seguridad del backend (API REST sin estado):
 * - Toda petición que cambia datos exige token CSRF (cookie XSRF-TOKEN + encabezado X-XSRF-TOKEN).
 * - Son públicos el login, el registro, la renovación y el cierre de sesión, y GET /api/publico/**.
 * - El resto exige un JWT válido (firma, emisor, vigencia y sesión abierta) con el permiso de cada
 *   operación. Los permisos dependen del rol de la cuenta (ver JwtService).
 * - Todo lo demás se rechaza.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/login", "/api/registro", "/api/sesion/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/publico/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/eventos/**", "/api/comunidad/**")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_EVENTOS)
                .requestMatchers("/api/perfil").hasAuthority("SCOPE_" + JwtService.SCOPE_PERFIL)
                .requestMatchers("/api/empresa", "/api/empresa/**")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_PUBLICIDAD)
                .requestMatchers(HttpMethod.POST, "/api/eventos")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_PUBLICAR)
                .requestMatchers(HttpMethod.DELETE, "/api/eventos/*")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_PUBLICAR)
                .requestMatchers(HttpMethod.PUT, "/api/eventos/*/destacado")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_MODERAR)
                .requestMatchers(HttpMethod.POST, "/api/eventos/*/fotos", "/api/eventos/*/videos",
                        "/api/eventos/*/comentarios", "/api/eventos/*/compartidos")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_COMUNIDAD)
                .requestMatchers(HttpMethod.PUT, "/api/eventos/*/valoracion")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_COMUNIDAD)
                .requestMatchers(HttpMethod.DELETE, "/api/eventos/*/comentarios/*")
                    .hasAuthority("SCOPE_" + JwtService.SCOPE_COMUNIDAD)
                .requestMatchers("/error").permitAll()
                .anyRequest().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
            // API sin estado: no crea sesiones ni usa cookies.
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // CSRF activo en todas las peticiones que cambian datos (POST, PUT, DELETE), incluido el login.
            // Como la API no guarda sesión, se usa el patrón "double-submit cookie": el cliente envía el
            // mismo valor aleatorio en la cookie XSRF-TOKEN y en el encabezado X-XSRF-TOKEN. Un sitio
            // externo no puede leer ni fijar esa cookie, ni agregar el encabezado desde el navegador.
            .csrf(csrf -> csrf
                .csrfTokenRepository(repositorioCsrf())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable);
        return http.build();
    }

    private static CookieCsrfTokenRepository repositorioCsrf() {
        CookieCsrfTokenRepository repo = new CookieCsrfTokenRepository();
        repo.setCookieCustomizer(c -> c.path("/").sameSite("Strict").httpOnly(true));
        return repo;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecretKey jwtKey(@Value("${app.jwt.secret}") String secretBase64) {
        byte[] bytes = Base64.getDecoder().decode(secretBase64);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 256 bits (32 bytes en Base64).");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return NimbusJwtEncoder.withSecretKey(jwtKey).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtKey, @Value("${app.jwt.issuer}") String issuer,
            ValidadorSesion validadorSesion) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), validadorSesion));
        return decoder;
    }
}
