package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class YoutubeUrlTests {

    @ParameterizedTest
    @ValueSource(strings = {
        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "https://youtube.com/watch?feature=share&v=dQw4w9WgXcQ",
        "https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=30",
        "https://youtu.be/dQw4w9WgXcQ",
        "https://youtu.be/dQw4w9WgXcQ?si=abc",
        "https://www.youtube.com/shorts/dQw4w9WgXcQ",
        "https://www.youtube.com/embed/dQw4w9WgXcQ",
        "  https://www.youtube.com/live/dQw4w9WgXcQ  "})
    void aceptaEnlacesOficiales(String url) {
        assertEquals(Optional.of("dQw4w9WgXcQ"), YoutubeUrl.extraerId(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "javascript:alert(1)", "http://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "https://youtube.com.evil.example/watch?v=dQw4w9WgXcQ", "https://evil.example/watch?v=dQw4w9WgXcQ",
        "https://user@www.youtube.com/watch?v=dQw4w9WgXcQ", "https://www.youtube.com:8443/watch?v=dQw4w9WgXcQ",
        "https://www.youtube.com/watch?v=corto", "https://www.youtube.com/watch?v=dQw4w9WgXcQ%22%3E",
        "https://www.youtube.com/channel/dQw4w9WgXcQ", "data:text/html,<script>alert(1)</script>"})
    void rechazaCualquierOtraUrl(String url) {
        assertTrue(YoutubeUrl.extraerId(url).isEmpty());
    }

    @Test
    void rechazaValoresNulosLargosMalFormadosOSinVideo() {
        assertTrue(YoutubeUrl.extraerId(null).isEmpty());
        assertTrue(YoutubeUrl.extraerId("https://youtu.be/" + "a".repeat(200)).isEmpty());
        assertTrue(YoutubeUrl.extraerId("https://youtu.be/con espacio").isEmpty());
        assertTrue(YoutubeUrl.extraerId("https://youtu.be").isEmpty());
        assertTrue(YoutubeUrl.extraerId("https://www.youtube.com/watch").isEmpty());
        assertTrue(YoutubeUrl.extraerId("https://www.youtube.com/watch?sinvalor&t=30").isEmpty());
        assertTrue(YoutubeUrl.extraerId("https:opaca").isEmpty());
    }
}
