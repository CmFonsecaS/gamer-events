package cl.duoc.gamerevents.backend.comunidad;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Obtiene el identificador de un video a partir de un enlace de YouTube.
 * Solo acepta https y los dominios oficiales; cualquier otra URL se rechaza. La página arma luego el
 * reproductor con este identificador, así que nunca se inserta en el sitio una URL escrita por el usuario.
 */
public final class YoutubeUrl {

    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9_-]{11}$");
    private static final Set<String> HOSTS_YOUTUBE = Set.of("youtube.com", "www.youtube.com", "m.youtube.com");

    private YoutubeUrl() {
    }

    public static Optional<String> extraerId(String url) {
        if (url == null || url.isBlank() || url.length() > 200) {
            return Optional.empty();
        }
        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        String ruta = uri.getPath() == null ? "" : uri.getPath();
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null || uri.getPort() != -1) {
            return Optional.empty();
        }

        String candidato = null;
        if ("youtu.be".equals(host)) {
            candidato = ruta.startsWith("/") ? ruta.substring(1) : ruta;
        } else if (HOSTS_YOUTUBE.contains(host)) {
            if ("/watch".equals(ruta)) {
                candidato = parametro(uri.getRawQuery(), "v");
            } else if (ruta.startsWith("/shorts/") || ruta.startsWith("/embed/") || ruta.startsWith("/live/")) {
                candidato = ruta.substring(ruta.indexOf('/', 1) + 1);
            }
        }
        return Optional.ofNullable(candidato).filter(id -> ID.matcher(id).matches());
    }

    private static String parametro(String query, String nombre) {
        if (query == null) {
            return null;
        }
        for (String par : query.split("&")) {
            int igual = par.indexOf('=');
            if (igual > 0 && par.substring(0, igual).equals(nombre)) {
                return par.substring(igual + 1);
            }
        }
        return null;
    }
}
