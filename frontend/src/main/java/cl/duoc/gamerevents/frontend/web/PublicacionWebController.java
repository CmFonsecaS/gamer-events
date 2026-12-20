package cl.duoc.gamerevents.frontend.web;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoVideo;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/** Publicación de eventos con fotos y video, eliminación por su autor y selección de destacados. */
@Controller
public class PublicacionWebController {

    static final int MAX_FOTOS = 2;
    private static final String VISTA = "evento-nuevo";

    private final BackendClient backend;

    public PublicacionWebController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/eventos/nuevo")
    public String formulario(@ModelAttribute("evento") EventoForm form, Model model) {
        model.addAttribute("filtros", backend.filtros());
        return VISTA;
    }

    @PostMapping("/eventos/nuevo")
    public String publicar(@Valid @ModelAttribute("evento") EventoForm form, BindingResult errores,
            @RequestParam(name = "fotos", required = false) List<MultipartFile> archivos,
            @AuthenticationPrincipal UsuarioSesion usuario, Model model, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        List<MultipartFile> fotos = archivos == null ? List.of()
                : archivos.stream().filter(a -> !a.isEmpty()).toList();
        revisarFotos(fotos, errores);
        if (!errores.hasErrors()) {
            try {
                long id = backend.publicar(form.comoSolicitud(), token);
                List<String> problemas = agregarMultimedia(id, form, fotos, token);
                flash.addFlashAttribute("ok", "¡Tu evento ya está publicado!");
                if (!problemas.isEmpty()) {
                    flash.addFlashAttribute("error", "No se pudo agregar todo el contenido: "
                            + String.join(" ", problemas));
                }
                return "redirect:/eventos/" + id;
            } catch (AccionRechazadaException e) {
                errores.reject("backend", e.getMessage());
            }
        }
        model.addAttribute("filtros", backend.filtros());
        model.addAttribute("errores", Acciones.mensajes(errores));
        return VISTA;
    }

    @PostMapping("/eventos/{id}/eliminar")
    public String eliminar(@PathVariable @Positive long id, @AuthenticationPrincipal UsuarioSesion usuario,
            RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar("/eventos/buscar", null, flash, "Evento eliminado.",
                () -> backend.eliminarEvento(id, token));
    }

    @PostMapping("/eventos/{id}/destacado")
    public String destacar(@PathVariable @Positive long id, @RequestParam boolean destacado,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar("/eventos/" + id, null, flash,
                destacado ? "El evento ahora es destacado." : "El evento ya no es destacado.",
                () -> backend.destacar(id, destacado, token));
    }

    /** Portada (pública) de un evento publicado por un usuario. */
    @GetMapping("/eventos/{id}/portada")
    public ResponseEntity<byte[]> portada(@PathVariable @Positive long id) {
        return backend.portada(id).filter(Imagenes::valida).map(Imagenes::responder)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.FOUND)
                        .header(HttpHeaders.LOCATION, UrlSegura.IMAGEN_POR_DEFECTO).build());
    }

    private static void revisarFotos(List<MultipartFile> fotos, BindingResult errores) {
        if (fotos.size() > MAX_FOTOS) {
            errores.reject("fotos", "Puedes agregar hasta " + MAX_FOTOS + " fotos al publicar.");
        }
        for (MultipartFile foto : fotos) {
            String problema = Imagenes.problemaCon(foto);
            if (problema != null) {
                errores.reject("fotos", problema);
            }
        }
    }

    /** El evento ya existe: si una foto o el video falla, se informa y se conserva el resto. */
    private List<String> agregarMultimedia(long id, EventoForm form, List<MultipartFile> fotos, String token) {
        List<String> problemas = new ArrayList<>();
        for (MultipartFile foto : fotos) {
            intentar(problemas, () -> backend.subirFoto(id, Imagenes.leer(foto), "foto", form.getNombre(), token));
        }
        if (EventoForm.tieneTexto(form.getVideoUrl())) {
            String titulo = form.getNombre().length() > 100 ? form.getNombre().substring(0, 100) : form.getNombre();
            intentar(problemas, () -> backend.agregarVideo(id, new NuevoVideo(form.getVideoUrl().trim(), titulo), token));
        }
        return problemas;
    }

    private static void intentar(List<String> problemas, Runnable accion) {
        try {
            accion.run();
        } catch (AccionRechazadaException e) {
            problemas.add(e.getMessage());
        }
    }
}
