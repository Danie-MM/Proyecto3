package cr.petmatchcr.extravios.service;

import cr.petmatchcr.extravios.dto.CrearReporteExtravioDTO;
import cr.petmatchcr.extravios.dto.ReporteExtravioDTO;
import cr.petmatchcr.extravios.mappers.ReporteExtravioMapper;
import cr.petmatchcr.extravios.model.EstadoReporteExtravio;
import cr.petmatchcr.extravios.model.MedioContacto;
import cr.petmatchcr.extravios.repository.IntentosReporteRepository;
import cr.petmatchcr.extravios.repository.ReporteExtravioRepository;
import cr.petmatchcr.extravios.repository.TrabajoAvisoRepository;
import cr.petmatchcr.mascotas.api.MascotasParaExtravios;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import cr.petmatchcr.extravios.dto.ActualizarReporteExtravioDTO;
import cr.petmatchcr.extravios.dto.ReporteExtravioDetalleDTO;
import cr.petmatchcr.extravios.dto.ReporteExtravioResumenDTO;
import cr.petmatchcr.extravios.model.ReporteExtravio;

import java.util.List;
import java.util.Objects;

import cr.petmatchcr.extravios.dto.CerrarReporteExtravioDTO;


/**
 * Gestiona la publicación de reportes de mascotas
 * extraviadas por sus responsables autorizados.
 */
@Service
@RequiredArgsConstructor
public class ReporteExtravioService {

    private final ReporteExtravioRepository repository;
    private final ReporteExtravioMapper mapper;
    private final UsuarioActual usuarioActual;
    private final MascotasParaExtravios mascotas;
    private final PermisosReporteExtravio permisos;
    private final IntentosReporteRepository intentos;
    private final TrabajoAvisoRepository trabajoAviso;
    private final ObjectMapper json;

    private static final int RADIO_AVISO_METROS = 3000;

    /**
     * Resultado de una solicitud de publicación.
     */
    public record ResultadoCreacion(
            ReporteExtravioDTO reporte,
            int estadoHttp
    ) {}

    /**
     * Publica un reporte confirmado o recupera
     * el resultado de una publicación anterior.
     *
     * @param dto datos del reporte
     * @param clave clave de idempotencia
     * @return reporte y estado HTTP correspondiente
     */
    @Transactional
    public ResultadoCreacion crear(
            CrearReporteExtravioDTO dto,
            UUID clave
    ) {
        UUID usuarioId = usuarioActual.obtenerUsuarioId();

        validarDatos(dto);

        if (clave == null) {
            throw error(400, "VALIDACION",
                    "La clave de reintento es obligatoria.");
        }

        // Valida que la mascota esté activa y que
        // el usuario sea su responsable.
        mascotas.consultarResumenParaExtravio(dto.mascotaId());

        String huella = huella(dto);

        var intento = intentos.reservar(
                usuarioId, clave, huella
        );

        if (!huella.equals(intento.huella())) {
            throw error(409, "CLAVE_REUTILIZADA",
                    "Esa clave ya se utilizó con otros datos.");
        }

        // Recupera el resultado original de un reintento.
        if (intento.reporteId() != null) {

            repository.findById(intento.reporteId())
                    .filter(reporte -> usuarioId.equals(
                            reporte.getCreadoPorUsuarioId()))
                    .orElseThrow(() -> error(
                            409,
                            "CONFLICTO",
                            "El reporte de ese intento no está disponible."
                    ));

            var respuesta = json.readValue(
                    intento.respuestaJson(),
                    ReporteExtravioDTO.class
            );

            return new ResultadoCreacion(
                    respuesta,
                    intento.estadoHttp()
            );
        }

        // Serializa publicaciones para una misma mascota.
        intentos.bloquearMascota(dto.mascotaId());

        // Comprueba nuevamente la autorización después
        // de adquirir el bloqueo.
        mascotas.consultarResumenParaExtravio(dto.mascotaId());

        var existente = repository.findByMascotaIdAndEstado(
                dto.mascotaId(),
                EstadoReporteExtravio.ACTIVO
        );

        if (existente.isPresent()) {

            var reporte = existente.get();

            if (!usuarioId.equals(
                    reporte.getCreadoPorUsuarioId())) {
                throw error(409, "CONFLICTO",
                        "La mascota ya tiene un reporte activo.");
            }

            var respuesta = mapper.toDTO(reporte);

            intentos.completar(
                    usuarioId,
                    clave,
                    respuesta.id(),
                    json.writeValueAsString(respuesta),
                    200
            );

            return new ResultadoCreacion(respuesta, 200);
        }

        Instant ahora = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        var reporte = mapper.toEntity(dto);

        reporte.setCreadoPorUsuarioId(usuarioId);

        reporte.setLatitudOrigenAviso(dto.latitud());
        reporte.setLongitudOrigenAviso(dto.longitud());

        reporte.setRadioMetros(RADIO_AVISO_METROS);
        reporte.setEstado(EstadoReporteExtravio.ACTIVO);

        reporte.setDescripcion(dto.descripcion().strip());
        reporte.setContacto(dto.contacto().strip());

        reporte.setContactoAutorizadoEn(ahora);
        reporte.setCreadoEn(ahora);
        reporte.setActualizadoEn(ahora);

        var respuesta = mapper.toDTO(
                repository.saveAndFlush(reporte)
        );

        // Registra el trabajo pendiente de avisos por proximidad.
        trabajoAviso.registrarPendiente(respuesta.id());

        intentos.completar(
                usuarioId,
                clave,
                respuesta.id(),
                json.writeValueAsString(respuesta),
                201
        );

        return new ResultadoCreacion(respuesta, 201);
    }


