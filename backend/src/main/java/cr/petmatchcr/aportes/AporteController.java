package cr.petmatchcr.aportes;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/aportes")
public class AporteController {

    private final AporteService aporteService;

    public AporteController(AporteService aporteService) {
        this.aporteService = aporteService;
    }

    @PostMapping
    public ResponseEntity<AporteRespuesta> registrarAporte(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody AporteCreacionRequest request) {

        var resultado = aporteService.registrarAporte(idempotencyKey, request);
        if (resultado.duplicadoPorIdempotencia()) {
            return ResponseEntity.ok(resultado.respuesta());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado.respuesta());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AporteRespuesta> obtenerAportePorId(@PathVariable UUID id) {
        return ResponseEntity.ok(aporteService.obtenerPorId(id));
    }

    @GetMapping
    public ResponseEntity<Page<AporteRespuesta>> listarAportes(
            @RequestParam(required = false) UUID organizacionId,
            @RequestParam(required = false) UUID campaniaId,
            @RequestParam(required = false) UUID donanteId,
            @RequestParam(required = false) String estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(aporteService.listar(organizacionId, campaniaId, donanteId, estado, page, size));
    }
}