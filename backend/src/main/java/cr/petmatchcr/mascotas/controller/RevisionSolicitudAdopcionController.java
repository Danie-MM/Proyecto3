package cr.petmatchcr.mascotas.controller;

import cr.petmatchcr.mascotas.dto.*;
import cr.petmatchcr.mascotas.mapper.SolicitudAdopcionMapper;
import cr.petmatchcr.mascotas.service.RevisionSolicitudAdopcionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Panel y transiciones de D-03; conserva la sesión y el CSRF comunes de A. */
@RestController
@RequestMapping("/api/v1")
public class RevisionSolicitudAdopcionController {
    private final RevisionSolicitudAdopcionService servicio;
    private final SolicitudAdopcionMapper mapper;

    public RevisionSolicitudAdopcionController(RevisionSolicitudAdopcionService servicio,
            SolicitudAdopcionMapper mapper) {
        this.servicio = servicio;
        this.mapper = mapper;
    }

    @GetMapping("/organizaciones/{organizacionId}/solicitudes-adopcion")
    public ResponseEntity<List<SolicitudAdopcionDTO>> listar(@PathVariable UUID organizacionId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(mapper.toDto(servicio.listar(organizacionId)));
    }

    @PostMapping("/solicitudes-adopcion/{id}/revision")
    public ResponseEntity<SolicitudAdopcionDTO> revisar(@PathVariable UUID id,
            @Valid @RequestBody RevisionSolicitudAdopcionDTO solicitud) {
        return respuesta(mapper.toDto(servicio.revisar(id, solicitud.versionEsperada())));
    }

    @PostMapping("/solicitudes-adopcion/{id}/decision")
    public ResponseEntity<SolicitudAdopcionDTO> decidir(@PathVariable UUID id,
            @Valid @RequestBody DecisionSolicitudAdopcionDTO solicitud) {
        return respuesta(mapper.toDto(servicio.decidir(id, solicitud.versionEsperada(),
                solicitud.estado(), solicitud.motivo())));
    }

    private ResponseEntity<SolicitudAdopcionDTO> respuesta(SolicitudAdopcionDTO solicitud) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(solicitud);
    }
}
