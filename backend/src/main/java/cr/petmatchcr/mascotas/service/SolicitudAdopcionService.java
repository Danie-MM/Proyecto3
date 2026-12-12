package cr.petmatchcr.mascotas.service;

import cr.petmatchcr.mascotas.model.AccionSolicitudAdopcion;
import cr.petmatchcr.mascotas.model.EstadoSolicitudAdopcion;
import cr.petmatchcr.mascotas.model.EventoSolicitudAdopcion;
import cr.petmatchcr.mascotas.model.SolicitudAdopcion;
import cr.petmatchcr.mascotas.repository.MascotaRepository;
import cr.petmatchcr.mascotas.repository.SolicitudAdopcionRepository;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class SolicitudAdopcionService {

    public record ResultadoCreacion(
            SolicitudAdopcion solicitud,
            boolean creada
    ) {}

    private final SolicitudAdopcionRepository solicitudAdopcionRepository;
    private final MascotaRepository mascotaRepository;
    private final ContextoMascotas contextoMascotas;
    private final EventoSolicitudAdopcionService eventoSolicitudAdopcionService;

    public SolicitudAdopcionService(SolicitudAdopcionRepository solicitudAdopcionRepository, MascotaRepository mascotaRepository, ContextoMascotas contextoMascotas, EventoSolicitudAdopcionService eventoSolicitudAdopcionService) {
        this.solicitudAdopcionRepository = solicitudAdopcionRepository;
        this.mascotaRepository = mascotaRepository;
        this.contextoMascotas = contextoMascotas;
        this.eventoSolicitudAdopcionService = eventoSolicitudAdopcionService;
    }

    public List<SolicitudAdopcion> findAll() {
        UUID usuarioId = contextoMascotas.actual().usuarioId();
        return solicitudAdopcionRepository.findByAdoptanteUsuarioId(usuarioId);
    }

    public Optional<SolicitudAdopcion> findById(UUID solicitudAdopcionId) {
        var actor = contextoMascotas.actual();
        return solicitudAdopcionRepository.findById(solicitudAdopcionId).filter(solicitud ->
                actor.usuarioId().equals(solicitud.getAdoptanteUsuarioId())
                || actor.organizaciones().contains(solicitud.getOrganizacionId()));
    }

    /** Editar y cancelar siguen siendo operaciones exclusivas del adoptante. */
    private Optional<SolicitudAdopcion> buscarPropia(UUID solicitudAdopcionId) {
        UUID usuarioId = contextoMascotas.actual().usuarioId();
        return solicitudAdopcionRepository.findById(solicitudAdopcionId).filter(solicitud -> usuarioId.equals(solicitud.getAdoptanteUsuarioId()));
    }
    @Transactional
    public ResultadoCreacion create(SolicitudAdopcion solicitud) {

        UUID usuarioId = contextoMascotas.actual().usuarioId();
        UUID mascotaId = solicitud.getMascotaId();

        Optional<UUID> organizacion = mascotaRepository.buscarOrganizacionParaAdopcion(mascotaId);

        Optional<SolicitudAdopcion> existe = solicitudAdopcionRepository.buscarActiva(usuarioId, mascotaId);

        if(existe.isPresent()) {
            return new ResultadoCreacion(existe.get(), false);
        };

        UUID organizacionId = organizacion.orElseThrow(
                () -> new ErrorMascota(
                        400,
                        "VALIDACION",
                        "La mascota no está disponible o no tiene organizción"
                )
        );

        solicitud.setSolicitudAdopcionId(null);
        solicitud.setAdoptanteUsuarioId(contextoMascotas.actual().usuarioId());
        solicitud.setOrganizacionId(organizacionId);
        solicitud.setContactoAutorizadoEn(LocalDateTime.now());
        solicitud.setEstado("ENVIADA");
        solicitud.setVersion(0);
        solicitud.setUltimoDecisorUsuarioId(null);
        solicitud.setMotivoUltimaDecision(null);

        SolicitudAdopcion guardada = solicitudAdopcionRepository.saveAndFlush(solicitud);
        
        EventoSolicitudAdopcion evento = new EventoSolicitudAdopcion();

        evento.setSolicitudAdopcionId(guardada.getSolicitudAdopcionId());
        evento.setAccion(AccionSolicitudAdopcion.CREACION);
        evento.setEstadoNuevo(EstadoSolicitudAdopcion.ENVIADA);
        evento.setVersionNueva(guardada.getVersion());

        eventoSolicitudAdopcionService.registrar(evento);

        return new ResultadoCreacion(guardada, true);
    }
    @Transactional
    public Optional<SolicitudAdopcion> update(UUID id, SolicitudAdopcion datos, Integer versionEsperada) {

        if (versionEsperada == null || versionEsperada < 0) {
            throw new ErrorMascota(
                    400,
                    "VALIDACION",
                    "La versión es inválida."
            );
        }
        return buscarPropia(id).map(solicitud -> {

            if (solicitud.getVersion() != versionEsperada) {
                throw new ErrorMascota(
                        409,
                        "VERSION_DESACTUALiZADA",
                        "La solicitud ha cambiado. Recargue los datos antes de guardar."
                );
            }

           solicitud.setTipoContacto(datos.getTipoContacto());
           solicitud.setContacto(datos.getContacto());
           solicitud.setContactoAutorizadoEn(LocalDateTime.now());
           return solicitudAdopcionRepository.save(solicitud);
        });
    }
    @Transactional
    public void cancelar(UUID id, Integer versionEsperada) {
        if (versionEsperada == null || versionEsperada < 0) {
            throw new ErrorMascota(
                    400,
                    "VALIDACION",
                    "La versión es inválida."
            );
        }
        SolicitudAdopcion solicitud = buscarPropia(id).orElseThrow(() -> new ErrorMascota(
                404,
                "NO_ENCONTRADA",
                "La solicitud no existe."
        ));
        if (solicitud.getVersion() != versionEsperada) {
            throw new ErrorMascota(
                    409,
                    "VERSION_DESACTUALIZADA",
                    "La solicitud ha cambiado. Recargue los datos antes de guardar."
            );
        }

        String estadoAnterior = solicitud.getEstado();

        boolean isCancelable = "ENVIADA".equals(estadoAnterior) || "EN_REVISION".equals(estadoAnterior) || "APROBADA".equals(estadoAnterior);

        if (!isCancelable) {
            throw new ErrorMascota(
                    409,
                    "ESTADO_NO_CANCELABLE",
                    "El estado actual de la solicitud no permite cancelarla."
            );
        }

        Integer versionAnterior = solicitud.getVersion();
        solicitud.setEstado("CANCELADA");
        solicitudAdopcionRepository.saveAndFlush(solicitud);

        EventoSolicitudAdopcion evento = new EventoSolicitudAdopcion();
        evento.setSolicitudAdopcionId(solicitud.getSolicitudAdopcionId());
        evento.setAccion(AccionSolicitudAdopcion.CANCELACION);
        evento.setEstadoAnterior(EstadoSolicitudAdopcion.valueOf(estadoAnterior));
        evento.setEstadoNuevo(EstadoSolicitudAdopcion.CANCELADA);
        evento.setVersionAnterior(versionAnterior);
        evento.setVersionNueva(solicitud.getVersion());

        eventoSolicitudAdopcionService.registrar(evento);
    }
}
