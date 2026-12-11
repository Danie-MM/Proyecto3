package cr.petmatchcr.mascotas.mapper;

import cr.petmatchcr.mascotas.dto.EventoSolicitudAdopcionDTO;
import cr.petmatchcr.mascotas.model.EventoSolicitudAdopcion;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface EventoSolicitudAdopcionMapper {

    EventoSolicitudAdopcionDTO toDto(EventoSolicitudAdopcion evento);

    List<EventoSolicitudAdopcionDTO> toDto(List<EventoSolicitudAdopcion> evento);

}
