package cr.petmatchcr.aportes;

import cr.petmatchcr.comun.PaginaRespuesta;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/aportes")
public class AporteController {

    private final AporteService aporteService;

    public AporteController(AporteService aporteService) {
        this.aporteService = aporteService;
    }

    @PostMapping
    public ResponseEntity<AporteCreadoRespuesta> registrarAporte(
            @RequestHeader(value = "X-Actor-Id", required = false) String actorId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody AporteCreacionRequest request) {

        var resultado = aporteService.registrarAporte(actorId, idempotencyKey, request);
        if (resultado.duplicadoPorIdempotencia()) {
            return ResponseEntity.ok(resultado.respuesta());
        }
        URI location = URI.create("/api/v1/aportes/" + resultado.respuesta().id());
        return ResponseEntity.created(location).body(resultado.respuesta());
    }

    @GetMapping("/{aporteId}")
    public ResponseEntity<AporteDetalleRespuesta> obtenerAportePorId(
            @RequestHeader(value = "X-Actor-Id", required = false) String actorId,
            @PathVariable UUID aporteId) {

        return ResponseEntity.ok(aporteService.obtenerPorId(actorId, aporteId));
    }

    @GetMapping
    public ResponseEntity<PaginaRespuesta<AporteResumenRespuesta>> listarAportes(
            @RequestHeader(value = "X-Actor-Id", required = false) String actorId,
            @RequestParam(required = false) String vista,
            @RequestParam(required = false) UUID organizacionId,
            @RequestParam(required = false) UUID campaniaId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String modo,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int limite) {

        return ResponseEntity.ok(aporteService.listar(
                actorId, vista, organizacionId, campaniaId, estado, desde, hasta, modo, pagina, limite));
    }
}