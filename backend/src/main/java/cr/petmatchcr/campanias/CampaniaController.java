package cr.petmatchcr.campanias;

import cr.petmatchcr.comun.PaginaRespuesta;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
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
    public ResponseEntity<CampaniaCreadaRespuesta> crearCampania(
            @RequestHeader(value = "X-Actor-Id", required = false) String actorId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CampaniaCreacionRequest request) {

        var resultado = campaniaService.crearCampania(actorId, idempotencyKey, request);
        if (resultado.duplicadaPorIdempotencia()) {
            return ResponseEntity.ok(resultado.respuesta());
        }
        URI location = URI.create("/api/v1/campanias/" + resultado.respuesta().id());
        return ResponseEntity.created(location).body(resultado.respuesta());
    }

    @GetMapping("/{campaniaId}")
    public ResponseEntity<CampaniaPublicaRespuesta> obtenerCampaniaPorId(@PathVariable UUID campaniaId) {
        return ResponseEntity.ok(campaniaService.obtenerPorId(campaniaId));
    }

    @GetMapping
    public ResponseEntity<PaginaRespuesta<CampaniaPublicaRespuesta>> listarCampanias(
            @RequestParam(required = false) UUID organizacionId,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Boolean vigentes,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int limite) {

        return ResponseEntity.ok(campaniaService.listar(organizacionId, estado, vigentes, pagina, limite));
    }

    @PatchMapping("/{campaniaId}/estado")
    public ResponseEntity<CampaniaPublicaRespuesta> cambiarEstadoCampania(
            @RequestHeader(value = "X-Actor-Id", required = false) String actorId,
            @PathVariable UUID campaniaId,
            @RequestBody Map<String, String> body) {

        String nuevoEstado = body != null ? body.get("estado") : null;
        return ResponseEntity.ok(campaniaService.cambiarEstado(actorId, campaniaId, nuevoEstado));
    }
}