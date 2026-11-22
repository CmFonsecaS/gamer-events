package cl.duoc.gamerevents.frontend.api;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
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
            throw new BackendNoDisponibleException("Backend no disponible", e);
        }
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
        return privada(() -> {
            ResponseEntity<byte[]> r = rest.get().uri("/api/eventos/{id}/fotos/{fotoId}", eventoId, fotoId)
                    .header(HttpHeaders.AUTHORIZATION, bearer(token))
                    .retrieve()
                    .toEntity(byte[].class);
            MediaType tipo = r.getHeaders().getContentType();
            return new Imagen(r.getBody(), tipo == null ? null : tipo.toString());
        });
    }

    public void subirFoto(long eventoId, byte[] contenido, String nombreArchivo, String descripcion, String token) {
        MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
        partes.add("archivo", new ByteArrayResource(contenido) {
            @Override
            public String getFilename() {
                return nombreArchivo;
            }
        });
        partes.add("descripcion", descripcion);
        privada(() -> rest.post().uri("/api/eventos/{id}/fotos", eventoId)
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
        privada(() -> rest.delete().uri("/api/eventos/{id}/comentarios/{cid}", eventoId, comentarioId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .toBodilessEntity());
    }

    public void valorar(long eventoId, NuevaValoracion valoracion, String token) {
        enviar(rest.put().uri("/api/eventos/{id}/valoracion", eventoId), valoracion, token);
    }

    public void compartir(long eventoId, NuevoCompartido compartido, String token) {
        enviar(rest.post().uri("/api/eventos/{id}/compartidos", eventoId), compartido, token);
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
            throw new BackendNoDisponibleException("Backend no disponible", e);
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
            throw new BackendNoDisponibleException("Backend no disponible", e);
        }
    }
}
