package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ModalidadTests {

    @Test
    void soloExistenDosModalidades() {
        assertArrayEquals(new Modalidad[] {Modalidad.PRESENCIAL, Modalidad.ONLINE}, Modalidad.values());
        assertThrows(IllegalArgumentException.class, () -> Modalidad.valueOf("OTRA"));
    }
}
