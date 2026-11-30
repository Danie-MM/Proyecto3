package cr.petmatchcr.campanias;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CampaniaService {

    private static final ZoneId ZONA_CR = ZoneId.of("America/Costa_Rica");
    private static final Set<String> ESTADOS_VALIDOS = Set.of("ACTIVA", "PAUSADA", "CERRADA");

    private final CampaniaRepository campaniaRepository;
    private final Map<String, CampaniaPublicaRespuesta> idempotencyCache = new ConcurrentHashMap<>();

    public CampaniaService(CampaniaRepository campaniaRepository) {
        this.campaniaRepository = campaniaRepository;
    }

    @Transactional
    public ResultadoCreacionCampania crearCampania(String idempotencyKey, CampaniaCreacionRequest request) {
        if (idempotencyKey != null && !idempotencyKey.isBlank() && idempotencyCache.containsKey(idempotencyKey)) {
            return new ResultadoCreacionCampania(idempotencyCache.get(idempotencyKey), true);
        }

        if (request.getFechaFin().isBefore(request.getFechaInicio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha de fin no puede ser anterior a la fecha de inicio.");
        }

        Campania nuevaCampania = new Campania();
        nuevaCampania.setOrganizacionId(request.getOrganizacionId());
        nuevaCampania.setNombre(request.getNombre().trim());
        nuevaCampania.setDescripcion(request.getDescripcion().trim());
        nuevaCampania.setFechaInicio(request.getFechaInicio());
        nuevaCampania.setFechaFin(request.getFechaFin());
        nuevaCampania.setCreadoPorId(UUID.randomUUID());

        Campania guardada = campaniaRepository.save(nuevaCampania);
        CampaniaPublicaRespuesta respuesta = mapearARespuestaPublica(guardada);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyCache.put(idempotencyKey, respuesta);
        }

        return new ResultadoCreacionCampania(respuesta, false);
    }

    @Transactional(readOnly = true)
    public CampaniaPublicaRespuesta obtenerPorId(UUID id) {
        Campania campania = campaniaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaña no encontrada."));
        return mapearARespuestaPublica(campania);
    }

    @Transactional(readOnly = true)
    public Page<CampaniaPublicaRespuesta> listar(UUID organizacionId, String estado, Boolean vigentes, int page, int size) {
        int tamanoValido = Math.min(Math.max(size, 1), 100);
        int paginaValida = Math.max(page, 0);
        Pageable pageable = PageRequest.of(paginaValida, tamanoValido);

        Specification<Campania> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (organizacionId != null) {
                predicates.add(cb.equal(root.get("organizacionId"), organizacionId));
            }
            if (estado != null && !estado.isBlank()) {
                predicates.add(cb.equal(root.get("estado"), estado.trim().toUpperCase()));
            }
            if (Boolean.TRUE.equals(vigentes)) {
                LocalDate hoyCR = LocalDate.now(ZONA_CR);
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaInicio"), hoyCR));
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaFin"), hoyCR));
                predicates.add(cb.equal(root.get("estado"), "ACTIVA"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return campaniaRepository.findAll(spec, pageable).map(this::mapearARespuestaPublica);
    }

    @Transactional
    public CampaniaPublicaRespuesta cambiarEstado(UUID id, String nuevoEstado) {
        if (nuevoEstado == null || !ESTADOS_VALIDOS.contains(nuevoEstado.trim().toUpperCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Estado inválido. Valores permitidos: ACTIVA, PAUSADA, CERRADA.");
        }

        Campania campania = campaniaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaña no encontrada."));

        if ("CERRADA".equals(campania.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se puede modificar una campaña que ya fue CERRADA.");
        }

        campania.setEstado(nuevoEstado.trim().toUpperCase());
        Campania actualizada = campaniaRepository.save(campania);
        return mapearARespuestaPublica(actualizada);
    }

    public CampaniaPublicaRespuesta mapearARespuestaPublica(Campania campania) {
        CampaniaPublicaRespuesta dto = new CampaniaPublicaRespuesta();
        dto.setId(campania.getId());
        dto.setOrganizacionId(campania.getOrganizacionId());
        dto.setNombre(campania.getNombre());
        dto.setDescripcion(campania.getDescripcion());
        dto.setFechaInicio(campania.getFechaInicio());
        dto.setFechaFin(campania.getFechaFin());
        dto.setEstado(campania.getEstado());

        LocalDate hoyCR = LocalDate.now(ZONA_CR);
        boolean fechasValidas = !hoyCR.isBefore(campania.getFechaInicio()) && !hoyCR.isAfter(campania.getFechaFin());
        boolean estaActiva = "ACTIVA".equals(campania.getEstado());

        dto.setDisponibleParaAporte(fechasValidas && estaActiva);
        return dto;
    }

    public record ResultadoCreacionCampania(CampaniaPublicaRespuesta respuesta, boolean duplicadaPorIdempotencia) {}
}