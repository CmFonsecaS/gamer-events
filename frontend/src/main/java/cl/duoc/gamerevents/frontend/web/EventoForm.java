package cl.duoc.gamerevents.frontend.web;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import cl.duoc.gamerevents.frontend.api.ApiModels.Expositor;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoEvento;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoOrganizador;
import cl.duoc.gamerevents.frontend.api.ApiModels.Servicios;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formulario para publicar un evento. Se valida aquí y nuevamente en el backend.
 * Los expositores se escriben uno por línea, con el formato "Nombre - Tema".
 */
public class EventoForm {

    private static final String SEPARADOR = " - ";
    private static final int MAX_EXPOSITORES = 10;

    @NotBlank(message = "Escribe el nombre del evento.")
    @Size(max = 120, message = "El nombre admite hasta 120 caracteres.")
    private String nombre;

    @NotBlank(message = "Escribe un resumen.")
    @Size(max = 255, message = "El resumen admite hasta 255 caracteres.")
    private String resumen;

    @NotBlank(message = "Escribe la descripción.")
    @Size(max = 4000, message = "La descripción admite hasta 4000 caracteres.")
    private String descripcion;

    @NotNull(message = "Elige un videojuego.")
    private Long videojuego;

    @NotNull(message = "Elige una categoría.")
    private Long categoria;

    @NotNull(message = "Elige la modalidad.")
    @Pattern(regexp = "PRESENCIAL|ONLINE", message = "Modalidad no válida.")
    private String modalidad;

