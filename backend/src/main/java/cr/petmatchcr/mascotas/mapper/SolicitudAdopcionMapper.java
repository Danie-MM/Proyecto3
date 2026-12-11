package cr.petmatchcr.mascotas.mapper;

import cr.petmatchcr.mascotas.dto.SolicitudAdopcionDTO;
import cr.petmatchcr.mascotas.model.SolicitudAdopcion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = SolicitudAdopcionMapper.class)
public interface SolicitudAdopcionMapper {

    @Mapping(target = "autorizarContacto", ignore = true)
    SolicitudAdopcionDTO toDto(SolicitudAdopcion solicitudAdopcion);

    List<SolicitudAdopcionDTO> toDto(List<SolicitudAdopcion> solicitudAdopcion);

    SolicitudAdopcion toEntity(SolicitudAdopcionDTO SolicitudAdopcionDto);

}
