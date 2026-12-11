package cr.petmatchcr.aportes;

import cr.petmatchcr.acceso.ContextoAccesoLocal;
import cr.petmatchcr.campanias.Campania;
import cr.petmatchcr.campanias.CampaniaRepository;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AporteService {

    private static final ZoneId ZONA_CR =
            ZoneId.of("America/Costa_Rica");

    private static final Pattern PATRON_MONTO_TEXTUAL =
            Pattern.compile("^(0|[1-9]\\d*)(\\.\\d{1,2})?$");

    private static final BigDecimal MONTO_MINIMO =
            new BigDecimal("0.01");

    private static final BigDecimal MONTO_MAXIMO =
            new BigDecimal("999999999999.99");

    private final AporteRepository aporteRepository;
    private final AporteIdempotenciaRepository aporteIdempotenciaRepository;
    private final CampaniaRepository campaniaRepository;
    private final ContextoAccesoLocal contextoAccesoLocal;

    public AporteService(
            AporteRepository aporteRepository,
            AporteIdempotenciaRepository aporteIdempotenciaRepository,
            CampaniaRepository campaniaRepository,
            ContextoAccesoLocal contextoAccesoLocal) {

        this.aporteRepository = aporteRepository;
        this.aporteIdempotenciaRepository = aporteIdempotenciaRepository;
        this.campaniaRepository = campaniaRepository;
        this.contextoAccesoLocal = contextoAccesoLocal;
    }

    // =========================================================
    // REGISTRAR APORTE CON IDEMPOTENCIA PERSISTENTE
    // =========================================================

    @Transactional
    public ResultadoRegistroAporte registrarAporte(
            String headerActorId,
            String idempotencyKey,
            AporteCreacionRequest request) {

        UUID actorId =
                contextoAccesoLocal.exigirActorAutenticado(headerActorId);

        if (request.getDonanteId() != null
                || request.getEstado() != null
                || request.getModo() != null
                || request.getReferenciaOperacion() != null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se permite enviar donanteId, estado, modo ni referenciaOperacion en la solicitud."
            );
        }

        if (request.getMoneda() == null
                || !"CRC".equals(request.getMoneda().trim())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La moneda debe ser exactamente CRC."
            );
        }

        BigDecimal montoDecimal =
                validarYParsearMontoTextual(request.getMonto());

        String mensajeLimpio =
                (request.getMensaje() != null && !request.getMensaje().isBlank())
                        ? request.getMensaje().trim()
                        : null;

        String clave =
                (idempotencyKey != null && !idempotencyKey.isBlank())
                        ? idempotencyKey.trim()
                        : null;

        if (clave != null && clave.length() > 128) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La clave de idempotencia no puede superar 128 caracteres."
            );
        }

        String huella = generarHuella(
                request.getOrganizacionId(),
                request.getCampaniaId(),
                montoDecimal,
                "CRC",
                mensajeLimpio
        );

        return ejecutarRegistroConIdempotencia(
                actorId,
                clave,
                huella,
                request,
                montoDecimal,
                mensajeLimpio
        );
    }

    // =========================================================
    // PROCESAMIENTO TRANSACCIONAL DEL APORTE
    // =========================================================

    private ResultadoRegistroAporte ejecutarRegistroConIdempotencia(
            UUID actorId,
            String clave,
            String huella,
            AporteCreacionRequest request,
            BigDecimal montoDecimal,
            String mensajeLimpio) {

        // 1. Reservar la clave directamente en PostgreSQL.
        if (clave != null) {

            boolean reservada =
                    aporteIdempotenciaRepository.reservar(
                            actorId,
                            clave,
                            huella
                    );

            // 2. Si ya existe, comprobar la huella anterior.
            if (!reservada) {

                AporteIdempotenciaRepository.Registro previo =
                        aporteIdempotenciaRepository.buscar(actorId, clave)
                                .orElseThrow(() ->
                                        new ResponseStatusException(
                                                HttpStatus.CONFLICT,
                                                "No se pudo recuperar la solicitud de idempotencia."
                                        )
                                );

                // La misma clave no puede utilizarse con otros datos.
                if (!previo.huella().equals(huella)) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "La clave de idempotencia ya fue utilizada con otros datos."
                    );
                }

                if (previo.aporteId() == null) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "La solicitud de idempotencia todavía no tiene un aporte asociado."
                    );
                }

                // 3. Recuperar el aporte que ya fue creado.
                Aporte existente =
                        aporteRepository.findById(previo.aporteId())
                                .orElseThrow(() ->
                                        new IllegalStateException(
                                                "No se encontró el aporte asociado a la clave de idempotencia."
                                        )
                                );

                return new ResultadoRegistroAporte(
                        mapearARespuestaCreada(existente),
                        true
                );
            }
        }

        // =====================================================
        // VALIDACIONES DE ORGANIZACIÓN Y CAMPAÑA
        // =====================================================

        ContextoAccesoLocal.OrganizacionSimulada org =
                contextoAccesoLocal.obtenerOrganizacion(
                        request.getOrganizacionId()
                );

        if (!org.activa()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La organización indicada no está activa."
            );
        }

        if (request.getCampaniaId() != null) {

            Campania campania =
                    campaniaRepository.findById(request.getCampaniaId())
                            .orElseThrow(() ->
                                    new ResponseStatusException(
                                            HttpStatus.NOT_FOUND,
                                            "La campaña indicada no existe."
                                    )
                            );

            if (!campania.getOrganizacionId().equals(org.id())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La campaña no pertenece a la organización indicada."
                );
            }

            LocalDate hoyCR = LocalDate.now(ZONA_CR);

            boolean fechasValidas =
                    !hoyCR.isBefore(campania.getFechaInicio())
                            && !hoyCR.isAfter(campania.getFechaFin());

            boolean estaActiva =
                    "ACTIVA".equals(campania.getEstado());

            if (!(fechasValidas && estaActiva)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La campaña no está disponible para recibir aportes."
                );
            }
        }

        // =====================================================
        // CREACIÓN DEL APORTE
        // =====================================================

        Aporte nuevoAporte = new Aporte();

        nuevoAporte.setOrganizacionId(org.id());
        nuevoAporte.setCampaniaId(request.getCampaniaId());
        nuevoAporte.setDonanteId(actorId);
        nuevoAporte.setMontoCrc(montoDecimal);
        nuevoAporte.setMoneda("CRC");
        nuevoAporte.setEstado("PENDIENTE");
        nuevoAporte.setModo("PRUEBA");
        nuevoAporte.setConciliacionPendiente(false);
        nuevoAporte.setMensaje(mensajeLimpio);

        // Guardar y forzar la escritura antes de asociar la clave.
        Aporte guardado =
                aporteRepository.saveAndFlush(nuevoAporte);

        // Asociar la clave al aporte creado.
        if (clave != null) {

            aporteIdempotenciaRepository.asociarAporte(
                    actorId,
                    clave,
                    huella,
                    guardado.getId()
            );
        }

        return new ResultadoRegistroAporte(
                mapearARespuestaCreada(guardado),
                false
        );
    }

    // =========================================================
    // GENERACIÓN DE HUELLA SHA-256
    // =========================================================

    private String generarHuella(
            UUID organizacionId,
            UUID campaniaId,
            BigDecimal monto,
            String moneda,
            String mensaje) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            actualizarHuella(
                    digest,
                    organizacionId != null
                            ? organizacionId.toString()
                            : null
            );

            actualizarHuella(
                    digest,
                    campaniaId != null
                            ? campaniaId.toString()
                            : null
            );

            actualizarHuella(
                    digest,
                    monto.toPlainString()
            );

            actualizarHuella(
                    digest,
                    moneda
            );

            actualizarHuella(
                    digest,
                    mensaje
            );

            return HexFormat.of().formatHex(
                    digest.digest()
            );

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "No se pudo calcular la huella SHA-256.",
                    e
            );
        }
    }

    private void actualizarHuella(
            MessageDigest digest,
            String valor) {

        if (valor == null) {
            digest.update((byte) 0);
            return;
        }

        byte[] bytes =
                valor.getBytes(StandardCharsets.UTF_8);

        digest.update((byte) 1);

        digest.update(
                ByteBuffer.allocate(Integer.BYTES)
                        .putInt(bytes.length)
                        .array()
        );

        digest.update(bytes);
    }

    // =========================================================
    // VALIDACIÓN DE MONTO
    // =========================================================

    private BigDecimal validarYParsearMontoTextual(
            Object montoCrudo) {

        if (!(montoCrudo instanceof String textoMonto)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto debe enviarse como cadena textual decimal (ej. \"25.00\")."
            );
        }

        if (!PATRON_MONTO_TEXTUAL.matcher(textoMonto).matches()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato de monto inválido. Use un valor positivo con hasta 2 decimales y sin exponentes."
            );
        }

        BigDecimal valor =
                new BigDecimal(textoMonto)
                        .setScale(2, RoundingMode.UNNECESSARY);

        if (valor.compareTo(MONTO_MINIMO) < 0
                || valor.compareTo(MONTO_MAXIMO) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto debe estar entre 0.01 y 999999999999.99."
            );
        }

        return valor;
    }

    // =========================================================
    // CONSULTA PRIVADA DE APORTE POR ID
    // =========================================================

    @Transactional(readOnly = true)
    public AporteDetalleRespuesta obtenerPorId(
            String headerActorId,
            UUID aporteId) {

        UUID actorId =
                contextoAccesoLocal.exigirActorAutenticado(
                        headerActorId
                );

        Aporte aporte =
                aporteRepository.findById(aporteId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Aporte no encontrado."
                                )
                        );

        boolean esDonanteTitular =
                aporte.getDonanteId().equals(actorId);

        boolean esRepresentanteOrganizacion =
                contextoAccesoLocal.puedeAdministrarOrganizacion(
                        actorId,
                        aporte.getOrganizacionId()
                );

        if (!esDonanteTitular && !esRepresentanteOrganizacion) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Aporte no encontrado."
            );
        }

        return mapearARespuestaDetalle(aporte);
    }

    // =========================================================
    // HISTORIAL PROPIOS Y RECIBIDOS
    // =========================================================

    @Transactional(readOnly = true)
    public PaginaRespuesta<AporteResumenRespuesta> listar(
            String headerActorId,
            String vista,
            UUID organizacionId,
            UUID campaniaId,
            String estado,
            LocalDate desde,
            LocalDate hasta,
            String modo,
            int pagina,
            int limite) {

        UUID actorId =
                contextoAccesoLocal.exigirActorAutenticado(
                        headerActorId
                );

        if (desde != null && hasta != null
                && desde.isAfter(hasta)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha 'desde' no puede ser posterior a 'hasta'."
            );
        }

        String vistaNormalizada =
                (vista == null || vista.isBlank())
                        ? "PROPIOS"
                        : vista.trim().toUpperCase();

        if (!"PROPIOS".equals(vistaNormalizada)
                && !"RECIBIDOS".equals(vistaNormalizada)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La vista debe ser PROPIOS o RECIBIDOS."
            );
        }

        if ("RECIBIDOS".equals(vistaNormalizada)) {

            if (organizacionId == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El parámetro organizacionId es obligatorio para la vista RECIBIDOS."
                );
            }

            if (!contextoAccesoLocal.puedeAdministrarOrganizacion(
                    actorId,
                    organizacionId)) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No tienes representación vigente sobre esta organización."
                );
            }
        }

        int limiteValido =
                Math.min(Math.max(limite, 1), 100);

        int paginaValida =
                Math.max(pagina, 0);

        Pageable pageable =
                PageRequest.of(
                        paginaValida,
                        limiteValido,
                        Sort.by(
                                Sort.Direction.DESC,
                                "creadoEn"
                        )
                );

        Specification<Aporte> spec = (root, query, cb) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            // Aislamiento obligatorio por actor.
            if ("PROPIOS".equals(vistaNormalizada)) {

                predicates.add(
                        cb.equal(
                                root.get("donanteId"),
                                actorId
                        )
                );

                if (organizacionId != null) {

                    predicates.add(
                            cb.equal(
                                    root.get("organizacionId"),
                                    organizacionId
                            )
                    );
                }

            } else {

                predicates.add(
                        cb.equal(
                                root.get("organizacionId"),
                                organizacionId
                        )
                );
            }

            if (campaniaId != null) {

                predicates.add(
                        cb.equal(
                                root.get("campaniaId"),
                                campaniaId
                        )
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

            if (modo != null && !modo.isBlank()) {

                predicates.add(
                        cb.equal(
                                root.get("modo"),
                                modo.trim().toUpperCase()
                        )
                );
            }

            if (desde != null) {

                OffsetDateTime inicioDiaCR =
                        desde.atStartOfDay(ZONA_CR)
                                .toOffsetDateTime();

                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.get("creadoEn"),
                                inicioDiaCR
                        )
                );
            }

            if (hasta != null) {

                OffsetDateTime finDiaExclusivoCR =
                        hasta.plusDays(1)
                                .atStartOfDay(ZONA_CR)
                                .toOffsetDateTime();

                predicates.add(
                        cb.lessThan(
                                root.get("creadoEn"),
                                finDiaExclusivoCR
                        )
                );
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };

        Page<AporteResumenRespuesta> page =
                aporteRepository.findAll(spec, pageable)
                        .map(this::mapearARespuestaResumen);

        return PaginaRespuesta.desde(page);
    }

    // =========================================================
    // MAPEO DE RESPUESTAS
    // =========================================================

    public AporteCreadoRespuesta mapearARespuestaCreada(
            Aporte aporte) {

        return new AporteCreadoRespuesta(
                aporte.getId(),
                aporte.getReferenciaOperacion(),
                aporte.getOrganizacionId(),
                aporte.getCampaniaId(),
                aporte.getDonanteId(),
                aporte.getMontoCrc()
                        .setScale(2, RoundingMode.UNNECESSARY)
                        .toPlainString(),
                aporte.getMoneda(),
                aporte.getEstado(),
                aporte.getModo(),
                aporte.getConciliacionPendiente(),
                aporte.getMensaje(),
                aporte.getCreadoEn(),
                aporte.getVersion()
        );
    }

    public AporteResumenRespuesta mapearARespuestaResumen(
            Aporte aporte) {

        return new AporteResumenRespuesta(
                aporte.getId(),
                aporte.getReferenciaOperacion(),
                aporte.getOrganizacionId(),
                aporte.getCampaniaId(),
                aporte.getDonanteId(),
                aporte.getMontoCrc()
                        .setScale(2, RoundingMode.UNNECESSARY)
                        .toPlainString(),
                aporte.getMoneda(),
                aporte.getEstado(),
                aporte.getModo(),
                aporte.getCreadoEn(),
                aporte.getConfirmadoEn()
        );
    }

    public AporteDetalleRespuesta mapearARespuestaDetalle(
            Aporte aporte) {

        return new AporteDetalleRespuesta(
                aporte.getId(),
                aporte.getReferenciaOperacion(),
                aporte.getOrganizacionId(),
                aporte.getCampaniaId(),
                aporte.getDonanteId(),
                aporte.getMontoCrc()
                        .setScale(2, RoundingMode.UNNECESSARY)
                        .toPlainString(),
                aporte.getMoneda(),
                aporte.getEstado(),
                aporte.getModo(),
                aporte.getConciliacionPendiente(),
                aporte.getMensaje(),
                aporte.getCreadoEn(),
                aporte.getConfirmadoEn(),
                aporte.getVersion()
        );
    }

    // =========================================================
    // RESULTADO DE REGISTRO
    // =========================================================

    public record ResultadoRegistroAporte(
            AporteCreadoRespuesta respuesta,
            boolean duplicadoPorIdempotencia) {
    }
}