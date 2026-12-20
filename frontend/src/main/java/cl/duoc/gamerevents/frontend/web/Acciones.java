package cl.duoc.gamerevents.frontend.web;

import java.util.List;

import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;

/** Ejecuta la acción de un formulario y vuelve a la página con su resultado (POST/Redirect/GET). */
final class Acciones {

    private Acciones() {
    }

    /** destino es siempre una ruta fija del sitio: nunca se arma con datos del usuario. */
    static String ejecutar(String destino, BindingResult errores, RedirectAttributes flash, String exito,
            Runnable accion) {
        if (errores != null && errores.hasErrors()) {
            flash.addFlashAttribute("error", mensajes(errores).get(0));
            return "redirect:" + destino;
        }
        try {
            accion.run();
            flash.addFlashAttribute("ok", exito);
        } catch (AccionRechazadaException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + destino;
    }

    /** Los errores de conversión traen detalles técnicos, así que se reemplazan por un mensaje propio. */
    static List<String> mensajes(BindingResult errores) {
        return errores.getAllErrors().stream().map(Acciones::mensaje).distinct().toList();
    }

    private static String mensaje(ObjectError error) {
        boolean conversion = "typeMismatch".equals(error.getCode()) || error.getDefaultMessage() == null;
        return conversion ? "Uno de los datos no tiene un formato válido." : error.getDefaultMessage();
    }
}
