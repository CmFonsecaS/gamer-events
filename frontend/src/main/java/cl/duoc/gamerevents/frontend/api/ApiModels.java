package cl.duoc.gamerevents.frontend.api;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Datos que entrega la API del backend (mismos nombres de campos que sus DTO). */
public final class ApiModels {

    private ApiModels() {
    }

    public record LoginRequest(String username, String password) {
        @Override
        public String toString() {
            return "LoginRequest[username=" + username + ", password=****]";
        }
    }

    public record LoginResponse(String token, String tipo, long expiraEnSegundos, String username, String nombre,
            String rol, String refreshToken) {
        @Override
        public String toString() {
            return "LoginResponse[nombre=" + nombre + ", rol=" + rol + ", token=****, refreshToken=****]";
        }
    }

    public record EventoResumen(Long id, String nombre, String resumen, String videojuego, String categoria,
            String modalidad, LocalDateTime fechaInicio, String pais, String ciudad, int precio, int cupos,
            int inscritos, String imagenPortada) {
    }

    /** Foto del evento: las subidas por usuarios traen url null y se muestran desde /eventos/{id}/fotos/{fotoId}. */
    public record Foto(Long id, String url, String descripcion, String autor, boolean subida) {
    }

    public record Organizador(String nombre, String email, String sitioWeb) {
    }

    public record EventoDetalle(Long id, String nombre, String resumen, String descripcion, String videojuego,
            String generoVideojuego, String categoria, String modalidad, LocalDateTime fechaInicio,
            LocalDateTime fechaFin, String pais, String ciudad, String direccion, String enlaceAcceso,
            Organizador organizador, String requisitos, String infoInscripcion, int precio, int cupos,
            int inscritos, String imagenPortada, List<Foto> fotos, Servicios servicios, List<Expositor> expositores,
            String publicadoPor, boolean destacado) {
    }

    public record Servicios(boolean estacionamiento, boolean locomocionColectiva, boolean comida,
            boolean alojamiento, String detalle) {
    }

    public record Expositor(String nombre, String tema) {
    }

    public record Inicio(List<EventoResumen> proximos, List<EventoResumen> destacados,
            List<EventoResumen> recientes, List<EventoResumen> populares) {
    }

    /** Publicidad de una marca en una sección del sitio. */
    public record Publicidad(String titulo, String texto, String imagen, String marca, String enlace) {
    }

    public record Opcion(Long id, String nombre) {
    }

    public record Filtros(List<Opcion> videojuegos, List<Opcion> categorias, List<String> paises,
            List<String> ciudades, List<String> modalidades) {
    }

    // ---------- Comunidad ----------

    public record Comentario(Long id, String autor, String texto, LocalDateTime fecha, boolean puedeEliminar) {
    }

    public record Video(Long id, String youtubeId, String titulo, String autor) {
    }

    public record Valoracion(Double promedio, long total, Integer miPuntaje) {

        /** Estrellas llenas para mostrar el promedio (redondeado al entero más cercano). */
        public int estrellas() {
            return promedio == null ? 0 : (int) Math.round(promedio);
        }
    }

    public record ComunidadEvento(List<Comentario> comentarios, List<Video> videos, Valoracion valoracion,
            long vecesCompartido) {
    }

    public record Compartido(Long id, Long eventoId, String evento, String videojuego, String imagenPortada,
            String autor, String mensaje, LocalDateTime fecha) {
    }

    public record NuevoComentario(String texto) {
    }

    public record NuevaValoracion(int puntaje) {
    }

    public record NuevoVideo(String url, String titulo) {
    }

    public record NuevoCompartido(String mensaje) {
    }

    // ---------- Cuentas ----------

    public record TokenRenovacion(String refreshToken) {
        @Override
        public String toString() {
            return "TokenRenovacion[****]";
        }
    }

    public record DatosEmpresa(String nombre, String sitioWeb) {
    }

    /** empresa es null cuando se registra un jugador. */
    public record NuevaCuenta(String nombre, String email, String username, String password, DatosEmpresa empresa) {
        @Override
        public String toString() {
            return "NuevaCuenta[username=" + username + ", password=****]";
        }
    }

    public record AvisoPerfil(String tipo, String titulo, String detalle, Long eventoId, LocalDateTime fecha) {
    }

    public record Perfil(String username, String nombre, String email, String rol, String avatar, List<Long> juegos,
            boolean avisarEventos, boolean avisarComentarios, boolean avisarPromociones, List<String> avatares,
            List<AvisoPerfil> avisos) {
    }

    public record CambiosPerfil(String username, String nombre, String avatar, List<Long> juegos,
            boolean avisarEventos, boolean avisarComentarios, boolean avisarPromociones) {
    }

    /** sesion solo viene si cambió el nombre o el usuario. */
    public record PerfilActualizado(LoginResponse sesion) {
    }

    // ---------- Publicación de eventos ----------

    public record NuevoOrganizador(String nombre, String email, String sitioWeb) {
    }

    public record NuevoEvento(String nombre, String resumen, String descripcion, Long videojuego, Long categoria,
            String modalidad, LocalDateTime fechaInicio, LocalDateTime fechaFin, String pais, String ciudad,
            String direccion, String enlaceAcceso, String requisitos, String infoInscripcion, int precio, int cupos,
            Servicios servicios, List<Expositor> expositores, NuevoOrganizador organizador) {
    }

    public record Destacado(boolean destacado) {
    }

    public record Creado(long id) {
    }

    // ---------- Empresas ----------

    public record Marca(Long id, String nombre, String descripcion, String sitioWeb, List<Long> eventos) {
    }

    public record PublicidadEmpresa(Long id, Long marcaId, String marca, String titulo, String texto, String imagen,
            boolean activo, List<String> secciones) {
    }

    public record PanelEmpresa(String nombre, String sitioWeb, List<Marca> marcas,
            List<PublicidadEmpresa> publicidades, List<Opcion> eventos, List<String> secciones) {
    }

    public record DatosMarca(String nombre, String descripcion, String sitioWeb, List<Long> eventos) {
    }

    public record DatosPublicidad(Long marcaId, String titulo, String texto, boolean activo, List<String> secciones) {
    }

    public record MarcaPresente(String nombre, String descripcion, String sitioWeb) {
    }

    /** Marcas presentes en un evento y su publicidad. */
    public record PresenciaEvento(List<MarcaPresente> marcas, List<Publicidad> publicidad) {
    }

    /** Imagen descargada del backend. */
    public record Imagen(byte[] contenido, String tipo) {

        @Override
        public boolean equals(Object o) {
            return o instanceof Imagen i && Arrays.equals(contenido, i.contenido) && Objects.equals(tipo, i.tipo);
        }

        @Override
        public int hashCode() {
            return 31 * Arrays.hashCode(contenido) + Objects.hashCode(tipo);
        }

        /** No imprime los bytes de la imagen, solo su tamaño. */
        @Override
        public String toString() {
            return "Imagen[tipo=" + tipo + ", bytes=" + (contenido == null ? 0 : contenido.length) + "]";
        }
    }
}
