package cl.duoc.gamerevents.backend.comunidad;

/** Promedio y cantidad de valoraciones de un evento (promedio es null si no hay valoraciones). */
public record ResumenValoracion(Double promedio, Long total) {
}
