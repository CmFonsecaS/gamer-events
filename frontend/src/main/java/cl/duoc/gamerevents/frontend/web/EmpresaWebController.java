package cl.duoc.gamerevents.frontend.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;
import cl.duoc.gamerevents.frontend.web.EmpresaForms.MarcaForm;
import cl.duoc.gamerevents.frontend.web.EmpresaForms.PublicidadForm;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/** Panel de las cuentas de empresa (rol EMPRESA): marcas y publicidad. */
@Controller
public class EmpresaWebController {

    private static final String MARCAS = "/empresa#marcas";
    private static final String PUBLICIDAD = "/empresa#publicidad";

    private final BackendClient backend;

    public EmpresaWebController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/empresa")
    public String panel(@AuthenticationPrincipal UsuarioSesion usuario, Model model) {
        model.addAttribute("empresa", backend.empresa(Sesiones.token(usuario)));
        return "empresa";
    }

    @PostMapping("/empresa/marcas")
    public String crearMarca(@Valid @ModelAttribute MarcaForm form, BindingResult errores,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar(MARCAS, errores, flash, "Marca creada.",
                () -> backend.guardarMarca(null, form.comoSolicitud(), token));
    }

    @PostMapping("/empresa/marcas/{id}")
    public String actualizarMarca(@PathVariable @Positive long id, @Valid @ModelAttribute MarcaForm form,
            BindingResult errores, @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar(MARCAS, errores, flash, "Marca actualizada.",
                () -> backend.guardarMarca(id, form.comoSolicitud(), token));
    }

    @PostMapping("/empresa/marcas/{id}/eliminar")
    public String eliminarMarca(@PathVariable @Positive long id, @AuthenticationPrincipal UsuarioSesion usuario,
            RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar(MARCAS, null, flash, "Marca eliminada.", () -> backend.eliminarMarca(id, token));
    }

    @PostMapping("/empresa/publicidades")
    public String crearPublicidad(@Valid @ModelAttribute PublicidadForm form, BindingResult errores,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar(PUBLICIDAD, errores, flash, "Publicidad creada. Ahora puedes subir su imagen.",
                () -> backend.guardarPublicidad(null, form.comoSolicitud(), token));
    }

    @PostMapping("/empresa/publicidades/{id}")
    public String actualizarPublicidad(@PathVariable @Positive long id, @Valid @ModelAttribute PublicidadForm form,
            BindingResult errores, @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar(PUBLICIDAD, errores, flash, "Publicidad actualizada.",
                () -> backend.guardarPublicidad(id, form.comoSolicitud(), token));
    }

    @PostMapping("/empresa/publicidades/{id}/eliminar")
    public String eliminarPublicidad(@PathVariable @Positive long id, @AuthenticationPrincipal UsuarioSesion usuario,
            RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar(PUBLICIDAD, null, flash, "Publicidad eliminada.",
                () -> backend.eliminarPublicidad(id, token));
    }

    @PostMapping("/empresa/publicidades/{id}/imagen")
    public String subirImagen(@PathVariable @Positive long id,
            @RequestParam(name = "archivo", required = false) MultipartFile archivo,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        String problema = Imagenes.problemaCon(archivo);
        if (problema != null) {
            flash.addFlashAttribute("error", problema);
            return "redirect:" + PUBLICIDAD;
        }
        return Acciones.ejecutar(PUBLICIDAD, null, flash, "Imagen actualizada.",
                () -> backend.subirImagenPublicidad(id, Imagenes.leer(archivo), token));
    }

    /** Imagen (pública) de una publicidad. */
    @GetMapping("/publicidad/{id}/imagen")
    public ResponseEntity<byte[]> imagen(@PathVariable @Positive long id) {
        return backend.imagenPublicidad(id).filter(Imagenes::valida).map(Imagenes::responder)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
