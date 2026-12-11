package cr.petmatchcr.mascotas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
public class EventoSolicitudAdopcion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(name= "solicitud_adopcion_id", nullable = false)
    private UUID solicitudAdopcionId;

    @Column(name = "adopcion_id")
    private UUID adopcionId;

    @Column(name = "actor_usuario_id", nullable = false)
    private UUID actorUsuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "accion", nullable = false)
    private AccionSolicitudAdopcion accion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior")
    private EstadoSolicitudAdopcion estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false)
    private EstadoSolicitudAdopcion estadoNuevo;

    @Column(name = "motivo", length = 1000)
    private String motivo;

    @Column(name = "version_anterior")
    private Integer versionAnterior;

    @Column(name = "version_nueva", nullable = false)
    private Integer versionNueva;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detalle_correccion", columnDefinition = "jsonb")
    private String detalleCorreccion;

    @PrePersist
    private void prepararCreacion() {
        if(creadoEn == null) {
            creadoEn = Instant.now();
        }
    }

}
