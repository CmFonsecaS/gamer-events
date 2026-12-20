package cl.duoc.gamerevents.backend.registro;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;

/** Requisitos mínimos de las contraseñas nuevas. */
final class PoliticaContrasena {

    static final int MINIMO = 10;
    /** BCrypt solo considera los primeros 72 bytes. */
    static final int MAXIMO_BYTES = 72;

    private PoliticaContrasena() {
    }

    static void exigir(String password, String username, String email) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            throw new SolicitudInvalidaException("La contraseña es demasiado larga.");
        }
        boolean segura = password.length() >= MINIMO
                && password.chars().anyMatch(Character::isUpperCase)
                && password.chars().anyMatch(Character::isLowerCase)
                && password.chars().anyMatch(Character::isDigit)
                && password.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
        if (!segura) {
            throw new SolicitudInvalidaException("La contraseña debe tener al menos 10 caracteres, con "
                    + "mayúscula, minúscula, número y símbolo.");
        }
        String minuscula = password.toLowerCase(Locale.ROOT);
        String cuentaCorreo = email.substring(0, email.indexOf('@'));
        if (minuscula.contains(username.toLowerCase(Locale.ROOT))
                || (cuentaCorreo.length() > 2 && minuscula.contains(cuentaCorreo))) {
            throw new SolicitudInvalidaException("La contraseña no puede contener tu usuario ni tu correo.");
        }
    }
}
