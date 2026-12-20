package cl.duoc.gamerevents.backend.registro;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class RegistroDtos {

    /** Letras sin tilde, números, punto, guion y guion bajo. No admite "@". */
    public static final String PATRON_USERNAME = "^[A-Za-z0-9._-]{3,30}$";

    private RegistroDtos() {
    }

    /** Cuenta nueva. Con datos de empresa se crea una cuenta EMPRESA; sin ellos, una cuenta de jugador. */
    public record NuevaCuenta(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Pattern(regexp = PATRON_USERNAME) String username,
            @NotBlank @Size(max = 64) String password,
            @Valid DatosEmpresa empresa) {

        /** Evita que la contraseña aparezca si el objeto se imprime en un log. */
        @Override
        public String toString() {
            return "NuevaCuenta[username=" + username + ", password=****]";
        }
    }

    public record DatosEmpresa(@NotBlank @Size(max = 100) String nombre, @Size(max = 200) String sitioWeb) {
    }
}
