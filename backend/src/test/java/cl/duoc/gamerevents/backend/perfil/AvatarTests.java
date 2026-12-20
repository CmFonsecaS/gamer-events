package cl.duoc.gamerevents.backend.perfil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class AvatarTests {

    @Test
    void soloExistenLosDelCatalogo() {
        assertEquals(Optional.of(Avatar.DRAGON), Avatar.desde("dragon"));
        assertTrue(Avatar.desde("DRAGON").isEmpty());
        assertTrue(Avatar.desde("../secreto").isEmpty());
        assertEquals(Avatar.values().length, Avatar.codigos().size());
    }
}
