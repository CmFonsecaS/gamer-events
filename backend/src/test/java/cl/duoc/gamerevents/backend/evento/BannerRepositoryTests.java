package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class BannerRepositoryTests {

    @Autowired
    BannerRepository banners;

    @Test
    void soloEntregaBannersActivosEnOrden() {
        var lista = banners.findByActivoTrueOrderByOrdenAsc();
        var orden = lista.stream().map(Banner::getOrden).toList();
        assertFalse(lista.isEmpty());
        assertTrue(lista.stream().allMatch(Banner::isActivo));
        assertEquals(orden.stream().sorted().toList(), orden);
    }
}
