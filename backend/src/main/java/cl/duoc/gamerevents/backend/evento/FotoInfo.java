package cl.duoc.gamerevents.backend.evento;

/** Datos de una foto sin su contenido binario (autor es null en las fotos del sitio). */
public record FotoInfo(Long id, String url, String descripcion, String autor) {
}
