package cl.duoc.gamerevents.backend;

import java.time.LocalDateTime;

import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.evento.Categoria;
import cl.duoc.gamerevents.backend.evento.Evento;
import cl.duoc.gamerevents.backend.evento.Modalidad;
import cl.duoc.gamerevents.backend.evento.Organizador;
import cl.duoc.gamerevents.backend.evento.Videojuego;

/** Entidades de ejemplo para las pruebas unitarias (no usan la base de datos). */
public final class Datos {

    public static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 18, 10, 0);

    private Datos() {
    }

    /** Asigna un campo privado de una entidad, igual que lo hace JPA al leerla. */
    public static <T> T con(T entidad, String campo, Object valor) {
        ReflectionTestUtils.setField(entidad, campo, valor);
        return entidad;
    }

    public static Usuario usuario(long id, String username, String rol, boolean activo) {
        Usuario u = new Usuario();
        con(u, "id", id);
        con(u, "username", username);
        con(u, "passwordHash", "hash-" + username);
        con(u, "nombre", "Nombre de " + username);
        con(u, "email", username + "@example.com");
        con(u, "rol", rol);
        return con(u, "activo", activo);
    }

    public static Evento evento(long id) {
        Videojuego juego = new Videojuego();
        con(juego, "id", 1L);
        con(juego, "nombre", "Valorant");
        con(juego, "genero", "FPS");
        Categoria categoria = new Categoria();
        con(categoria, "id", 2L);
        con(categoria, "nombre", "Torneo");
        Organizador organizador = new Organizador();
        con(organizador, "id", 3L);
        con(organizador, "nombre", "Liga Andes");
        con(organizador, "email", "contacto@example.com");
        con(organizador, "sitioWeb", "https://example.com");

        Evento e = new Evento();
        con(e, "id", id);
        con(e, "nombre", "Copa Andes");
        con(e, "resumen", "Resumen");
        con(e, "descripcion", "Descripción");
        con(e, "videojuego", juego);
        con(e, "categoria", categoria);
        con(e, "organizador", organizador);
        con(e, "modalidad", Modalidad.PRESENCIAL);
        con(e, "fechaInicio", INICIO);
        con(e, "fechaFin", INICIO.plusHours(8));
        con(e, "pais", "Chile");
        con(e, "ciudad", "Santiago");
        con(e, "direccion", "Av. Siempre Viva 123");
        con(e, "enlaceAcceso", "https://example.com/sala");
        con(e, "requisitos", "Requisitos");
        con(e, "infoInscripcion", "Inscripción");
        con(e, "precio", 5000);
        con(e, "cupos", 100);
        con(e, "inscritos", 40);
        con(e, "imagenPortada", "/img/eventos/copa.svg");
        return con(e, "fechaPublicacion", INICIO.minusDays(30));
    }
}
