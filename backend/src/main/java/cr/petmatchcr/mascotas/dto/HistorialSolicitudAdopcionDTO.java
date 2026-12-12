package cr.petmatchcr.mascotas.dto;

import cr.petmatchcr.mascotas.model.AccionSolicitudAdopcion;
import cr.petmatchcr.mascotas.model.EstadoSolicitudAdopcion;
import cr.petmatchcr.mascotas.model.EventoSolicitudAdopcion;
import java.time.Instant;
import java.util.UUID;

/** Historial comunicable: omite identificadores de actores y detalles internos. */
public record HistorialSolicitudAdopcionDTO(
        UUID id, Instant creadoEn, AccionSolicitudAdopcion accion,
        EstadoSolicitudAdopcion estadoAnterior, EstadoSolicitudAdopcion estadoNuevo,
        String motivo, Integer versionAnterior, Integer versionNueva) {

    public static HistorialSolicitudAdopcionDTO desde(EventoSolicitudAdopcion evento) {
        return new HistorialSolicitudAdopcionDTO(evento.getId(), evento.getCreadoEn(),
                evento.getAccion(), evento.getEstadoAnterior(), evento.getEstadoNuevo(),
                evento.getMotivo(), evento.getVersionAnterior(), evento.getVersionNueva());
    }
}
