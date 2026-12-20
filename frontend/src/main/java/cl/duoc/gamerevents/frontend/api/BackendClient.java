package cl.duoc.gamerevents.frontend.api;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.gamerevents.frontend.api.ApiModels.Compartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.ComunidadEvento;
import cl.duoc.gamerevents.frontend.api.ApiModels.EventoDetalle;
import cl.duoc.gamerevents.frontend.api.ApiModels.EventoResumen;
import cl.duoc.gamerevents.frontend.api.ApiModels.Filtros;
import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;
import cl.duoc.gamerevents.frontend.api.ApiModels.Inicio;
import cl.duoc.gamerevents.frontend.api.ApiModels.LoginRequest;
import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaValoracion;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoComentario;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoCompartido;
import cl.duoc.gamerevents.frontend.api.ApiModels.CambiosPerfil;
import cl.duoc.gamerevents.frontend.api.ApiModels.Creado;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosMarca;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosPublicidad;
import cl.duoc.gamerevents.frontend.api.ApiModels.Destacado;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaCuenta;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoEvento;
import cl.duoc.gamerevents.frontend.api.ApiModels.PanelEmpresa;
import cl.duoc.gamerevents.frontend.api.ApiModels.Perfil;
import cl.duoc.gamerevents.frontend.api.ApiModels.PerfilActualizado;
import cl.duoc.gamerevents.frontend.api.ApiModels.PresenciaEvento;
import cl.duoc.gamerevents.frontend.api.ApiModels.Publicidad;
import cl.duoc.gamerevents.frontend.api.ApiModels.TokenRenovacion;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoVideo;
import cl.duoc.gamerevents.frontend.web.BusquedaForm;

/**
 * Fachada (patrón Facade) de la comunicación con el backend: los controladores web solo usan esta
 * clase y no conocen URLs, encabezados ni formatos de la API. Todos los datos de eventos vienen de aquí
 * (MySQL vía backend).
 * Los parámetros se envían como variables de plantilla URI, que se codifican siempre
 * (un valor como "{x}" o "&a=b" no puede alterar la consulta).
 */
@Component
public class BackendClient {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final String MENSAJE_NO_DISPONIBLE = "Backend no disponible";

    private final RestClient rest;

    public BackendClient(@Value("${app.backend.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.rest = RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .requestInterceptor(BackendClient::agregarTokenCsrf)
                .build();
    }

    /**
     * El backend exige token CSRF en las peticiones que cambian datos (patrón "double-submit cookie"):
     * se genera un valor aleatorio por petición y se envía en la cookie y en el encabezado.
     */
    private static ClientHttpResponse agregarTokenCsrf(HttpRequest request, byte[] cuerpo,
            ClientHttpRequestExecution ejecucion) throws IOException {
        HttpMethod m = request.getMethod();
        if (m != HttpMethod.GET && m != HttpMethod.HEAD && m != HttpMethod.OPTIONS) {
            byte[] bytes = new byte[32];
            ALEATORIO.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            request.getHeaders().set(HttpHeaders.COOKIE, "XSRF-TOKEN=" + token);
            request.getHeaders().set("X-XSRF-TOKEN", token);
        }
        return ejecucion.execute(request, cuerpo);
    }

    public LoginResponse login(String username, String password) {
        try {
            return rest.post().uri("/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new LoginRequest(username, password))
                    .retrieve()
                    .body(LoginResponse.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                throw new LockedException("Usuario bloqueado temporalmente");
            }
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED || e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                throw new BadCredentialsException("Credenciales no válidas");
            }
            throw new BackendNoDisponibleException("Error del backend en login", e);
        } catch (RestClientException e) {
            throw new BackendNoDisponibleException(MENSAJE_NO_DISPONIBLE, e);
        }
    }

    /** Pide tokens nuevos. Vacío si el backend ya no reconoce la sesión. */
    public Optional<LoginResponse> renovar(String refreshToken) {
        try {
            return Optional.ofNullable(rest.post().uri("/api/sesion/renovar")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new TokenRenovacion(refreshToken))
                    .retrieve()
                    .body(LoginResponse.class));
        } catch (HttpClientErrorException e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new BackendNoDisponibleException(MENSAJE_NO_DISPONIBLE, e);
        }
    }

