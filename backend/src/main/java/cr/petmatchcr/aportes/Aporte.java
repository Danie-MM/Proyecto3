package cr.petmatchcr.aportes;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "aportes")
public class Aporte {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull(message = "La organización es obligatoria")
    @Column(name = "organizacion_id", nullable = false)
    private UUID organizacionId;

    @Column(name = "campania_id")
    private UUID campaniaId;

    @NotNull(message = "El donante es obligatorio")
    @Column(name = "donante_id", nullable = false)
    private UUID donanteId;

    @NotNull(message = "El monto en CRC es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    @Column(name = "monto_crc", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoCrc;

    @Column(nullable = false, length = 3)
    private String moneda;

    @Column(nullable = false, length = 20)
    private String estado;

    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres")
    @Column(length = 500)
    private String mensaje;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    @Version
    @Column(nullable = false)
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (this.moneda == null) {
            this.moneda = "CRC";
        }
        if (this.estado == null) {
            this.estado = "PENDIENTE";
        }
        this.creadoEn = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getOrganizacionId() { return organizacionId; }
    public void setOrganizacionId(UUID organizacionId) { this.organizacionId = organizacionId; }

    public UUID getCampaniaId() { return campaniaId; }
    public void setCampaniaId(UUID campaniaId) { this.campaniaId = campaniaId; }

    public UUID getDonanteId() { return donanteId; }
    public void setDonanteId(UUID donanteId) { this.donanteId = donanteId; }

    public BigDecimal getMontoCrc() { return montoCrc; }
    public void setMontoCrc(BigDecimal montoCrc) { this.montoCrc = montoCrc; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}