
package cr.petmatchcr.acceso;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class ContextoAccesoLocal {

    public static final UUID ORG_ACTIVA_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    public static final UUID ORG_INACTIVA_ID =
            UUID.fromString("22222222-2222-2222-2222-222222222222");

    public static final UUID ORG_ACTIVA_2_ID =
            UUID.fromString("33333333-3333-3333-3333-333333333333");

    public static final UUID ACTOR_REPRESENTANTE_ID =
            UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    public static final UUID ACTOR_DONANTE_ID =
            UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    public static final UUID ACTOR_REPRESENTANTE_2_ID =
            UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

    public static final UUID ACTOR_DONANTE_2_ID =
            UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");

    public record OrganizacionSimulada(
            UUID id,
            String nombre,
            boolean activa
    ) {}

    private static final Map<UUID, OrganizacionSimulada> ORGANIZACIONES =
            Map.of(
                    ORG_ACTIVA_ID,
                    new OrganizacionSimulada(
                            ORG_ACTIVA_ID,
                            "Refugio Patitas Felices CR",
                            true
                    ),

                    ORG_ACTIVA_2_ID,
                    new OrganizacionSimulada(
                            ORG_ACTIVA_2_ID,
                            "Asociación Rescate Animal Limón (Prueba)",
                            true
                    ),

                    ORG_INACTIVA_ID,
                    new OrganizacionSimulada(
                            ORG_INACTIVA_ID,
                            "Fundación Huellas Cerradas",
                            false
                    )
            );

    private static final Set<UUID> ACTORES_VALIDOS = Set.of(
            ACTOR_REPRESENTANTE_ID,
            ACTOR_DONANTE_ID,
            ACTOR_REPRESENTANTE_2_ID,
            ACTOR_DONANTE_2_ID
    );

    private static final Map<UUID, Set<UUID>> REPRESENTACION_POR_ACTOR =
            Map.of(
                    ACTOR_REPRESENTANTE_ID,
                    Set.of(ORG_ACTIVA_ID, ORG_INACTIVA_ID),

                    ACTOR_REPRESENTANTE_2_ID,
                    Set.of(ORG_ACTIVA_2_ID)
            );

    public UUID resolverActorOpcional(String headerActorId) {

        if (headerActorId == null || headerActorId.isBlank()) {
            return null;
        }

        String valor = headerActorId.trim();

        if ("expirado".equalsIgnoreCase(valor)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "La sesión ha expirado."
            );
        }

        try {
            UUID actorId = UUID.fromString(valor);

            if (!ACTORES_VALIDOS.contains(actorId)) {
                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Actor de sesión no reconocido."
                );
            }

            return actorId;

        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Identificador de sesión inválido."
            );
        }
    }

    public UUID exigirActorAutenticado(String headerActorId) {

        UUID actorId = resolverActorOpcional(headerActorId);

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Se requiere iniciar sesión."
            );
        }

        return actorId;
    }

    public OrganizacionSimulada obtenerOrganizacion(UUID organizacionId) {

        if (organizacionId == null || !ORGANIZACIONES.containsKey(organizacionId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La organización indicada no existe."
            );
        }

        return ORGANIZACIONES.get(organizacionId);
    }

    public boolean esOrganizacionActiva(UUID organizacionId) {

        OrganizacionSimulada org = ORGANIZACIONES.get(organizacionId);

        return org != null && org.activa();
    }

    public boolean puedeAdministrarOrganizacion(
            UUID actorId,
            UUID organizacionId
    ) {

        if (actorId == null || organizacionId == null) {
            return false;
        }

        return REPRESENTACION_POR_ACTOR
                .getOrDefault(actorId, Set.of())
                .contains(organizacionId);
    }
}