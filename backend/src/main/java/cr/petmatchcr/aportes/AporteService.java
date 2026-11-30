package cr.petmatchcr.aportes;

import cr.petmatchcr.campanias.Campania;
import cr.petmatchcr.campanias.CampaniaRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AporteService {

    private static final ZoneId ZONA_CR = ZoneId.of("America/Costa_Rica");

    private final AporteRepository aporteRepository;
    private final CampaniaRepository campaniaRepository;
    private final Map<String, AporteRespuesta> idempotencyCache = new ConcurrentHashMap<>();

    public AporteService(AporteRepository aporteRepository, CampaniaRepository campaniaRepository) {
        this.aporteRepository = aporteRepository;
        this.campaniaRepository = campaniaRepository;
    }

    @Transactional
    public ResultadoRegistroAporte registrarAporte(String idempotencyKey, AporteCreacionRequest request) {
        if (idempotencyKey != null && !idempotencyKey.isBlank() && idempotencyCache.containsKey(idempotencyKey)) {
            return new ResultadoRegistroAporte(idempotencyCache.get(idempotencyKey), true);
        }

        if (request.getMontoCrc() == null || request.getMontoCrc().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El monto del aporte debe ser mayor a cero.");
        }

        if (request.getCampaniaId() != null) {
            Campania campania = campaniaRepository.findById(request.getCampaniaId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "La campaña indicada no existe."));

            if (!campania.getOrganizacionId().equals(request.getOrganizacionId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La campaña no pertenece a la organización indicada.");
            }

            LocalDate hoyCR = LocalDate.now(ZONA_CR);
            boolean fechasValidas = !hoyCR.isBefore(campania.getFechaInicio()) && !hoyCR.isAfter(campania.getFechaFin());
            boolean estaActiva = "ACTIVA".equals(campania.getEstado());

            if (!(fechasValidas && estaActiva)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La campaña no está disponible para recibir aportes (inactiva o fuera de fechas vigentes).");
            }
        }

        Aporte nuevoAporte = new Aporte();
        nuevoAporte.setOrganizacionId(request.getOrganizacionId());
        nuevoAporte.setCampaniaId(request.getCampaniaId());
        nuevoAporte.setDonanteId(request.getDonanteId());
        nuevoAporte.setMontoCrc(request.getMontoCrc());
        nuevoAporte.setMoneda("CRC");
        nuevoAporte.setEstado("PENDIENTE");
        if (request.getMensaje() != null && !request.getMensaje().isBlank()) {
            nuevoAporte.setMensaje(request.getMensaje().trim());
        }

        Aporte guardado = aporteRepository.save(nuevoAporte);
        AporteRespuesta respuesta = mapearARespuesta(guardado);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyCache.put(idempotencyKey, respuesta);
        }

        return new ResultadoRegistroAporte(respuesta, false);
    }

    @Transactional(readOnly = true)
    public AporteRespuesta obtenerPorId(UUID id) {
        Aporte aporte = aporteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aporte no encontrado."));
        return mapearARespuesta(aporte);
    }

    @Transactional(readOnly = true)
    public Page<AporteRespuesta> listar(UUID organizacionId, UUID campaniaId, UUID donanteId, String estado, int page, int size) {
        int tamanoValido = Math.min(Math.max(size, 1), 100);
        int paginaValida = Math.max(page, 0);
        Pageable pageable = PageRequest.of(paginaValida, tamanoValido, Sort.by(Sort.Direction.DESC, "creadoEn"));

        Specification<Aporte> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (organizacionId != null) {
                predicates.add(cb.equal(root.get("organizacionId"), organizacionId));
            }
            if (campaniaId != null) {
                predicates.add(cb.equal(root.get("campaniaId"), campaniaId));
            }
            if (donanteId != null) {
                predicates.add(cb.equal(root.get("donanteId"), donanteId));
            }
            if (estado != null && !estado.isBlank()) {
                predicates.add(cb.equal(root.get("estado"), estado.trim().toUpperCase()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return aporteRepository.findAll(spec, pageable).map(this::mapearARespuesta);
    }

    public AporteRespuesta mapearARespuesta(Aporte aporte) {
        AporteRespuesta dto = new AporteRespuesta();
        dto.setId(aporte.getId());
        dto.setOrganizacionId(aporte.getOrganizacionId());
        dto.setCampaniaId(aporte.getCampaniaId());
        dto.setDonanteId(aporte.getDonanteId());
        dto.setMontoCrc(aporte.getMontoCrc());
        dto.setMoneda(aporte.getMoneda());
        dto.setEstado(aporte.getEstado());
        dto.setMensaje(aporte.getMensaje());
        dto.setCreadoEn(aporte.getCreadoEn());
        return dto;
    }

    public record ResultadoRegistroAporte(AporteRespuesta respuesta, boolean duplicadoPorIdempotencia) {}
}