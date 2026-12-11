package cr.petmatchcr.campanias;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CampaniaCreadaRespuesta(
        UUID id,
        UUID organizacionId,
        UUID creadoPorId,
        String nombre,
        String descripcion,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        String estado,
        OffsetDateTime creadoEn,
        Long version,
        Boolean disponibleParaAporte
) {}