    /**
     * Recupera los reportes activos de mascotas extraviadas,
     * ordenados desde el extravío más reciente.
     *
     * @return lista resumida de reportes activos
     */
    @Transactional(readOnly = true)
    public List<ReporteExtravioResumenDTO> listarActivos() {

        // Comprueba que exista un usuario autenticado.
        usuarioActual.obtenerUsuarioId();

        return repository
                .findByEstadoOrderByFechaExtravioDesc(
                        EstadoReporteExtravio.ACTIVO
                )
                .stream()
                .map(reporte -> mapper.toResumenDTO(
                        reporte,
                        null,
                        null
                ))
                .toList();
    }



    /**
     * Recupera los reportes cerrados creados por
     * el usuario autenticado.
     *
     * Los resultados se ordenan desde el cierre
     * más reciente.
     *
     * @return lista resumida de reportes cerrados
     */
    @Transactional(readOnly = true)
    public List<ReporteExtravioResumenDTO> listarMisCerrados() {

        UUID usuarioId = usuarioActual.obtenerUsuarioId();

        return repository
                .findByCreadoPorUsuarioIdAndEstadoInOrderByCerradoEnDesc(
                        usuarioId,
                        List.of(
                                EstadoReporteExtravio.ENCONTRADA,
                                EstadoReporteExtravio.CANCELADO
                        )
                )
                .stream()
                .map(reporte -> mapper.toResumenDTO(
                        reporte,
                        null,
                        null
                ))
                .toList();
    }



    /**
     * Consulta la información permitida de un
     * reporte de extravío activo o cerrado.
     *
     * @param id identificador del reporte
     * @return detalle del reporte
     */
    @Transactional(readOnly = true)
    public ReporteExtravioDetalleDTO consultarDetalle(UUID id) {

        UUID usuarioId = usuarioActual.obtenerUsuarioId();

        ReporteExtravio reporte = buscarReporte(id);

        boolean activo =
                reporte.getEstado() == EstadoReporteExtravio.ACTIVO;

        // Los reportes cerrados quedan disponibles
        // únicamente para su creador o responsable vigente.
        if (!activo
                && !usuarioId.equals(reporte.getCreadoPorUsuarioId())
                && !permisos.esResponsable(reporte.getMascotaId())) {

            throw error(404, "REPORTE_NO_ENCONTRADO",
                    "El reporte de extravío no está disponible.");
        }

        boolean puedeEditar =
                activo && permisos.esResponsable(
                        reporte.getMascotaId()
                );

        return mapper.toDetalleDTO(
                reporte,
                null,
                null,
                puedeEditar
        );
    }



