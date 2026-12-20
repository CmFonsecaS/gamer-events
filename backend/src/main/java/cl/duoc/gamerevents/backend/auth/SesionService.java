package cl.duoc.gamerevents.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;

/**
 * Sesiones con dos tokens: un JWT de corta duración para llamar a la API y un token de renovación de un
 * solo uso para obtener el siguiente. Cada renovación cambia ambos. Si llega un token de renovación que
 * ya fue usado, se asume que alguien lo copió y se revoca la sesión completa.
 */
@Service
public class SesionService {

    private static final Logger log = LoggerFactory.getLogger(SesionService.class);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final SesionRepository sesiones;
    private final JwtService jwtService;
    private final Duration duracion;

    public SesionService(SesionRepository sesiones, JwtService jwtService,
            @Value("${app.sesion.duracion-horas}") long horas) {
        this.sesiones = sesiones;
        this.jwtService = jwtService;
        this.duracion = Duration.ofHours(horas);
    }

    @Transactional
    public LoginResponse abrir(Usuario usuario) {
        return crear(usuario);
    }

    /** Entrega tokens nuevos, o vacío si el token de renovación no es válido. */
    @Transactional
    public Optional<LoginResponse> renovar(String refreshToken) {
        String[] partes = separar(refreshToken);
        Sesion sesion = sesiones.findParaActualizar(partes[0]).orElse(null);
        if (sesion == null || !sesion.vigente(LocalDateTime.now()) || !sesion.getUsuario().isActivo()) {
            return Optional.empty();
        }
        if (!coincide(sesion, partes[1])) {
            sesion.revocar();
            log.warn("Token de renovación no vigente: sesión revocada sesion={}", sesion.getId());
            return Optional.empty();
        }
        String secreto = nuevoSecreto();
        sesion.rotar(hash(secreto));
        return Optional.of(respuesta(sesion, secreto));
    }

    /** Cierra la sesión: el JWT que todavía no vence también deja de servir. */
    @Transactional
    public void cerrar(String refreshToken) {
        String[] partes = separar(refreshToken);
        sesiones.findParaActualizar(partes[0])
                .filter(s -> coincide(s, partes[1]))
                .ifPresent(Sesion::revocar);
    }

    /** Cierra todas las sesiones del usuario y abre una nueva con sus datos actualizados. */
    @Transactional
    public LoginResponse reiniciar(Usuario usuario) {
        sesiones.revocarTodas(usuario.getId());
        return crear(usuario);
    }

    private LoginResponse crear(Usuario usuario) {
        LocalDateTime ahora = LocalDateTime.now();
        sesiones.eliminarVencidas(usuario.getId(), ahora);
        String secreto = nuevoSecreto();
        Sesion sesion = new Sesion(UUID.randomUUID().toString(), usuario, hash(secreto), ahora,
                ahora.plus(duracion));
        sesiones.save(sesion);
        return respuesta(sesion, secreto);
    }

    private LoginResponse respuesta(Sesion sesion, String secreto) {
        Usuario u = sesion.getUsuario();
        return new LoginResponse(jwtService.emitir(u, sesion.getId()), "Bearer", jwtService.duracionSegundos(),
                u.getUsername(), u.getNombre(), u.getRol(), sesion.getId() + "." + secreto);
    }

    /** El token de renovación tiene la forma "id de sesión" + "." + "secreto". */
    private static String[] separar(String refreshToken) {
        int punto = refreshToken.indexOf('.');
        return punto < 0 ? new String[] {"", ""}
                : new String[] {refreshToken.substring(0, punto), refreshToken.substring(punto + 1)};
    }

    /** Comparación en tiempo constante. */
    private static boolean coincide(Sesion sesion, String secreto) {
        return MessageDigest.isEqual(sesion.getRefreshHash().getBytes(StandardCharsets.US_ASCII),
                hash(secreto).getBytes(StandardCharsets.US_ASCII));
    }

    private static String nuevoSecreto() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String secreto) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(secreto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
