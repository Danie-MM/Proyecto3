package cr.petmatchcr.mascotas.service;

import cr.petmatchcr.mascotas.model.EventoSolicitudAdopcion;
import cr.petmatchcr.mascotas.repository.EventoSolicitudAdopcionRepository;
import cr.petmatchcr.mascotas.repository.SolicitudAdopcionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class EventoSolicitudAdopcionService {

    private final EventoSolicitudAdopcionRepository eventoSolicitudAdopcionRepository;
    private final SolicitudAdopcionRepository solicitudAdopcionRepository;
    private final ContextoMascotas contextoMascotas;

    public EventoSolicitudAdopcionService(EventoSolicitudAdopcionRepository eventoSolicitudAdopcionRepository, SolicitudAdopcionRepository solicitudAdopcionRepository, ContextoMascotas contextoMascotas) {
        this.eventoSolicitudAdopcionRepository = eventoSolicitudAdopcionRepository;
        this.solicitudAdopcionRepository = solicitudAdopcionRepository;
        this.contextoMascotas = contextoMascotas;
    }

    @Transactional
    public EventoSolicitudAdopcion registrar(EventoSolicitudAdopcion evento) {
        validarAcceso(evento.getSolicitudAdopcionId());

        evento.setId(null);
        evento.setCreadoEn(null);
        evento.setActorUsuarioId(contextoMascotas.actual().usuarioId());

        return eventoSolicitudAdopcionRepository.save(evento);
    }

    @Transactional
    public List<EventoSolicitudAdopcion> findBySolicitudAdopcionId(UUID solicitudAdopcionId) {
        validarAcceso(solicitudAdopcionId);

        return eventoSolicitudAdopcionRepository.findBySolicitudAdopcionIdOrderByCreadoEnAscIdAsc(solicitudAdopcionId);
    }


    private void validarAcceso(UUID solicitudAdopcionId) {
        var solicitud = solicitudAdopcionRepository.findById(solicitudAdopcionId)
                .orElseThrow(() -> new ErrorMascota(
                        404,
                        "NO_ENCONTRADA",
                        "La solicitud no existe."
                ));

        var actor = contextoMascotas.actual();

        boolean esAdoptante = actor.usuarioId()
                .equals(solicitud.getAdoptanteUsuarioId());

        boolean administraOrganizacion = actor.organizaciones()
                .contains(solicitud.getOrganizacionId());

        if (!esAdoptante && !administraOrganizacion) {
            throw new ErrorMascota(
                    404,
                    "NO_ENCONTRADA",
                    "La solicitud no existe o no está disponible para tu cuenta."
            );
        }
    }
}
