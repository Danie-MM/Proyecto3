package cr.petmatchcr.mascotas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
public class SolicitudAdopcion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID solicitudAdopcionId;

    @Column(nullable = false)
    private UUID adoptanteUsuarioId;

    @Column(nullable = false)
    private UUID mascotaId;

    @Column(nullable = false)
    private UUID organizacionId;

    @Column(length=1000, nullable = false)
    private String motivacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoContacto tipoContacto;

    @Column(length=254, nullable = false)
    private String contacto;

    @Column(nullable = false)
    private LocalDateTime contactoAutorizadoEn;

    @Column
    private UUID ultimoDecisorUsuarioId;

    @Column(nullable = false, length = 30)
    private String estado;

    @Version
    @Column(nullable = false)
    private int version;

    @Column(length=1000)
    private String motivoUltimaDecision;
}
