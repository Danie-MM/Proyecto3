package cr.petmatchcr.mascotas.controller;

import cr.petmatchcr.mascotas.dto.EventoSolicitudAdopcionDTO;
import cr.petmatchcr.mascotas.mapper.EventoSolicitudAdopcionMapper;
import cr.petmatchcr.mascotas.service.EventoSolicitudAdopcionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/v1/solicitudes-adopcion")
@Slf4j
public class EventoSolicitudAdopcionController {

    private final EventoSolicitudAdopcionMapper eventoSolicitudAdopcionMapper;
    private final EventoSolicitudAdopcionService eventoSolicitudAdopcionService;

    public EventoSolicitudAdopcionController(EventoSolicitudAdopcionMapper eventoSolicitudAdopcionMapper, EventoSolicitudAdopcionService eventoSolicitudAdopcionService) {
        this.eventoSolicitudAdopcionMapper = eventoSolicitudAdopcionMapper;
        this.eventoSolicitudAdopcionService = eventoSolicitudAdopcionService;
    }

    @GetMapping("/{id}/eventos")
    public ResponseEntity<List<EventoSolicitudAdopcionDTO>> findById(@PathVariable("id") UUID id){
        log.info("Buscando el evento de solicitud por ID.");

        var eventos = eventoSolicitudAdopcionService.findBySolicitudAdopcionId(id);
        var respuesta = eventoSolicitudAdopcionMapper.toDto(eventos);

        return ResponseEntity.ok(respuesta);
    }
}