    /**
     * Actualiza los datos permitidos de un reporte activo
     * sin modificar el origen histórico de los avisos.
     *
     * @param id identificador del reporte
     * @param dto datos de actualización
     * @return detalle actualizado del reporte
     */
    @Transactional
    public ReporteExtravioDetalleDTO actualizar(
            UUID id,
            ActualizarReporteExtravioDTO dto
    ) {
        usuarioActual.obtenerUsuarioId();

        ReporteExtravio reporte = buscarReporte(id);

        // Comprueba la responsabilidad vigente.
        mascotas.comprobarResponsable(
                reporte.getMascotaId()
        );

        // Solo se pueden corregir reportes activos.
        if (reporte.getEstado() != EstadoReporteExtravio.ACTIVO) {
            throw error(409, "CONFLICTO",
                    "Solo se pueden modificar reportes activos.");
        }

        if (dto == null || dto.version() == null) {
            throw error(400, "VALIDACION",
                    "La versión del reporte es obligatoria.");
        }

        // Evita sobrescribir modificaciones anteriores.
        if (!Objects.equals(
                reporte.getVersion(),
                dto.version())) {

            throw error(409, "CONFLICTO_VERSION",
                    "El reporte fue modificado. "
                            + "Consultá nuevamente su información.");
        }

        validarActualizacion(dto, reporte);

        Instant ahora = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        // Actualiza la fecha del extravío.
        if (dto.fechaExtravio() != null) {
            reporte.setFechaExtravio(dto.fechaExtravio());
        }

        // Actualiza únicamente la ubicación vigente.
        if (dto.latitud() != null) {
            reporte.setLatitud(dto.latitud());
            reporte.setLongitud(dto.longitud());
        }

        // Actualiza la descripción.
        if (dto.descripcion() != null) {
            reporte.setDescripcion(dto.descripcion().strip());
        }

        // Actualiza el contacto y registra su autorización.
        if (dto.tipoContacto() != null
                || dto.contacto() != null) {

            reporte.setTipoContacto(dto.tipoContacto());
            reporte.setContacto(dto.contacto().strip());
            reporte.setContactoAutorizadoEn(ahora);
        }

        reporte.setActualizadoEn(ahora);

        ReporteExtravio actualizado =
                repository.saveAndFlush(reporte);

        return mapper.toDetalleDTO(
                actualizado,
                null,
                null,
                true
        );
    }




