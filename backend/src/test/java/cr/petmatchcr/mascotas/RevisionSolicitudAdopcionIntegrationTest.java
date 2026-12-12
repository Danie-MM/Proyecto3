package cr.petmatchcr.mascotas;

import cr.petmatchcr.acceso.services.AuditoriaAdopcionService;
import cr.petmatchcr.mascotas.api.IdentidadMascotas;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** D-02/D-03 por HTTP y PostgreSQL reales, con dos organizaciones y transacciones distintas. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RevisionSolicitudAdopcionIntegrationTest {
    @Autowired MockMvc http;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @Autowired PlatformTransactionManager transacciones;
    @MockitoBean IdentidadMascotas identidad;
    @MockitoSpyBean AuditoriaAdopcionService auditoria;
    UUID adoptante, representante, otroRepresentante, organizacion, otraOrganizacion, mascota;

    @BeforeEach
    void preparar() {
        assertThat(jdbc.queryForObject("SELECT current_schema()", String.class)).startsWith("pruebas_");
        when(identidad.usuarioActual()).thenAnswer(invocacion -> {
            var sesion = SecurityContextHolder.getContext().getAuthentication();
            if (sesion == null) return Optional.empty();
            try { return Optional.of(UUID.fromString(sesion.getName())); }
            catch (IllegalArgumentException ex) { return Optional.empty(); }
        });
        adoptante = usuario("ADOPTANTE");
        representante = usuario("REFUGIO");
        otroRepresentante = usuario("REFUGIO");
        organizacion = organizacion(representante);
        otraOrganizacion = organizacion(otroRepresentante);
        mascota = mascota(organizacion, representante);
    }

    @Test
    void recorridoIntegradoApruebaSinFormalizarYCreaHistorialYAuditoria() throws Exception {
        UUID id = crear(mascota);
        http.perform(get("/api/v1/organizaciones/{id}/solicitudes-adopcion", organizacion)
                        .with(user(representante.toString())))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$[0].solicitudAdopcionId").value(id.toString()));
        revision(id, representante, 0).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.version").value(1));
        decision(id, representante, 1, "APROBADA", "Podemos continuar la conversación.")
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));
        http.perform(get(ruta(id)).with(user(adoptante.toString())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"));
        historial(id, adoptante).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].accion", hasItem("APROBACION")))
                .andExpect(jsonPath("$[2].motivo").value("Podemos continuar la conversación."))
                .andExpect(jsonPath("$[2].actorUsuarioId").doesNotExist())
                .andExpect(jsonPath("$[2].detalleCorreccion").doesNotExist());
        assertThat(jdbc.queryForMap("SELECT responsable_usuario_id, disponibilidad, organizacion_id FROM mascota WHERE id = ?", mascota))
                .containsEntry("responsable_usuario_id", representante)
                .containsEntry("disponibilidad", "DISPONIBLE").containsEntry("organizacion_id", organizacion);
        assertThat(jdbc.queryForObject("SELECT ultimo_decisor_usuario_id FROM solicitud_adopcion WHERE solicitud_adopcion_id = ?", UUID.class, id))
                .isEqualTo(representante);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM evento_solicitud_adopcion WHERE solicitud_adopcion_id = ? AND actor_usuario_id = ? AND creado_en IS NOT NULL", Integer.class, id, representante)).isEqualTo(2);
        assertThat(auditorias(id)).isEqualTo(1);
    }

    @Test
    void rechazoExigeMotivoYLoComunicaSinCrearEventosEnElIntentoInvalido() throws Exception {
        UUID id = crear(mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        decision(id, representante, 1, "RECHAZADA", "   ").andExpect(status().isBadRequest());
        assertThat(eventos(id)).isEqualTo(2);
        decision(id, representante, 1, "RECHAZADA", "  Requiere un espacio más amplio.  ")
                .andExpect(status().isOk()).andExpect(jsonPath("$.motivoUltimaDecision").value("Requiere un espacio más amplio."));
        historial(id, adoptante).andExpect(status().isOk())
                .andExpect(jsonPath("$[2].estadoAnterior").value("EN_REVISION"))
                .andExpect(jsonPath("$[2].estadoNuevo").value("RECHAZADA"))
                .andExpect(jsonPath("$[2].motivo").value("Requiere un espacio más amplio."));
    }

    @Test
    void dosOrganizacionesNoPuedenListarConsultarNiDecidirSolicitudesAjenas() throws Exception {
        UUID id = crear(mascota);
        UUID ajena = crear(mascota(otraOrganizacion, otroRepresentante));
        http.perform(get("/api/v1/organizaciones/{id}/solicitudes-adopcion", organizacion)
                        .with(user(representante.toString())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].solicitudAdopcionId").value(id.toString()));
        http.perform(get("/api/v1/organizaciones/{id}/solicitudes-adopcion", organizacion)
                .with(user(otroRepresentante.toString()))).andExpect(status().isNotFound());
        http.perform(get(ruta(ajena)).with(user(representante.toString()))).andExpect(status().isNotFound());
        historial(ajena, representante).andExpect(status().isNotFound());
        revision(ajena, representante, 0).andExpect(status().isNotFound());
        decision(ajena, representante, 0, "RECHAZADA", "Motivo").andExpect(status().isNotFound());
        assertThat(eventos(ajena)).isEqualTo(1);
    }

    @Test
    void permisoRevocadoImpideDetalleHistorialPanelYDecision() throws Exception {
        UUID id = crear(mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        jdbc.update("UPDATE organizacion_miembros SET puede_administrar = false WHERE organizacion_id = ?", organizacion);
        http.perform(get(ruta(id)).with(user(representante.toString()))).andExpect(status().isNotFound());
        historial(id, representante).andExpect(status().isNotFound());
        http.perform(get("/api/v1/organizaciones/{id}/solicitudes-adopcion", organizacion)
                .with(user(representante.toString()))).andExpect(status().isNotFound());
        decision(id, representante, 1, "APROBADA", "").andExpect(status().isNotFound());
        assertThat(eventos(id)).isEqualTo(2);
        historial(id, adoptante).andExpect(status().isOk());
    }

    @Test
    void unaVersionObsoletaNoCambiaEstadoHistorialNiAuditoria() throws Exception {
        UUID id = crear(mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        decision(id, representante, 0, "APROBADA", "").andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("VERSION_DESACTUALIZADA"));
        assertThat(estado(id)).isEqualTo("EN_REVISION");
        assertThat(eventos(id)).isEqualTo(2);
        assertThat(auditorias(id)).isZero();
    }

    @Test
    void disponibilidadYOrganizacionVigentesSeCompruebanEnCadaTransicion() throws Exception {
        UUID id = crear(mascota);
        jdbc.update("UPDATE mascota SET disponibilidad = 'NO_DISPONIBLE' WHERE id = ?", mascota);
        revision(id, representante, 0).andExpect(status().isConflict());
        assertThat(eventos(id)).isEqualTo(1);
        jdbc.update("UPDATE mascota SET disponibilidad = 'DISPONIBLE' WHERE id = ?", mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        jdbc.update("UPDATE mascota SET organizacion_id = ? WHERE id = ?", otraOrganizacion, mascota);
        decision(id, representante, 1, "APROBADA", "").andExpect(status().isConflict());
        assertThat(eventos(id)).isEqualTo(2);
    }

    @Test
    void dosDecisionesSimultaneasConfirmanUnaYLaOtraRecibeConflicto() throws Exception {
        UUID id = crear(mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        var salida = new CountDownLatch(1);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> aprobar = () -> { salida.await(); return decision(id, representante, 1, "APROBADA", "").andReturn().getResponse().getStatus(); };
            Callable<Integer> rechazar = () -> { salida.await(); return decision(id, representante, 1, "RECHAZADA", "Espacio insuficiente.").andReturn().getResponse().getStatus(); };
            var primera = ejecutor.submit(aprobar);
            var segunda = ejecutor.submit(rechazar);
            salida.countDown();
            assertThat(List.of(primera.get(20, TimeUnit.SECONDS), segunda.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        }
        assertThat(eventos(id)).isEqualTo(3);
        assertThat(auditorias(id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT version FROM solicitud_adopcion WHERE solicitud_adopcion_id = ?", Integer.class, id)).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ENVIADA", "APROBADA", "CANCELADA", "RECHAZADA", "FORMALIZADA", "CERRADA_POR_INDISPONIBILIDAD"})
    void decisionesFueraDeRevisionNoModificanElHistorial(String estado) throws Exception {
        UUID id = crear(mascota);
        jdbc.update("UPDATE solicitud_adopcion SET estado = ?, motivo_ultima_decision = 'Estado preparado por fixture' WHERE solicitud_adopcion_id = ?", estado, id);
        decision(id, representante, 0, "RECHAZADA", "Otro motivo").andExpect(status().isConflict());
        if (!"ENVIADA".equals(estado)) revision(id, representante, 0).andExpect(status().isConflict());
        assertThat(eventos(id)).isEqualTo(1);
        assertThat(estado(id)).isEqualTo(estado);
    }

    @Test
    void unFalloDeAuditoriaRevierteDecisionYEvento() throws Exception {
        UUID id = crear(mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        AuditoriaAdopcionService objetivo = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(auditoria);
        doThrow(new IllegalStateException("Fallo controlado de auditoría"))
                .when(objetivo).registrarDecision(representante, id, true);
        assertThatThrownBy(() -> decision(id, representante, 1, "APROBADA", ""))
                .hasRootCauseInstanceOf(IllegalStateException.class);
        assertThat(estado(id)).isEqualTo("EN_REVISION");
        assertThat(eventos(id)).isEqualTo(2);
        assertThat(auditorias(id)).isZero();
    }

    @Test
    void decidirRequiereCsrfYElRepresentanteNoPuedeCancelarComoAdoptante() throws Exception {
        UUID id = crear(mascota);
        http.perform(post(ruta(id) + "/revision").with(user(representante.toString()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"versionEsperada\":0}"))
                .andExpect(status().isForbidden());
        http.perform(delete(ruta(id) + "/cancelacion").param("versionEsperada", "0")
                .with(user(representante.toString())).with(csrf())).andExpect(status().isNotFound());
        revision(id, adoptante, 0).andExpect(status().isNotFound());
        assertThat(eventos(id)).isEqualTo(1);
        http.perform(delete(ruta(id) + "/cancelacion").param("versionEsperada", "0")
                .with(user(adoptante.toString())).with(csrf())).andExpect(status().isNoContent());
        revision(id, representante, 1).andExpect(status().isConflict());
    }

    @Test
    void unaRevocacionConcurrenteSeRevalidaAntesDeGuardarLaDecision() throws Exception {
        UUID id = crear(mascota);
        revision(id, representante, 0).andExpect(status().isOk());
        var permisoBloqueado = new CountDownLatch(1);
        var confirmarRevocacion = new CountDownLatch(1);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var revocacion = ejecutor.submit(() -> new TransactionTemplate(transacciones).executeWithoutResult(tx -> {
                jdbc.update("UPDATE organizacion_miembros SET puede_administrar = false WHERE organizacion_id = ?", organizacion);
                permisoBloqueado.countDown();
                try {
                    if (!confirmarRevocacion.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Tiempo agotado");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
            }));
            assertThat(permisoBloqueado.await(5, TimeUnit.SECONDS)).isTrue();
            var respuesta = ejecutor.submit(() -> decision(id, representante, 1, "APROBADA", "")
                    .andReturn().getResponse().getStatus());
            try {
                assertThatThrownBy(() -> respuesta.get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            } finally {
                confirmarRevocacion.countDown();
            }
            revocacion.get(10, TimeUnit.SECONDS);
            assertThat(respuesta.get(10, TimeUnit.SECONDS)).isEqualTo(404);
        }
        assertThat(estado(id)).isEqualTo("EN_REVISION");
        assertThat(eventos(id)).isEqualTo(2);
        assertThat(auditorias(id)).isZero();
    }

    @Test
    void historialComunicableOmiteCorreccionesInternasInclusoEnLaRutaAnterior() throws Exception {
        UUID id = crear(mascota);
        jdbc.update("""
                INSERT INTO evento_solicitud_adopcion(id, solicitud_adopcion_id, actor_usuario_id,
                    accion, estado_nuevo, version_nueva, detalle_correccion)
                VALUES (?, ?, ?, 'CORRECCION_ADOPCION', 'ENVIADA', 0, '{"nota":"Solo para auditoría interna"}'::jsonb)
                """, UUID.randomUUID(), id, representante);
        historial(id, adoptante).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        http.perform(get(ruta(id) + "/eventos").with(user(adoptante.toString())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].actorUsuarioId").doesNotExist())
                .andExpect(jsonPath("$[0].detalleCorreccion").doesNotExist());
    }

    @Test
    void elAdoptanteNoPuedeIntroducirUnaDecisionAlCrearSuSolicitud() throws Exception {
        var datos = new LinkedHashMap<String, Object>();
        datos.put("mascotaId", mascota);
        datos.put("motivacion", "Deseo ofrecer un hogar responsable y seguro.");
        datos.put("tipoContacto", "CORREO");
        datos.put("contacto", "adoptante@example.test");
        datos.put("autorizarContacto", true);
        datos.put("estado", "APROBADA");
        datos.put("motivoUltimaDecision", "Aprobación inventada por el navegador");
        http.perform(post("/api/v1/solicitudes-adopcion").with(user(adoptante.toString()))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andExpect(jsonPath("$.motivoUltimaDecision").isEmpty());
    }

    private UUID usuario(String rol) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO usuarios(id_publico, nombre_completo, email, rol) VALUES (?, 'Persona ficticia D03', ?, ?)", id, id + "@example.test", rol);
        return id;
    }

    private UUID organizacion(UUID representante) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO organizaciones(id, nombre) VALUES (?, 'Refugio ficticio D03')", id);
        jdbc.update("INSERT INTO organizacion_miembros(organizacion_id, usuario_id, puede_administrar) SELECT ?, id, true FROM usuarios WHERE id_publico = ?", id, representante);
        return id;
    }

    private UUID mascota(UUID organizacion, UUID responsable) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO mascota(id, nombre, especie, edad_estimada_meses, tamano, energia,
                    responsable_usuario_id, organizacion_id, disponibilidad)
                VALUES (?, 'Luna ficticia D03', 'GATO', 12, 'MEDIANO', 'MEDIA', ?, ?, 'DISPONIBLE')
                """, id, responsable, organizacion);
        return id;
    }

    private UUID crear(UUID mascotaId) throws Exception {
        var datos = Map.of("mascotaId", mascotaId, "motivacion", "Deseo ofrecer un hogar responsable y seguro.",
                "tipoContacto", "CORREO", "contacto", "adoptante@example.test", "autorizarContacto", true);
        var respuesta = http.perform(post("/api/v1/solicitudes-adopcion").with(user(adoptante.toString()))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(json.readTree(respuesta).get("solicitudAdopcionId").asString());
    }

    private ResultActions revision(UUID id, UUID actor, int version) throws Exception {
        return http.perform(post(ruta(id) + "/revision").with(user(actor.toString())).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("versionEsperada", version))));
    }

    private ResultActions decision(UUID id, UUID actor, int version, String estado, String motivo) throws Exception {
        return http.perform(post(ruta(id) + "/decision").with(user(actor.toString())).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("versionEsperada", version, "estado", estado, "motivo", motivo))));
    }

    private ResultActions historial(UUID id, UUID actor) throws Exception {
        return http.perform(get(ruta(id) + "/historial").with(user(actor.toString())));
    }

    private String ruta(UUID id) { return "/api/v1/solicitudes-adopcion/" + id; }
    private int eventos(UUID id) { return jdbc.queryForObject("SELECT count(*) FROM evento_solicitud_adopcion WHERE solicitud_adopcion_id = ?", Integer.class, id); }
    private int auditorias(UUID id) { return jdbc.queryForObject("SELECT count(*) FROM evento_auditoria WHERE recurso_id = ?", Integer.class, id); }
    private String estado(UUID id) { return jdbc.queryForObject("SELECT estado FROM solicitud_adopcion WHERE solicitud_adopcion_id = ?", String.class, id); }
}
