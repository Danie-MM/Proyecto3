package cr.petmatchcr.mascotas.dto;

import cr.petmatchcr.mascotas.model.AccionSolicitudAdopcion;
import cr.petmatchcr.mascotas.model.EstadoSolicitudAdopcion;

import java.time.Instant;
import java.util.UUID;

public record EventoSolicitudAdopcionDTO(
        UUID id,
        Instant creadoEn,
        UUID solicitudAdopcionId,
        UUID adopcionId,
        UUID actorUsuarioId,
        AccionSolicitudAdopcion accion,
        EstadoSolicitudAdopcion estadoAnterior,
        EstadoSolicitudAdopcion estadoNuevo,
        String motivo,
        Integer versionAnterior,
        Integer versionNueva,
        String detalleCorreccion
) {
}
