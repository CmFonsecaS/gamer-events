package cl.duoc.gamerevents.frontend.web;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Arma los enlaces para compartir un evento en redes sociales. No se carga ningún script ni botón de
 * terceros (compatible con la CSP del sitio): son enlaces normales, y todos los valores van codificados
 * para URL, por lo que el nombre del evento no puede alterar el enlace.
 */
@Component
public class RedesSociales {

    public record Red(String nombre, String clase, String url) {
    }

    private final String urlPublica;

    public RedesSociales(@Value("${app.public-url}") String urlPublica) {
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    public String urlEvento(long id) {
        return urlPublica + "/eventos/" + id;
    }

    public List<Red> enlaces(long id, String nombreEvento) {
        String url = codificar(urlEvento(id));
        String texto = codificar("¡Mira este evento en Gamer Events! " + nombreEvento);
        String textoYUrl = codificar("¡Mira este evento en Gamer Events! " + nombreEvento + " " + urlEvento(id));
        return List.of(
                new Red("WhatsApp", "red--whatsapp", "https://wa.me/?text=" + textoYUrl),
                new Red("X", "red--x", "https://x.com/intent/post?text=" + texto + "&url=" + url),
                new Red("Facebook", "red--facebook", "https://www.facebook.com/sharer/sharer.php?u=" + url),
                new Red("LinkedIn", "red--linkedin", "https://www.linkedin.com/sharing/share-offsite/?url=" + url),
                new Red("Telegram", "red--telegram", "https://t.me/share/url?url=" + url + "&text=" + texto));
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
