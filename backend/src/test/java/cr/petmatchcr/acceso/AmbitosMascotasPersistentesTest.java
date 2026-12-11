
package cr.petmatchcr.acceso;

import cr.petmatchcr.acceso.services.AmbitosMascotasPersistentes;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas del contrato de integración entre los
 * módulos de acceso y mascotas.
 *
 * Incidencia de integración: INT-004.
 */
class AmbitosMascotasPersistentesTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);

    private final AmbitosMascotasPersistentes servicio =
            new AmbitosMascotasPersistentes(jdbc);

    private final UUID organizacionId = UUID.randomUUID();

    private static final String SQL_ORGANIZACION_ACTIVA = """
            SELECT nombre
            FROM organizaciones
            WHERE id = ?
            AND activa = TRUE
            """;

    @Test
    void devuelveNombreDeOrganizacionActiva() {

        when(jdbc.queryForList(
                SQL_ORGANIZACION_ACTIVA,
                String.class,
                organizacionId
        )).thenReturn(List.of("Refugio activo"));

        assertThat(servicio.nombreOrganizacionActiva(organizacionId))
                .contains("Refugio activo");

        verify(jdbc).queryForList(
                SQL_ORGANIZACION_ACTIVA,
                String.class,
                organizacionId
        );
    }

    @Test
    void devuelveVacioCuandoNoExisteOrganizacionActiva() {

        when(jdbc.queryForList(
                SQL_ORGANIZACION_ACTIVA,
                String.class,
                organizacionId
        )).thenReturn(List.of());

        assertThat(servicio.nombreOrganizacionActiva(organizacionId))
                .isEmpty();

        verify(jdbc).queryForList(
                SQL_ORGANIZACION_ACTIVA,
                String.class,
                organizacionId
        );
    }

    @Test
    void identificadorNuloNoConsultaBaseDeDatos() {

        assertThat(servicio.nombreOrganizacionActiva(null))
                .isEmpty();

        verifyNoInteractions(jdbc);
    }

    @Test
    void metodoAnteriorConservaNombreReal() {

        when(jdbc.queryForList(
                SQL_ORGANIZACION_ACTIVA,
                String.class,
                organizacionId
        )).thenReturn(List.of("Refugio activo"));

        assertThat(servicio.nombreOrganizacion(organizacionId))
                .isEqualTo("Refugio activo");
    }

    @Test
    void metodoAnteriorConservaNombreAlternativo() {

        when(jdbc.queryForList(
                SQL_ORGANIZACION_ACTIVA,
                String.class,
                organizacionId
        )).thenReturn(List.of());

        assertThat(servicio.nombreOrganizacion(organizacionId))
                .isEqualTo("Organización " + organizacionId);
    }
}
