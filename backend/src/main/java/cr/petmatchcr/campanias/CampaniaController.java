package cr.petmatchcr.campanias;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/campanias")
public class CampaniaController {

    private final CampaniaService campaniaService;

    public CampaniaController(CampaniaService campaniaService) {
        this.campaniaService = campaniaService;
    }

    @PostMapping
    public ResponseEntity<CampaniaPublicaRespuesta> crearCampania(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CampaniaCreacionRequest request) {

        var resultado = campaniaService.crearCampania(idempotencyKey, request);
        if (resultado.duplicadaPorIdempotencia()) {
            return ResponseEntity.ok(resultado.respuesta());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado.respuesta());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CampaniaPublicaRespuesta> obtenerCampaniaPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(campaniaService.obtenerPorId(id));
    }

    @GetMapping
    public ResponseEntity<Page<CampaniaPublicaRespuesta>> listarCampanias(
            @RequestParam(required = false) UUID organizacionId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Boolean vigentes,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(campaniaService.listar(organizacionId, estado, vigentes, page, size));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<CampaniaPublicaRespuesta> cambiarEstadoCampania(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {

        String nuevoEstado = body != null ? body.get("estado") : null;
        return ResponseEntity.ok(campaniaService.cambiarEstado(id, nuevoEstado));
    }
}