    /** Cierra la sesión en el backend: sus tokens dejan de servir de inmediato. */
    public void cerrarSesion(String refreshToken) {
        llamar(() -> rest.post().uri("/api/sesion/cerrar")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TokenRenovacion(refreshToken))
                .retrieve()
                .toBodilessEntity());
    }

    public void registrar(NuevaCuenta cuenta) {
        privada(() -> rest.post().uri("/api/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuenta)
                .retrieve()
                .toBodilessEntity());
    }

    public List<Publicidad> publicidad(String seccion) {
        return List.of(llamar(() -> rest.get().uri("/api/publico/publicidad?seccion={s}", seccion)
                .retrieve().body(Publicidad[].class)));
    }

    /** Portada de un evento publicado por un usuario (vacío si todavía no tiene fotos). */
    public Optional<Imagen> portada(long eventoId) {
        return imagenPublica("/api/publico/eventos/{id}/portada", eventoId);
    }

    public Optional<Imagen> imagenPublicidad(long id) {
        return imagenPublica("/api/publico/publicidad/{id}/imagen", id);
    }

    private Optional<Imagen> imagenPublica(String ruta, long id) {
        try {
            return Optional.of(descargar(rest.get().uri(ruta, id)));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new BackendNoDisponibleException(MENSAJE_NO_DISPONIBLE, e);
        }
    }

    private static Imagen descargar(RestClient.RequestHeadersSpec<?> solicitud) {
        ResponseEntity<byte[]> r = solicitud.retrieve().toEntity(byte[].class);
        MediaType tipo = r.getHeaders().getContentType();
        return new Imagen(r.getBody(), tipo == null ? null : tipo.toString());
    }

    public Inicio inicio() {
        return llamar(() -> rest.get().uri("/api/publico/inicio").retrieve().body(Inicio.class));
    }

    public Filtros filtros() {
        return llamar(() -> rest.get().uri("/api/publico/filtros").retrieve().body(Filtros.class));
    }

    public EventoResumen[] buscar(BusquedaForm f) {
        Map<String, Object> params = new LinkedHashMap<>();
        agregar(params, "nombre", f.getNombre());
        agregar(params, "videojuego", f.getVideojuego());
        agregar(params, "categoria", f.getCategoria());
        agregar(params, "ubicacion", f.getUbicacion());
        agregar(params, "desde", f.getDesde());
        agregar(params, "hasta", f.getHasta());
        agregar(params, "modalidad", f.getModalidad());

        return llamar(() -> rest.get()
                .uri(b -> {
                    b.path("/api/publico/eventos");
                    params.keySet().forEach(k -> b.queryParam(k, "{" + k + "}"));
                    return b.build(params);
                })
                .retrieve()
                .body(EventoResumen[].class));
    }

    // ---------- API privada: siempre se envía el JWT de la sesión del usuario ----------

    public EventoDetalle detalle(long id, String token) {
        return privada(() -> rest.get().uri("/api/eventos/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(EventoDetalle.class));
    }

    public ComunidadEvento comunidad(long id, String token) {
        return privada(() -> rest.get().uri("/api/eventos/{id}/comunidad", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(ComunidadEvento.class));
    }

    public Compartido[] muro(String token) {
        return privada(() -> rest.get().uri("/api/comunidad/compartidos")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(Compartido[].class));
    }

    public Imagen foto(long eventoId, long fotoId, String token) {
        return privada(() -> descargar(rest.get().uri("/api/eventos/{id}/fotos/{fotoId}", eventoId, fotoId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))));
    }

    public void subirFoto(long eventoId, byte[] contenido, String nombreArchivo, String descripcion, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", archivo(contenido, nombreArchivo));
        partes.add("descripcion", descripcion);
        enviarPartes(rest.post().uri("/api/eventos/{id}/fotos", eventoId), partes, token);
    }

    private static ByteArrayResource archivo(byte[] contenido, String nombre) {
        return new ByteArrayResource(contenido) {
            @Override
            public String getFilename() {
                return nombre;
            }
        };
    }

    private void enviarPartes(RestClient.RequestBodySpec solicitud, MultiValueMap<String, Object> partes,
            String token) {
        privada(() -> solicitud
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(partes)
                .retrieve()
                .toBodilessEntity());
    }

    public void agregarVideo(long eventoId, NuevoVideo video, String token) {
        enviar(rest.post().uri("/api/eventos/{id}/videos", eventoId), video, token);
    }

    public void comentar(long eventoId, NuevoComentario comentario, String token) {
        enviar(rest.post().uri("/api/eventos/{id}/comentarios", eventoId), comentario, token);
    }

    public void eliminarComentario(long eventoId, long comentarioId, String token) {
        eliminar(rest.delete().uri("/api/eventos/{id}/comentarios/{cid}", eventoId, comentarioId), token);
    }

    public void valorar(long eventoId, NuevaValoracion valoracion, String token) {
        enviar(rest.put().uri("/api/eventos/{id}/valoracion", eventoId), valoracion, token);
    }

    public void compartir(long eventoId, NuevoCompartido compartido, String token) {
        enviar(rest.post().uri("/api/eventos/{id}/compartidos", eventoId), compartido, token);
    }

    // ---------- Perfil ----------

    public Perfil perfil(String token) {
        return leer("/api/perfil", Perfil.class, token);
    }

    public PerfilActualizado actualizarPerfil(CambiosPerfil cambios, String token) {
        return privada(() -> rest.put().uri("/api/perfil")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(cambios)
                .retrieve()
                .body(PerfilActualizado.class));
    }

    // ---------- Publicación y moderación de eventos ----------

    public long publicar(NuevoEvento evento, String token) {
        return privada(() -> rest.post().uri("/api/eventos")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(evento)
                .retrieve()
                .body(Creado.class)).id();
    }

    public void eliminarEvento(long id, String token) {
        eliminar(rest.delete().uri("/api/eventos/{id}", id), token);
    }

    public void destacar(long id, boolean destacado, String token) {
        enviar(rest.put().uri("/api/eventos/{id}/destacado", id), new Destacado(destacado), token);
    }

    public PresenciaEvento presencia(long eventoId, String token) {
        return leer("/api/eventos/" + eventoId + "/marcas", PresenciaEvento.class, token);
    }

    // ---------- Empresas ----------

    public PanelEmpresa empresa(String token) {
        return leer("/api/empresa", PanelEmpresa.class, token);
    }

    /** Crea la marca si id es null; si no, la actualiza. */
    public void guardarMarca(Long id, DatosMarca marca, String token) {
        enviar(id == null ? rest.post().uri("/api/empresa/marcas")
                : rest.put().uri("/api/empresa/marcas/{id}", id), marca, token);
    }

    public void eliminarMarca(long id, String token) {
        eliminar(rest.delete().uri("/api/empresa/marcas/{id}", id), token);
    }

    /** Crea la publicidad si id es null; si no, la actualiza. */
    public void guardarPublicidad(Long id, DatosPublicidad publicidad, String token) {
        enviar(id == null ? rest.post().uri("/api/empresa/publicidades")
                : rest.put().uri("/api/empresa/publicidades/{id}", id), publicidad, token);
    }

    public void eliminarPublicidad(long id, String token) {
        eliminar(rest.delete().uri("/api/empresa/publicidades/{id}", id), token);
    }

    public void subirImagenPublicidad(long id, byte[] contenido, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", archivo(contenido, "imagen"));
        enviarPartes(rest.post().uri("/api/empresa/publicidades/{id}/imagen", id), partes, token);
    }

    // ---------- Apoyo ----------

    private <T> T leer(String ruta, Class<T> tipo, String token) {
        return privada(() -> rest.get().uri(ruta)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(tipo));
    }

    private static void eliminar(RestClient.RequestHeadersSpec<?> solicitud, String token) {
        privada(() -> solicitud
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .toBodilessEntity());
    }

    private void enviar(RestClient.RequestBodySpec solicitud, Object cuerpo, String token) {
        privada(() -> solicitud
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .toBodilessEntity());
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    /**
     * Traduce las respuestas de error del backend: 401 sesión vencida, 404 no existe,
     * 400, 403, 409 y 413 acción rechazada con un mensaje para el usuario.
     */
    private static <T> T privada(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (HttpClientErrorException e) {
            HttpStatusCode estado = e.getStatusCode();
            if (estado.value() == 401) {
                throw new SesionExpiradaException();
            }
            if (estado.value() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            if (estado.value() == 403) {
                throw new AccionRechazadaException("No tienes permiso para realizar esta acción.");
            }
            throw new AccionRechazadaException(mensajeDe(e));
        } catch (RestClientException e) {
            throw new BackendNoDisponibleException(MENSAJE_NO_DISPONIBLE, e);
        }
    }

    private static String mensajeDe(HttpClientErrorException e) {
        try {
            ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
            if (p != null && p.getDetail() != null && p.getDetail().length() <= 200) {
                return p.getDetail();
            }
        } catch (RuntimeException ignorada) {
            // Cuerpo con un formato inesperado: se usa el mensaje genérico.
        }
        return "No se pudo completar la acción. Revisa los datos e inténtalo nuevamente.";
    }

    private static void agregar(Map<String, Object> params, String nombre, Object valor) {
        if (valor != null && !valor.toString().isBlank()) {
            params.put(nombre, valor.toString().trim());
        }
    }

    private static <T> T llamar(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (RestClientException e) {
            throw new BackendNoDisponibleException(MENSAJE_NO_DISPONIBLE, e);
        }
    }
}