    @NotNull(message = "Indica la fecha y hora de inicio.")
    @Future(message = "La fecha de inicio debe ser futura.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaInicio;

    @NotNull(message = "Indica la fecha y hora de término.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaFin;

    @NotBlank(message = "Escribe el país.")
    @Size(max = 60, message = "El país admite hasta 60 caracteres.")
    private String pais;

    @NotBlank(message = "Escribe la ciudad.")
    @Size(max = 60, message = "La ciudad admite hasta 60 caracteres.")
    private String ciudad;

    @Size(max = 200, message = "La dirección admite hasta 200 caracteres.")
    private String direccion;

    @Size(max = 255, message = "El enlace admite hasta 255 caracteres.")
    private String enlaceAcceso;

    @NotBlank(message = "Escribe los requisitos de participación.")
    @Size(max = 2000, message = "Los requisitos admiten hasta 2000 caracteres.")
    private String requisitos;

    @NotBlank(message = "Explica cómo inscribirse.")
    @Size(max = 2000, message = "La información de inscripción admite hasta 2000 caracteres.")
    private String infoInscripcion;

    @NotNull(message = "Indica el valor (0 si es gratis).")
    @Min(value = 0, message = "El valor no puede ser negativo.")
    @Max(value = 10_000_000, message = "El valor es demasiado alto.")
    private Integer precio;

    @NotNull(message = "Indica los cupos.")
    @Min(value = 1, message = "Debe haber al menos un cupo.")
    @Max(value = 100_000, message = "Los cupos admiten hasta 100.000.")
    private Integer cupos;

    private boolean estacionamiento;

    private boolean locomocionColectiva;

    private boolean comida;

    private boolean alojamiento;

    @Size(max = 255, message = "El detalle de servicios admite hasta 255 caracteres.")
    private String detalleServicios;

    @NotBlank(message = "Escribe el nombre del organizador.")
    @Size(max = 100, message = "El organizador admite hasta 100 caracteres.")
    private String organizadorNombre;

    @NotBlank(message = "Escribe el correo de contacto.")
    @Email(message = "El correo de contacto no es válido.")
    @Size(max = 120, message = "El correo admite hasta 120 caracteres.")
    private String organizadorEmail;

    @Size(max = 200, message = "El sitio web admite hasta 200 caracteres.")
    private String organizadorSitio;

    @Size(max = 2000, message = "La lista de expositores admite hasta 2000 caracteres.")
    private String expositores;

    @Size(max = 200, message = "El enlace del video admite hasta 200 caracteres.")
    private String videoUrl;

    @AssertTrue(message = "La fecha de término no puede ser anterior al inicio.")
    public boolean isRangoFechasValido() {
        return fechaInicio == null || fechaFin == null || !fechaFin.isBefore(fechaInicio);
    }

    @AssertTrue(message = "Un evento presencial necesita una dirección y uno online, un enlace de acceso.")
    public boolean isLugarValido() {
        if ("PRESENCIAL".equals(modalidad)) {
            return tieneTexto(direccion);
        }
        return !"ONLINE".equals(modalidad) || tieneTexto(enlaceAcceso);
    }

    @AssertTrue(message = "Escribe hasta 10 expositores, uno por línea, con el formato \"Nombre - Tema\".")
    public boolean isExpositoresValidos() {
        List<String> lineas = lineasDeExpositores();
        return lineas.size() <= MAX_EXPOSITORES && lineas.stream().allMatch(EventoForm::expositorValido);
    }

    public NuevoEvento comoSolicitud() {
        return new NuevoEvento(nombre, resumen, descripcion, videojuego, categoria, modalidad, fechaInicio, fechaFin,
                pais, ciudad, direccion, enlaceAcceso, requisitos, infoInscripcion, precio, cupos,
                new Servicios(estacionamiento, locomocionColectiva, comida, alojamiento, detalleServicios),
                lineasDeExpositores().stream().map(EventoForm::expositor).toList(),
                new NuevoOrganizador(organizadorNombre, organizadorEmail, organizadorSitio));
    }

    private List<String> lineasDeExpositores() {
        return expositores == null ? List.of()
                : expositores.lines().map(String::strip).filter(l -> !l.isEmpty()).toList();
    }

    private static boolean expositorValido(String linea) {
        int i = linea.indexOf(SEPARADOR);
        return i > 0 && i <= 100 && linea.length() - i - SEPARADOR.length() <= 150;
    }

    private static Expositor expositor(String linea) {
        int i = linea.indexOf(SEPARADOR);
        return new Expositor(linea.substring(0, i).strip(), linea.substring(i + SEPARADOR.length()).strip());
    }

    static boolean tieneTexto(String s) {
        return s != null && !s.isBlank();
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getResumen() {
        return resumen;
    }

    public void setResumen(String resumen) {
        this.resumen = resumen;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Long getVideojuego() {
        return videojuego;
    }

    public void setVideojuego(Long videojuego) {
        this.videojuego = videojuego;
    }

    public Long getCategoria() {
        return categoria;
    }

    public void setCategoria(Long categoria) {
        this.categoria = categoria;
    }

    public String getModalidad() {
        return modalidad;
    }

    public void setModalidad(String modalidad) {
        this.modalidad = modalidad;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDateTime fechaFin) {
        this.fechaFin = fechaFin;
    }

    public String getPais() {
        return pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getEnlaceAcceso() {
        return enlaceAcceso;
    }

    public void setEnlaceAcceso(String enlaceAcceso) {
        this.enlaceAcceso = enlaceAcceso;
    }

    public String getRequisitos() {
        return requisitos;
    }

    public void setRequisitos(String requisitos) {
        this.requisitos = requisitos;
    }

    public String getInfoInscripcion() {
        return infoInscripcion;
    }

    public void setInfoInscripcion(String infoInscripcion) {
        this.infoInscripcion = infoInscripcion;
    }

    public Integer getPrecio() {
        return precio;
    }

    public void setPrecio(Integer precio) {
        this.precio = precio;
    }

    public Integer getCupos() {
        return cupos;
    }

    public void setCupos(Integer cupos) {
        this.cupos = cupos;
    }

    public boolean isEstacionamiento() {
        return estacionamiento;
    }

    public void setEstacionamiento(boolean estacionamiento) {
        this.estacionamiento = estacionamiento;
    }

    public boolean isLocomocionColectiva() {
        return locomocionColectiva;
    }

    public void setLocomocionColectiva(boolean locomocionColectiva) {
        this.locomocionColectiva = locomocionColectiva;
    }

    public boolean isComida() {
        return comida;
    }

    public void setComida(boolean comida) {
        this.comida = comida;
    }

    public boolean isAlojamiento() {
        return alojamiento;
    }

    public void setAlojamiento(boolean alojamiento) {
        this.alojamiento = alojamiento;
    }

    public String getDetalleServicios() {
        return detalleServicios;
    }

    public void setDetalleServicios(String detalleServicios) {
        this.detalleServicios = detalleServicios;
    }

    public String getOrganizadorNombre() {
        return organizadorNombre;
    }

    public void setOrganizadorNombre(String organizadorNombre) {
        this.organizadorNombre = organizadorNombre;
    }

    public String getOrganizadorEmail() {
        return organizadorEmail;
    }

    public void setOrganizadorEmail(String organizadorEmail) {
        this.organizadorEmail = organizadorEmail;
    }

    public String getOrganizadorSitio() {
        return organizadorSitio;
    }

    public void setOrganizadorSitio(String organizadorSitio) {
        this.organizadorSitio = organizadorSitio;
    }

    public String getExpositores() {
        return expositores;
    }

    public void setExpositores(String expositores) {
        this.expositores = expositores;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
    }
}
