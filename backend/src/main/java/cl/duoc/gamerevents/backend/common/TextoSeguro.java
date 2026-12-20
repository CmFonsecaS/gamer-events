package cl.duoc.gamerevents.backend.common;

import java.net.URI;
import java.net.URISyntaxException;

import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;

/**
 * Normaliza los textos que escriben los usuarios. Se guardan tal cual los escribieron: el escape HTML
 * lo hace Thymeleaf al mostrarlos.
 */
public final class TextoSeguro {

    private TextoSeguro() {
    }

    /** Quita caracteres de control (se permiten saltos de línea si multilinea es true) y espacios sobrantes. */
    public static String limpiar(String texto, boolean multilinea) {
        if (texto == null) {
            throw new SolicitudInvalidaException("El texto es obligatorio.");
        }
        String normalizado = texto.replace("\r\n", "\n").replace('\r', '\n');
        String limpio = multilinea
                ? normalizado.replaceAll("[\\p{Cntrl}&&[^\n]]", "").replaceAll("\n{3,}", "\n\n")
                : normalizado.replaceAll("\\p{Cntrl}", " ");
        limpio = limpio.strip();
        if (limpio.isEmpty()) {
            throw new SolicitudInvalidaException("El texto es obligatorio.");
        }
        return limpio;
    }

    /** Igual que limpiar, pero un texto vacío se guarda como null. */
    public static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : limpiar(texto, false);
    }

    /** Solo acepta enlaces http o https bien formados (o vacío, que se guarda como null). */
    public static String enlace(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(url.trim());
            boolean web = "https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme());
            if (web && uri.getHost() != null && uri.getUserInfo() == null) {
                return uri.toString();
            }
        } catch (URISyntaxException e) {
            // Se rechaza con el mismo mensaje.
        }
        throw new SolicitudInvalidaException("El enlace debe comenzar con http:// o https:// y ser válido.");
    }
}
