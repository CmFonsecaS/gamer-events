package cl.duoc.gamerevents.frontend.web;

import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formularios de registro y perfil. Se validan aquí y nuevamente en el backend. */
public final class CuentaForms {

    private static final String PATRON_USERNAME = "^[A-Za-z0-9._-]{3,30}$";
    private static final String MENSAJE_USERNAME =
            "El nombre de usuario debe tener de 3 a 30 letras sin tilde, números, puntos o guiones.";

    private CuentaForms() {
    }

    /** empresa y sitioWeb solo se usan en el registro de empresas. */
    public record RegistroForm(
            @NotBlank(message = "Escribe tu nombre.")
            @Size(max = 100, message = "El nombre admite hasta 100 caracteres.") String nombre,
            @NotBlank(message = "Escribe tu correo.")
            @Email(message = "El correo no es válido.")
            @Size(max = 120, message = "El correo admite hasta 120 caracteres.") String email,
            @NotBlank(message = "Elige un nombre de usuario.")
            @Pattern(regexp = PATRON_USERNAME, message = MENSAJE_USERNAME) String username,
            @NotBlank(message = "Escribe una contraseña.")
            @Size(max = 64, message = "La contraseña admite hasta 64 caracteres.") String password,
            String confirmacion,
            @Size(max = 100, message = "El nombre de la empresa admite hasta 100 caracteres.") String empresa,
            @Size(max = 200, message = "El sitio web admite hasta 200 caracteres.") String sitioWeb) {

        @AssertTrue(message = "Las contraseñas no coinciden.")
        public boolean isConfirmada() {
            return password == null || password.equals(confirmacion);
        }

        @Override
        public String toString() {
            return "RegistroForm[username=" + username + ", password=****]";
        }
    }

    public record PerfilForm(
            @NotBlank(message = "Elige un nombre de usuario.")
            @Pattern(regexp = PATRON_USERNAME, message = MENSAJE_USERNAME) String username,
            @NotBlank(message = "Escribe tu nombre.")
            @Size(max = 100, message = "El nombre admite hasta 100 caracteres.") String nombre,
            @NotBlank(message = "Elige un avatar.") String avatar,
            @Size(max = 10, message = "Puedes elegir hasta 10 videojuegos.") List<Long> juegos,
            Boolean avisarEventos, Boolean avisarComentarios, Boolean avisarPromociones) {

        /** El navegador no envía las casillas sin marcar: equivalen a false. */
        public PerfilForm {
            avisarEventos = Boolean.TRUE.equals(avisarEventos);
            avisarComentarios = Boolean.TRUE.equals(avisarComentarios);
            avisarPromociones = Boolean.TRUE.equals(avisarPromociones);
        }
    }
}
