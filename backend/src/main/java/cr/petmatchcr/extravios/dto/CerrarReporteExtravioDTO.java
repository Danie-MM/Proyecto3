
package cr.petmatchcr.extravios.dto;

import cr.petmatchcr.extravios.model.EstadoReporteExtravio;

public record CerrarReporteExtravioDTO(

        EstadoReporteExtravio estado,

        String motivoCierre,

        Integer version

) {}