    /**
     * Cierra un reporte de extravío activo por solicitud
     * del responsable autorizado de la mascota.
     *
     * Conserva la información histórica del reporte
     * y cancela su trabajo pendiente de avisos.
     *
     * @param id identificador del reporte
     * @param dto datos y versión esperada del cierre
     * @return detalle del reporte cerrado
     */
    @Transactional
    public ReporteExtravioDetalleDTO cerrar(
            UUID id,
            CerrarReporteExtravioDTO dto
    ) {
        UUID usuarioId = usuarioActual.obtenerUsuarioId();

        ReporteExtravio reporte = buscarReporte(id);

        // Comprueba la responsabilidad vigente.
        mascotas.comprobarResponsable(
                reporte.getMascotaId()
        );

        // Valida el estado actual del reporte.
        if (reporte.getEstado() != EstadoReporteExtravio.ACTIVO) {

            throw error(409, "CONFLICTO",
                    "El reporte ya se encuentra cerrado.");
        }

        // Valida los datos requeridos.
        if (dto == null || dto.version() == null
                || dto.version() < 0) {

            throw error(400, "VALIDACION",
                    "La versión del reporte es obligatoria "
                            + "y debe ser válida.");
        }

        // Evita sobrescribir modificaciones concurrentes.
        if (!Objects.equals(
                reporte.getVersion(),
                dto.version())) {

            throw error(409, "CONFLICTO_VERSION",
                    "El reporte fue modificado. "
                            + "Consultá nuevamente su información.");
        }

        // Solo se permiten estados de cierre.
        if (dto.estado() != EstadoReporteExtravio.ENCONTRADA
                && dto.estado() != EstadoReporteExtravio.CANCELADO) {

            throw error(400, "VALIDACION",
                    "Debés seleccionar un estado de cierre válido.");
        }

        // Normaliza el motivo del cierre.
        String motivo = dto.motivoCierre() == null
                ? ""
                : dto.motivoCierre().strip();

        // Valida la longitud del motivo.
        if (motivo.length() > 500) {

            throw error(400, "VALIDACION",
                    "El motivo del cierre no puede superar "
                            + "los 500 caracteres.");
        }

        // La cancelación requiere una justificación.
        if (dto.estado() == EstadoReporteExtravio.CANCELADO
                && motivo.isBlank()) {

            throw error(400, "VALIDACION",
                    "Debés indicar el motivo de la cancelación.");
        }

        // Registra un motivo predeterminado si fue encontrada.
        if (dto.estado() == EstadoReporteExtravio.ENCONTRADA
                && motivo.isBlank()) {

            motivo = "Mascota encontrada.";
        }

        Instant ahora = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        // Registra la información del cierre.
        reporte.setEstado(dto.estado());
        reporte.setCerradoEn(ahora);
        reporte.setCerradoPorUsuarioId(usuarioId);
        reporte.setMotivoCierre(motivo);
        reporte.setActualizadoEn(ahora);

        // Persiste el cierre y comprueba la versión.
        ReporteExtravio cerrado =
                repository.saveAndFlush(reporte);

        // Cancela el trabajo pendiente de avisos.
        trabajoAviso.cancelarPendiente(cerrado.getId());

        // Un reporte cerrado no permite nuevas ediciones.
        return mapper.toDetalleDTO(
                cerrado,
                null,
                null,
                false
        );
    }




    /**
     * Valida los datos enviados para corregir
     * un reporte de extravío existente.
     *
     * @param dto datos de actualización
     * @param reporte reporte persistido
     */
    private void validarActualizacion(
            ActualizarReporteExtravioDTO dto,
            ReporteExtravio reporte
    ) {
        // Comprueba que exista información para actualizar.
        if (dto.fechaExtravio() == null
                && dto.latitud() == null
                && dto.longitud() == null
                && dto.descripcion() == null
                && dto.tipoContacto() == null
                && dto.contacto() == null) {

            throw error(400, "VALIDACION",
                    "Debés indicar al menos un dato para actualizar.");
        }

        // La fecha debe respetar la restricción de V11.
        if (dto.fechaExtravio() != null
                && dto.fechaExtravio().isAfter(
                reporte.getCreadoEn())) {

            throw error(400, "VALIDACION",
                    "La fecha de extravío no puede ser "
                            + "posterior a la publicación.");
        }

        // Las coordenadas deben enviarse juntas.
        if (dto.latitud() != null
                || dto.longitud() != null) {

            validarCoordenada(
                    dto.latitud(), 90, "latitud"
            );

            validarCoordenada(
                    dto.longitud(), 180, "longitud"
            );
        }

        // Valida la nueva descripción.
        if (dto.descripcion() != null
                && (dto.descripcion().length() > 1000
                || dto.descripcion().strip().length() < 10)) {

            throw error(400, "VALIDACION",
                    "La descripción debe tener entre "
                            + "10 y 1000 caracteres.");
        }

        // No se admite revocación silenciosa del consentimiento.
        if (Boolean.FALSE.equals(dto.autorizaContacto())) {
            throw error(400, "VALIDACION",
                    "Esta operación no permite revocar "
                            + "la autorización del contacto.");
        }

        // Valida el nuevo contacto autorizado.
        if (dto.tipoContacto() != null
                || dto.contacto() != null) {

            validarContacto(
                    dto.tipoContacto(),
                    dto.contacto()
            );

            if (!Boolean.TRUE.equals(dto.autorizaContacto())) {

                throw error(400, "VALIDACION",
                        "Debés autorizar la publicación "
                                + "del nuevo contacto.");
            }
        }
    }



