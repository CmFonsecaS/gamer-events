package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class OrganizadorTests {

    @Test
    void entregaSusDatos() {
        Organizador o = Datos.evento(1L).getOrganizador();
        assertEquals(3L, o.getId());
        assertEquals("Liga Andes", o.getNombre());
        assertEquals("contacto@example.com", o.getEmail());
        assertEquals("https://example.com", o.getSitioWeb());
    }
}
