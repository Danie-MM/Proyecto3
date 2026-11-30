package cr.petmatchcr.aportes;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public class AporteCreacionRequest {

    @NotNull(message = "La organización es obligatoria")
    private UUID organizacionId;

    private UUID campaniaId;

    @NotNull(message = "El donante es obligatorio")
    private UUID donanteId;

    @NotNull(message = "El monto en CRC es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    private BigDecimal montoCrc;

    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres")
    private String mensaje;

    public UUID getOrganizacionId() { return organizacionId; }
    public void setOrganizacionId(UUID organizacionId) { this.organizacionId = organizacionId; }

    public UUID getCampaniaId() { return campaniaId; }
    public void setCampaniaId(UUID campaniaId) { this.campaniaId = campaniaId; }

    public UUID getDonanteId() { return donanteId; }
    public void setDonanteId(UUID donanteId) { this.donanteId = donanteId; }

    public BigDecimal getMontoCrc() { return montoCrc; }
    public void setMontoCrc(BigDecimal montoCrc) { this.montoCrc = montoCrc; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
}