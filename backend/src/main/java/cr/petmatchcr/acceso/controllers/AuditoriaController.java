package cr.petmatchcr.acceso.controllers;

import cr.petmatchcr.acceso.dto.EventoAuditoriaResponse;
import cr.petmatchcr.acceso.dto.FiltroAuditoria;
import cr.petmatchcr.acceso.services.AuditoriaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cr.petmatchcr.comun.ErrorApi;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Controlador encargado de consultar los eventos de auditoría.
 */
@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    /**
     * Consulta los eventos registrados según los filtros recibidos.
     * Solo permite el acceso a usuarios administradores.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<EventoAuditoriaResponse> consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fechaFin,
            @RequestParam(required = false) String tipoEvento,
            @RequestParam(required = false) String recursoTipo,
            @RequestParam(required = false) UUID recursoId,
            @RequestParam(defaultValue = "20") int limite,
            @RequestParam(defaultValue = "0") int desplazamiento) {

        FiltroAuditoria filtro = new FiltroAuditoria(
                fechaInicio, fechaFin, tipoEvento, recursoTipo,
                recursoId, limite, desplazamiento);

        return auditoriaService.consultar(filtro);
    }

    /**
     * Devuelve un mensaje cuando los filtros de consulta son incorrectos.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorApi> filtrosInvalidos(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ErrorApi.crear(
                "VALIDACION", "Revisá las fechas y los filtros de auditoría."));
    }
}