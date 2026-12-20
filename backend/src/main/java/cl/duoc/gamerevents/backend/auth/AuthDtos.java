package cl.duoc.gamerevents.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 120) String username,
            @NotBlank @Size(max = 100) String password) {

        /** Evita que la contraseña aparezca si el objeto se imprime en un log. */
        @Override
        public String toString() {
            return "LoginRequest[username=" + username + ", password=****]";
        }
    }

    /** JWT para llamar a la API y token de renovación (de un solo uso) para obtener el siguiente. */
    public record LoginResponse(String token, String tipo, long expiraEnSegundos, String username, String nombre,
            String rol, String refreshToken) {

        @Override
        public String toString() {
            return "LoginResponse[username=" + username + ", rol=" + rol + ", token=****, refreshToken=****]";
        }
    }

    public record TokenRenovacion(@NotBlank @Size(max = 200) String refreshToken) {

        @Override
        public String toString() {
            return "TokenRenovacion[****]";
        }
    }
}
