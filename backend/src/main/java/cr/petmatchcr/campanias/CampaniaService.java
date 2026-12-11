
package cr.petmatchcr.campanias;

import cr.petmatchcr.acceso.ContextoAccesoLocal;
import cr.petmatchcr.comun.PaginaRespuesta;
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

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CampaniaService {

    private static final ZoneId ZONA_CR =
            ZoneId.of("America/Costa_Rica");

    private static final Set<String> ESTADOS_VALIDOS =
            Set.of("ACTIVA", "PAUSADA", "CERRADA");

    private static final int LONGITUD_MAXIMA_CLAVE = 128;

    private final CampaniaRepository campaniaRepository;
    private final CampaniaIdempotenciaRepository idempotenciaRepository;
    private final ContextoAccesoLocal contextoAccesoLocal;

    public CampaniaService(
            CampaniaRepository campaniaRepository,
            CampaniaIdempotenciaRepository idempotenciaRepository,
            ContextoAccesoLocal contextoAccesoLocal
    ) {
        this.campaniaRepository = campaniaRepository;
        this.idempotenciaRepository = idempotenciaRepository;
        this.contextoAccesoLocal = contextoAccesoLocal;
    }

    @Transactional
    public ResultadoCreacionCampania crearCampania(
            String headerActorId,
            String idempotencyKey,
            CampaniaCreacionRequest request
    ) {

        UUID actorId = contextoAccesoLocal.exigirActorAutenticado(headerActorId);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de la campaña son obligatorios."
            );
        }

        String nombreLimpio = request.getNombre() != null
                ? request.getNombre().trim() : "";

        String descripcionLimpia = request.getDescripcion() != null
                ? request.getDescripcion().trim() : "";

        if (nombreLimpio.length() < 3 || nombreLimpio.length() > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre debe tener entre 3 y 150 caracteres útiles."
            );
        }

        if (descripcionLimpia.isEmpty() || descripcionLimpia.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La descripción debe tener entre 1 y 2000 caracteres útiles."
            );
        }

        if (request.getFechaInicio() == null || request.getFechaFin() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Las fechas de inicio y fin son obligatorias."
            );
        }

        if (request.getFechaFin().isBefore(request.getFechaInicio())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de fin no puede ser anterior a la fecha de inicio."
            );
        }

        // 1. Validar organización y permisos antes de procesar la clave.
        ContextoAccesoLocal.OrganizacionSimulada org =
                contextoAccesoLocal.obtenerOrganizacion(
                        request.getOrganizacionId()
                );

        if (!org.activa()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede crear una campaña en una organización inactiva."
            );
        }

        if (!contextoAccesoLocal.puedeAdministrarOrganizacion(
                actorId, org.id())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos de representación vigente sobre esta organización."
            );
        }

        // 2. La clave de idempotencia es obligatoria.
        String clave = idempotencyKey != null
                ? idempotencyKey.trim() : "";

        if (clave.isEmpty() || clave.length() > LONGITUD_MAXIMA_CLAVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El encabezado Idempotency-Key es obligatorio y debe tener máximo 128 caracteres."
            );
        }

        // 3. Generar una huella SHA-256 del contenido normalizado.
        String huella = calcularHuella(
                org.id().toString(),
                nombreLimpio,
                descripcionLimpia,
                request.getFechaInicio().toString(),
                request.getFechaFin().toString()
        );

        // 4. Reservar la clave de manera atómica en PostgreSQL.
        boolean reservaNueva = idempotenciaRepository.reservar(
                actorId,
                clave,
                huella
        );

        if (!reservaNueva) {

            CampaniaIdempotenciaRepository.Registro previo =
                    idempotenciaRepository.buscar(actorId, clave)
                            .orElseThrow(() -> new IllegalStateException(
                                    "No se encontró la operación de idempotencia reservada."
                            ));

            // Una clave no puede reutilizarse con información diferente.
            if (!previo.huella().equals(huella)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La clave de idempotencia ya fue utilizada con otros datos."
                );
            }

            if (previo.campaniaId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La operación de creación todavía no tiene una campaña asociada."
                );
            }

            Campania existente = campaniaRepository.findById(
                    previo.campaniaId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La campaña asociada a esta operación ya no está disponible."
            ));

            return new ResultadoCreacionCampania(
                    mapearARespuestaCreada(existente),
                    true
            );
        }

        // 5. Crear la campaña.
        Campania nuevaCampania = new Campania();

        nuevaCampania.setOrganizacionId(org.id());
        nuevaCampania.setNombre(nombreLimpio);
        nuevaCampania.setDescripcion(descripcionLimpia);
        nuevaCampania.setFechaInicio(request.getFechaInicio());
        nuevaCampania.setFechaFin(request.getFechaFin());
        nuevaCampania.setCreadoPorId(actorId);

        // Guardar y forzar el INSERT antes de asociar la clave foránea.
        Campania guardada = campaniaRepository.saveAndFlush(nuevaCampania);

        // 6. Asociar la reserva con la campaña dentro de la misma transacción.
        idempotenciaRepository.asociarCampania(
                actorId,
                clave,
                huella,
                guardada.getId()
        );

        return new ResultadoCreacionCampania(
                mapearARespuestaCreada(guardada),
                false
        );
    }

    private String calcularHuella(String... valores) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            for (String valor : valores) {
                byte[] bytes = valor.getBytes(StandardCharsets.UTF_8);

                digest.update(
                        ByteBuffer.allocate(Integer.BYTES)
                                .putInt(bytes.length)
                                .array()
                );

                digest.update(bytes);
            }

            return HexFormat.of().formatHex(digest.digest());

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "No se pudo generar la huella de idempotencia.",
                    ex
            );
        }
    }

    @Transactional(readOnly = true)
    public CampaniaPublicaRespuesta obtenerPorId(UUID id) {
        Campania campania = campaniaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Campaña no encontrada."
                ));

        return mapearARespuestaPublica(campania);
    }

    @Transactional(readOnly = true)
    public PaginaRespuesta<CampaniaPublicaRespuesta> listar(
            UUID organizacionId,
            String estado,
            Boolean vigentes,
            int pagina,
            int limite
    ) {

        int limiteValido = Math.min(Math.max(limite, 1), 100);
        int paginaValida = Math.max(pagina, 0);

        Pageable pageable = PageRequest.of(
                paginaValida,
                limiteValido,
                Sort.by(Sort.Direction.DESC, "creadoEn")
        );

        Specification<Campania> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (organizacionId != null) {
                predicates.add(
                        cb.equal(root.get("organizacionId"), organizacionId)
                );
            }

            if (estado != null && !estado.isBlank()) {
                predicates.add(
                        cb.equal(
                                root.get("estado"),
                                estado.trim().toUpperCase()
                        )
                );
            }

            if (Boolean.TRUE.equals(vigentes)) {
                LocalDate hoyCR = LocalDate.now(ZONA_CR);

                predicates.add(
                        cb.lessThanOrEqualTo(root.get("fechaInicio"), hoyCR)
                );

                predicates.add(
                        cb.greaterThanOrEqualTo(root.get("fechaFin"), hoyCR)
                );

                predicates.add(
                        cb.equal(root.get("estado"), "ACTIVA")
                );

                predicates.add(
                        cb.notEqual(
                                root.get("organizacionId"),
                                ContextoAccesoLocal.ORG_INACTIVA_ID
                        )
                );
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<CampaniaPublicaRespuesta> page =
                campaniaRepository.findAll(spec, pageable)
                        .map(this::mapearARespuestaPublica);

        return PaginaRespuesta.desde(page);
    }

    @Transactional
    public CampaniaPublicaRespuesta cambiarEstado(
            String headerActorId,
            UUID id,
            String nuevoEstado
    ) {

        UUID actorId = contextoAccesoLocal.exigirActorAutenticado(
                headerActorId
        );

        if (nuevoEstado == null ||
                !ESTADOS_VALIDOS.contains(nuevoEstado.trim().toUpperCase())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Estado inválido. Valores permitidos: ACTIVA, PAUSADA, CERRADA."
            );
        }

        Campania campania = campaniaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Campaña no encontrada."
                ));

        if (!contextoAccesoLocal.puedeAdministrarOrganizacion(
                actorId, campania.getOrganizacionId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para administrar campañas de esta organización."
            );
        }

        if ("CERRADA".equals(campania.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede modificar una campaña que ya fue CERRADA."
            );
        }

        campania.setEstado(nuevoEstado.trim().toUpperCase());

        Campania actualizada = campaniaRepository.save(campania);

        return mapearARespuestaPublica(actualizada);
    }

    public CampaniaCreadaRespuesta mapearARespuestaCreada(
            Campania campania
    ) {
        return new CampaniaCreadaRespuesta(
                campania.getId(),
                campania.getOrganizacionId(),
                campania.getCreadoPorId(),
                campania.getNombre(),
                campania.getDescripcion(),
                campania.getFechaInicio(),
                campania.getFechaFin(),
                campania.getEstado(),
                campania.getCreadoEn(),
                campania.getVersion(),
                calcularDisponibilidad(campania)
        );
    }

    public CampaniaPublicaRespuesta mapearARespuestaPublica(
            Campania campania
    ) {
        CampaniaPublicaRespuesta dto = new CampaniaPublicaRespuesta();

        dto.setId(campania.getId());
        dto.setOrganizacionId(campania.getOrganizacionId());
        dto.setNombre(campania.getNombre());
        dto.setDescripcion(campania.getDescripcion());
        dto.setFechaInicio(campania.getFechaInicio());
        dto.setFechaFin(campania.getFechaFin());
        dto.setEstado(campania.getEstado());
        dto.setDisponibleParaAporte(calcularDisponibilidad(campania));

        return dto;
    }

    private boolean calcularDisponibilidad(Campania campania) {
        LocalDate hoyCR = LocalDate.now(ZONA_CR);

        boolean fechasValidas =
                !hoyCR.isBefore(campania.getFechaInicio()) &&
                        !hoyCR.isAfter(campania.getFechaFin());

        boolean estaActiva = "ACTIVA".equals(campania.getEstado());

        boolean orgActiva = contextoAccesoLocal.esOrganizacionActiva(
                campania.getOrganizacionId()
        );

        return fechasValidas && estaActiva && orgActiva;
    }

    public record ResultadoCreacionCampania(
            CampaniaCreadaRespuesta respuesta,
            boolean duplicadaPorIdempotencia
    ) {
    }
}
