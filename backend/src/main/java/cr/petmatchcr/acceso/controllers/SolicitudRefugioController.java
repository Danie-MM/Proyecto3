package cr.petmatchcr.acceso.controllers;

import cr.petmatchcr.acceso.services.SolicitudRefugioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.security.Principal;
import java.util.UUID;
import java.util.List;
import java.util.Map;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Controlador de las solicitudes de refugio.
 */
@RestController
@RequestMapping("/api/v1/solicitudes-refugio")
public class SolicitudRefugioController {

    private final SolicitudRefugioService servicio;

    public SolicitudRefugioController(SolicitudRefugioService servicio) {
        this.servicio = servicio;
    }

    /** Registra una solicitud de refugio. */
    @PostMapping
    @PreAuthorize("hasRole('ADOPTANTE')")
    public ResponseEntity<?> solicitar(Principal usuario) {
        return servicio.solicitar(usuario.getName());
    }

    /** Consulta el estado de la solicitud personal. */
    @GetMapping("/estado")
    public ResponseEntity<?> consultarEstado(Principal usuario) {
        return servicio.consultarEstado(usuario.getName());
    }

    /** Lista las solicitudes pendientes. */
    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<Map<String, Object>> listarPendientes() {
        return servicio.listarPendientes();
    }

    /** Aprueba una solicitud de refugio. */
    @PostMapping("/{idPublico}/aprobar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<?> aprobar(@PathVariable UUID idPublico, Principal administrador) {
        return servicio.resolverSolicitud(administrador.getName(), idPublico, true);
    }

    /** Rechaza una solicitud de refugio. */
    @PostMapping("/{idPublico}/rechazar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<?> rechazar(@PathVariable UUID idPublico, Principal administrador) {
        return servicio.resolverSolicitud(administrador.getName(), idPublico, false);
    }
}