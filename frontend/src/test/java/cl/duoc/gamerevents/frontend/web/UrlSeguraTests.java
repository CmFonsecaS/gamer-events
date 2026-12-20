package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UrlSeguraTests {

    private final UrlSegura segura = new UrlSegura();

    @ParameterizedTest
    @ValueSource(strings = {"/img/eventos/copa-andes.svg", "/img/a.png", "/img/a.jpg", "/img/a.jpeg", "/img/a.webp",
            "/eventos/12/portada", "/publicidad/3/imagen"})
    void aceptaImagenesDelSitio(String ruta) {
        assertEquals(ruta, segura.imagen(ruta));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"https://evil.example/a.png", "/img/../secreto.png", "/img/..png", "/img/a.exe",
            "javascript:alert(1)", "/eventos/x/portada", "/publicidad/3/imagen/../x", "//evil/eventos/1/portada"})
    void reemplazaCualquierOtraImagen(String ruta) {
        assertEquals("/img/sin-imagen.svg", segura.imagen(ruta));
    }

    @Test
    void aceptaEnlacesWeb() {
        assertEquals("https://example.com/a", segura.externa(" https://example.com/a "));
        assertEquals("http://example.com", segura.externa("http://example.com"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"javascript:alert(1)", "data:text/html,x", "ftp://example.com", "https:sin-host",
            "/relativa", "https://con espacio"})
    void descartaEnlacesPeligrososOMalFormados(String url) {
        assertNull(segura.externa(url));
    }
}
