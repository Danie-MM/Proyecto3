package cr.petmatchcr.aportes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class AporteCreacionRequest {

    @NotNull(message = "La organización es obligatoria")
    private UUID organizacionId;

    private UUID campaniaId;

    @NotNull(message = "El monto es obligatorio")
    private Object monto;

    @NotBlank(message = "La moneda es obligatoria")
    private String moneda;

    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres")
    private String mensaje;

    // Campos prohibidos para el cliente (si los envía en el JSON, el servicio responde 400)
    private Object donanteId;
    private Object estado;
    private Object modo;
    private Object referenciaOperacion;

    public UUID getOrganizacionId() { return organizacionId; }
    public void setOrganizacionId(UUID organizacionId) { this.organizacionId = organizacionId; }

    public UUID getCampaniaId() { return campaniaId; }
    public void setCampaniaId(UUID campaniaId) { this.campaniaId = campaniaId; }

    public Object getMonto() { return monto; }
    public void setMonto(Object monto) { this.monto = monto; }

    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public Object getDonanteId() { return donanteId; }
    public void setDonanteId(Object donanteId) { this.donanteId = donanteId; }

    public Object getEstado() { return estado; }
    public void setEstado(Object estado) { this.estado = estado; }

    public Object getModo() { return modo; }
    public void setModo(Object modo) { this.modo = modo; }

    public Object getReferenciaOperacion() { return referenciaOperacion; }
    public void setReferenciaOperacion(Object referenciaOperacion) { this.referenciaOperacion = referenciaOperacion; }
}