package cl.duoc.gamerevents.backend.empresa;

import cl.duoc.gamerevents.backend.evento.FotoContenido;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Imagen que subió la empresa para una publicidad, ya validada y recodificada. */
@Entity
@Table(name = "publicidad_imagen")
public class PublicidadImagen {

    @Id
    @Column(name = "publicidad_id")
    private Long publicidadId;

    private byte[] contenido;

    @Column(name = "tipo_contenido")
    private String tipoContenido;

    protected PublicidadImagen() {
    }

    public PublicidadImagen(Long publicidadId, byte[] contenido, String tipoContenido) {
        this.publicidadId = publicidadId;
        this.contenido = contenido.clone();
        this.tipoContenido = tipoContenido;
    }

    public FotoContenido comoFoto() {
        return new FotoContenido(contenido.clone(), tipoContenido);
    }

    public Long getPublicidadId() { return publicidadId; }
}
