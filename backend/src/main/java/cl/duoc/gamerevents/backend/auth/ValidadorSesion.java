package cl.duoc.gamerevents.backend.auth;

import java.time.LocalDateTime;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Además de la firma, el emisor y la vigencia, un JWT solo sirve mientras su sesión siga abierta y
 * pertenezca al mismo usuario activo. Así cerrar la sesión invalida el token de inmediato.
 */
@Component
public class ValidadorSesion implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error ERROR = new OAuth2Error("invalid_token", "La sesion no esta vigente", null);

    private final SesionRepository sesiones;

    public ValidadorSesion(SesionRepository sesiones) {
        this.sesiones = sesiones;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String sid = jwt.getClaimAsString(JwtService.CLAIM_SESION);
        boolean vigente = sid != null && sesiones.contarVigentes(sid, jwt.getSubject(), LocalDateTime.now()) > 0;
        return vigente ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(ERROR);
    }
}
