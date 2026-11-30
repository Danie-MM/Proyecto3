package cr.petmatchcr.aportes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class AporteRespuesta {

    private UUID id;
    private UUID organizacionId;
    private UUID campaniaId;
    private UUID donanteId;
    private BigDecimal montoCrc;
    private String moneda;
    private String estado;
    private String mensaje;
    private OffsetDateTime creadoEn;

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
}