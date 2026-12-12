package cr.petmatchcr.mascotas.controller;

import cr.petmatchcr.mascotas.dto.HistorialSolicitudAdopcionDTO;
import cr.petmatchcr.mascotas.model.AccionSolicitudAdopcion;
import cr.petmatchcr.mascotas.service.EventoSolicitudAdopcionService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Consulta autorizada del historial que puede comunicarse al adoptante. */
@RestController
@RequestMapping("/api/v1/solicitudes-adopcion")
public class EventoSolicitudAdopcionController {
    private final EventoSolicitudAdopcionService eventos;

    public EventoSolicitudAdopcionController(EventoSolicitudAdopcionService eventos) {
        this.eventos = eventos;
    }

    @GetMapping({"/{id}/historial", "/{id}/eventos"})
    public ResponseEntity<List<HistorialSolicitudAdopcionDTO>> findById(@PathVariable UUID id) {
        var historial = eventos.findBySolicitudAdopcionId(id).stream()
                .filter(evento -> evento.getAccion() != AccionSolicitudAdopcion.CORRECCION_ADOPCION)
                .map(HistorialSolicitudAdopcionDTO::desde).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(historial);
    }
}