package cl.duoc.gamerevents.frontend.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.LoginRequest;
import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;
import cl.duoc.gamerevents.frontend.api.ApiModels.Valoracion;

class ApiModelsTests {

    @Test
    void niLaContrasenaNiElTokenAparecenAlImprimir() {
        assertFalse(new LoginRequest("jugador1", "Secreta#1").toString().contains("Secreta#1"));
        assertFalse(new LoginResponse("jwt-secreto", "Bearer", 1800, "ana", "Ana", "USER", "r").toString().contains("jwt-secreto"));
    }

    /** El redondeo es simétrico: 2,4 baja a 2 y 2,5 sube a 3. Sin votos no hay estrellas. */
    @ParameterizedTest
    @CsvSource({",0", "1.0,1", "2.4,2", "2.5,3", "5.0,5"})
    void estrellasSegunElPromedio(Double promedio, int esperadas) {
        assertEquals(esperadas, new Valoracion(promedio, 1, null).estrellas());
    }

    @Test
    void lasImagenesSeComparanPorContenidoYNoImprimenSusBytes() {
        Imagen a = new Imagen(new byte[] {1, 2}, "image/png");
        Imagen igual = new Imagen(new byte[] {1, 2}, "image/png");
        assertEquals(a, igual);
        assertEquals(a.hashCode(), igual.hashCode());
        assertNotEquals(a, new Imagen(new byte[] {9}, "image/png"));
        assertNotEquals(a, new Imagen(new byte[] {1, 2}, "image/jpeg"));
        Object otroTipo = "otra cosa";
        assertNotEquals(a, otroTipo);
        assertEquals("Imagen[tipo=image/png, bytes=2]", a.toString());
        assertEquals("Imagen[tipo=null, bytes=0]", new Imagen(null, null).toString());
    }
}
