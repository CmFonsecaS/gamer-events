package cl.duoc.gamerevents.frontend.auth;

import java.io.Serial;
import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;

/**
 * Usuario autenticado en el frontend. Vive dentro de la sesión HTTP de cada usuario
 * (nunca en un componente compartido), por lo que el JWT no se mezcla entre sesiones.
 * Ni el JWT ni el token de renovación se envían al navegador.
 */
public record UsuarioSesion(String username, String nombre, String rol, String token, Instant expiraEn,
        String refreshToken) implements Serializable {

    @Serial
    private static final long serialVersionUID = 2L;

    /** Tiempo antes del vencimiento en que el JWT se renueva. */
    static final Duration MARGEN = Duration.ofMinutes(2);

    public static UsuarioSesion desde(LoginResponse r) {
        return new UsuarioSesion(r.username(), r.nombre(), r.rol(), r.token(),
                Instant.now().plusSeconds(r.expiraEnSegundos()), r.refreshToken());
    }

    public boolean tokenVencido() {
        return Instant.now().isAfter(expiraEn);
    }

    public boolean porVencer() {
        return Instant.now().isAfter(expiraEn.minus(MARGEN));
    }

    /** Dos sesiones son del mismo usuario aunque sus tokens cambien: así se limita a una por cuenta. */
    @Override
    public boolean equals(Object o) {
        return o instanceof UsuarioSesion u && Objects.equals(username, u.username);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(username);
    }

    /** No mostrar los tokens si el objeto llega a imprimirse en un log. */
    @Override
    public String toString() {
        return "UsuarioSesion[username=" + username + ", rol=" + rol + ", token=****]";
    }
}
