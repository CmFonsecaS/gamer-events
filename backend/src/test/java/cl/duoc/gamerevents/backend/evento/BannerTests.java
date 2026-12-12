package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class BannerTests {

    @Test
    void entregaSusDatos() {
        Banner b = new Banner();
        Datos.con(b, "id", 1L);
        Datos.con(b, "titulo", "Tienda");
        Datos.con(b, "texto", "Oferta");
        Datos.con(b, "imagen", "/img/banners/tienda.svg");
        Datos.con(b, "activo", true);
        Datos.con(b, "orden", 2);
        assertEquals(1L, b.getId());
        assertEquals("Tienda", b.getTitulo());
        assertEquals("Oferta", b.getTexto());
        assertEquals("/img/banners/tienda.svg", b.getImagen());
        assertTrue(b.isActivo());
        assertEquals(2, b.getOrden());
    }
}