    /**
     * Recupera un reporte de extravío por su identificador.
     *
     * @param id identificador del reporte
     * @return reporte encontrado
     */
    private ReporteExtravio buscarReporte(UUID id) {

        return repository.findById(id)
                .orElseThrow(() -> error(
                        404,
                        "REPORTE_NO_ENCONTRADO",
                        "El reporte de extravío no está disponible."
                ));
    }


    /**
     * Valida los datos necesarios para publicar
     * un reporte de extravío.
     */
    private void validarDatos(CrearReporteExtravioDTO dto) {

        if (dto == null) {
            throw error(400, "VALIDACION",
                    "El cuerpo de la solicitud es obligatorio.");
        }

        if (dto.mascotaId() == null) {
            throw error(400, "VALIDACION",
                    "Debés seleccionar una mascota.");
        }

        if (dto.fechaExtravio() == null
                || dto.fechaExtravio().isAfter(
                Instant.now().truncatedTo(ChronoUnit.MICROS))) {

            throw error(400, "VALIDACION",
                    "La fecha de extravío debe ser válida "
                            + "y no puede estar en el futuro.");
        }

        validarCoordenada(dto.latitud(), 90, "latitud");
        validarCoordenada(dto.longitud(), 180, "longitud");

        if (dto.descripcion() == null
                || dto.descripcion().length() > 1000
                || dto.descripcion().strip().length() < 10) {

            throw error(400, "VALIDACION",
                    "La descripción debe tener entre "
                            + "10 y 1000 caracteres.");
        }

        if (!Boolean.TRUE.equals(dto.autorizaContacto())) {
            throw error(400, "VALIDACION",
                    "Debés autorizar la publicación del contacto.");
        }

        if (!Boolean.TRUE.equals(dto.confirmado())) {
            throw error(400, "VALIDACION",
                    "Debés confirmar la publicación del reporte.");
        }

        validarContacto(dto.tipoContacto(), dto.contacto());
    }

    /**
     * Comprueba el rango y la precisión de una coordenada.
     */
    private void validarCoordenada(
            BigDecimal valor,
            int limite,
            String campo
    ) {
        if (valor == null
                || valor.abs().compareTo(
                BigDecimal.valueOf(limite)) > 0
                || valor.scale() > 6) {

            throw error(400, "VALIDACION",
                    "Revisá la " + campo
                            + ": rango válido y hasta seis decimales.");
        }
    }

    /**
     * Valida el medio de contacto autorizado.
     */
    private void validarContacto(
            MedioContacto tipo,
            String contacto
    ) {
        if (tipo == null
                || contacto == null
                || contacto.isBlank()
                || contacto.length() > 254) {

            throw error(400, "VALIDACION",
                    "Debés indicar un medio de contacto válido.");
        }

        String valor = contacto.strip();

        if (tipo == MedioContacto.CORREO
                && !valor.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw error(400, "VALIDACION",
                    "El correo electrónico no es válido.");
        }

        if (tipo == MedioContacto.TELEFONO
                && !valor.matches("^\\+[1-9][0-9]{7,14}$")) {

            throw error(400, "VALIDACION",
                    "Indicá el teléfono en formato internacional.");
        }
    }

    /**
     * Genera una huella SHA-256 de la solicitud.
     */
    private String huella(CrearReporteExtravioDTO dto) {
        try {
            byte[] entrada = json.writeValueAsString(dto)
                    .getBytes(StandardCharsets.UTF_8);

            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(entrada)
            );

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 no está disponible.", ex
            );
        }
    }

    private ErrorReporteExtravio error(
            int estado,
            String codigo,
            String mensaje
    ) {
        return new ErrorReporteExtravio(
                estado, codigo, mensaje
        );
    }
}
