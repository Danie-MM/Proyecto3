package cr.petmatchcr.aportes;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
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

    @Column(name = "referencia_operacion", nullable = false, unique = true, updatable = false)
    private UUID referenciaOperacion;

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
    @DecimalMax(value = "999999999999.99", message = "El monto supera el máximo permitido")
    @Column(name = "monto_crc", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoCrc;

    @Column(nullable = false, length = 3)
    private String moneda;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(nullable = false, length = 20)
    private String modo;

    @Column(name = "conciliacion_pendiente", nullable = false)
    private Boolean conciliacionPendiente;

    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres")
    @Column(length = 500)
    private String mensaje;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "confirmado_en")
    private OffsetDateTime confirmadoEn;

    @Version
    @Column(nullable = false)
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (this.referenciaOperacion == null) {
            this.referenciaOperacion = UUID.randomUUID();
        }
        this.moneda = "CRC";
        this.estado = "PENDIENTE";
        this.modo = "PRUEBA";
        this.conciliacionPendiente = false;
        this.creadoEn = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getReferenciaOperacion() { return referenciaOperacion; }
    public void setReferenciaOperacion(UUID referenciaOperacion) { this.referenciaOperacion = referenciaOperacion; }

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

    public String getModo() { return modo; }
    public void setModo(String modo) { this.modo = modo; }

    public Boolean getConciliacionPendiente() { return conciliacionPendiente; }
    public void setConciliacionPendiente(Boolean conciliacionPendiente) { this.conciliacionPendiente = conciliacionPendiente; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }

    public OffsetDateTime getConfirmadoEn() { return confirmadoEn; }
    public void setConfirmadoEn(OffsetDateTime confirmadoEn) { this.confirmadoEn = confirmadoEn; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}