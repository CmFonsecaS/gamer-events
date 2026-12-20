package cl.duoc.gamerevents.frontend.web;

import java.util.Arrays;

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

import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaValoracion;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoComentario;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoCompartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoVideo;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.ComentarioForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.CompartirForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.FotoForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.ValoracionForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.VideoForm;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * Acciones privadas de comunidad sobre un evento: subir fotos, agregar videos, comentar, valorar y
 * compartir; además del muro de eventos compartidos. Todas exigen sesión (ver SecurityConfig) y los
 * formularios POST llevan token CSRF. Tras cada acción se redirige al detalle (patrón POST/Redirect/GET).
 */
@Controller
public class ComunidadWebController {

    private final BackendClient backend;

    public ComunidadWebController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/comunidad")
    public String muro(@AuthenticationPrincipal UsuarioSesion usuario, Model model) {
        model.addAttribute("compartidos", Arrays.asList(backend.muro(Sesiones.token(usuario))));
        model.addAttribute("publicidad", backend.publicidad("COMUNIDAD"));
        return "comunidad";
    }

    /** Muestra una foto subida por un usuario. Solo se entregan imágenes JPEG o PNG. */
    @GetMapping("/eventos/{id}/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@PathVariable @Positive long id, @PathVariable @Positive long fotoId,
            @AuthenticationPrincipal UsuarioSesion usuario) {
        Imagen img = backend.foto(id, fotoId, Sesiones.token(usuario));
        if (!Imagenes.valida(img)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return Imagenes.responder(img);
    }

    @PostMapping("/eventos/{id}/comentarios")
    public String comentar(@PathVariable @Positive long id, @Valid @ModelAttribute ComentarioForm form,
            BindingResult errores, @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        return ejecutar(id, "comentarios", errores, flash, "Comentario publicado.",
                () -> backend.comentar(id, new NuevoComentario(form.texto()), Sesiones.token(usuario)));
    }

    @PostMapping("/eventos/{id}/comentarios/{comentarioId}/eliminar")
    public String eliminarComentario(@PathVariable @Positive long id, @PathVariable @Positive long comentarioId,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        return ejecutar(id, "comentarios", null, flash, "Comentario eliminado.",
                () -> backend.eliminarComentario(id, comentarioId, Sesiones.token(usuario)));
    }

    @PostMapping("/eventos/{id}/valoracion")
    public String valorar(@PathVariable @Positive long id, @Valid @ModelAttribute ValoracionForm form,
            BindingResult errores, @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        return ejecutar(id, "valoracion", errores, flash, "¡Gracias por tu valoración!",
                () -> backend.valorar(id, new NuevaValoracion(form.puntaje()), Sesiones.token(usuario)));
    }

    @PostMapping("/eventos/{id}/videos")
    public String agregarVideo(@PathVariable @Positive long id, @Valid @ModelAttribute VideoForm form,
            BindingResult errores, @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        return ejecutar(id, "videos", errores, flash, "Video agregado al evento.",
                () -> backend.agregarVideo(id, new NuevoVideo(form.url().trim(), form.titulo()), Sesiones.token(usuario)));
    }

    @PostMapping("/eventos/{id}/fotos")
    public String subirFoto(@PathVariable @Positive long id, @Valid @ModelAttribute FotoForm form,
            BindingResult errores, @RequestParam(name = "archivo", required = false) MultipartFile archivo,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        String problema = Imagenes.problemaCon(archivo);
        if (problema != null && !errores.hasErrors()) {
            flash.addFlashAttribute("error", problema);
            return volver(id, "fotos");
        }
        return ejecutar(id, "fotos", errores, flash, "Foto agregada al evento.",
                () -> backend.subirFoto(id, Imagenes.leer(archivo), "foto", form.descripcion(), Sesiones.token(usuario)));
    }

    @PostMapping("/eventos/{id}/compartir")
    public String compartir(@PathVariable @Positive long id, @Valid @ModelAttribute CompartirForm form,
            BindingResult errores, @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash) {
        return ejecutar(id, "compartir", errores, flash, "Compartiste el evento en el muro de la comunidad.",
                () -> backend.compartir(id, new NuevoCompartido(form.mensaje()), Sesiones.token(usuario)));
    }

    // ---------- Apoyo ----------

    private static String ejecutar(long id, String seccion, BindingResult errores, RedirectAttributes flash,
            String exito, Runnable accion) {
        return Acciones.ejecutar("/eventos/" + id + "#" + seccion, errores, flash, exito, accion);
    }

    private static String volver(long id, String seccion) {
        return "redirect:/eventos/" + id + "#" + seccion;
    }
}
