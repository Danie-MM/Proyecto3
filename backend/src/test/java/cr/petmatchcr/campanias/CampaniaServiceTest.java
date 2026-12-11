package cr.petmatchcr.campanias;
import cr.petmatchcr.acceso.ContextoAccesoLocal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaniaServiceTest {

    @Mock
    private CampaniaRepository campaniaRepository;

    @Mock
    private CampaniaIdempotenciaRepository idempotenciaRepository;

    @Mock
    private ContextoAccesoLocal contextoAccesoLocal;

    @InjectMocks
    private CampaniaService campaniaService;

    @Test
    void crearCampania_exitosa_cuandoActorEsRepresentanteYOrganizacionEstaActiva() {
        UUID actorId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        String clave = "camp-key-01";

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        CampaniaCreacionRequest request = new CampaniaCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setNombre("  Jornada de Esterilización  ");
        request.setDescripcion("  Campaña mensual en San José  ");
        request.setFechaInicio(LocalDate.now().minusDays(1));
        request.setFechaFin(LocalDate.now().plusDays(15));

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(actorId, orgId))
                .thenReturn(true);
        when(contextoAccesoLocal.esOrganizacionActiva(orgId))
                .thenReturn(true);

        when(idempotenciaRepository.reservar(
                eq(actorId), eq(clave), anyString()
        )).thenReturn(true);

        when(campaniaRepository.saveAndFlush(any(Campania.class)))
                .thenAnswer(inv -> {
                    Campania c = inv.getArgument(0);
                    c.setId(UUID.randomUUID());
                    c.setEstado("ACTIVA");
                    c.setCreadoEn(OffsetDateTime.now(ZoneOffset.UTC));
                    c.setVersion(0L);
                    return c;
                });

        var resultado = campaniaService.crearCampania(
                actorId.toString(), clave, request
        );

        assertFalse(resultado.duplicadaPorIdempotencia());
        assertNotNull(resultado.respuesta().id());
        assertEquals(actorId, resultado.respuesta().creadoPorId());
        assertEquals("Jornada de Esterilización", resultado.respuesta().nombre());
        assertEquals("ACTIVA", resultado.respuesta().estado());
        assertTrue(resultado.respuesta().disponibleParaAporte());

        verify(campaniaRepository, times(1))
                .saveAndFlush(any(Campania.class));
        verify(idempotenciaRepository, times(1))
                .asociarCampania(eq(actorId), eq(clave), anyString(), any(UUID.class));
    }

    @Test
    void crearCampania_reutilizaOperacionPersistida_yConflictaConPayloadDistinto() {
        UUID actorId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        String clave = "key-dup-camp";

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        CampaniaCreacionRequest request1 = new CampaniaCreacionRequest();
        request1.setOrganizacionId(orgId);
        request1.setNombre("Rescate Invernal");
        request1.setDescripcion("Alimento y cobijas");
        request1.setFechaInicio(LocalDate.now());
        request1.setFechaFin(LocalDate.now().plusDays(10));

        CampaniaCreacionRequest requestDistinto = new CampaniaCreacionRequest();
        requestDistinto.setOrganizacionId(orgId);
        requestDistinto.setNombre("Otro Nombre");
        requestDistinto.setDescripcion("Alimento y cobijas");
        requestDistinto.setFechaInicio(LocalDate.now());
        requestDistinto.setFechaFin(LocalDate.now().plusDays(10));

        AtomicReference<String> huellaReservada = new AtomicReference<>();
        AtomicReference<Campania> campaniaPersistida = new AtomicReference<>();

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(actorId, orgId))
                .thenReturn(true);
        when(contextoAccesoLocal.esOrganizacionActiva(orgId))
                .thenReturn(true);

        // Primera solicitud: reserva nueva.
        // Solicitudes siguientes: la clave ya está reservada.
        when(idempotenciaRepository.reservar(
                eq(actorId), eq(clave), anyString()
        )).thenAnswer(inv ->
                huellaReservada.compareAndSet(
                        null, inv.getArgument(2)
                )
        );

        when(campaniaRepository.saveAndFlush(any(Campania.class)))
                .thenAnswer(inv -> {
                    Campania c = inv.getArgument(0);
                    c.setId(UUID.randomUUID());
                    c.setEstado("ACTIVA");
                    c.setCreadoEn(OffsetDateTime.now(ZoneOffset.UTC));
                    c.setVersion(0L);
                    campaniaPersistida.set(c);
                    return c;
                });

        when(idempotenciaRepository.buscar(actorId, clave))
                .thenAnswer(inv -> Optional.of(
                        new CampaniaIdempotenciaRepository.Registro(
                                huellaReservada.get(),
                                campaniaPersistida.get().getId()
                        )
                ));

        when(campaniaRepository.findById(any(UUID.class)))
                .thenAnswer(inv -> Optional.ofNullable(
                        campaniaPersistida.get()
                ));

        var primerIntento = campaniaService.crearCampania(
                actorId.toString(), clave, request1
        );

        var segundoIntento = campaniaService.crearCampania(
                actorId.toString(), clave, request1
        );

        assertFalse(primerIntento.duplicadaPorIdempotencia());
        assertTrue(segundoIntento.duplicadaPorIdempotencia());
        assertEquals(
                primerIntento.respuesta().id(),
                segundoIntento.respuesta().id()
        );

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> campaniaService.crearCampania(
                        actorId.toString(), clave, requestDistinto
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(campaniaRepository, times(1))
                .saveAndFlush(any(Campania.class));
    }

    @Test
    void crearCampania_rechazaClaveIdempotenciaAusente() {
        UUID actorId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        CampaniaCreacionRequest request = new CampaniaCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setNombre("Campaña de prueba");
        request.setDescripcion("Descripción válida");
        request.setFechaInicio(LocalDate.now());
        request.setFechaFin(LocalDate.now().plusDays(5));

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(actorId, orgId))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> campaniaService.crearCampania(
                        actorId.toString(), null, request
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(idempotenciaRepository, never())
                .reservar(any(), anyString(), anyString());
        verify(campaniaRepository, never()).saveAndFlush(any());
    }

    @Test
    void crearCampania_lanzaForbidden_cuandoActorNoRepresentaLaOrganizacion() {
        UUID actorId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        CampaniaCreacionRequest request = new CampaniaCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setNombre("Campaña Sin Permisos");
        request.setDescripcion("Descripción válida");
        request.setFechaInicio(LocalDate.now());
        request.setFechaFin(LocalDate.now().plusDays(5));

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(actorId, orgId))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> campaniaService.crearCampania(
                        actorId.toString(), null, request
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());

        verify(campaniaRepository, never()).saveAndFlush(any());
    }

    @Test
    void crearCampania_lanzaBadRequest_cuandoOrganizacionEstaInactiva() {
        UUID actorId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        var orgInactiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgInactiva.activa()).thenReturn(false);

        CampaniaCreacionRequest request = new CampaniaCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setNombre("Campaña Org Inactiva");
        request.setDescripcion("Descripción válida");
        request.setFechaInicio(LocalDate.now());
        request.setFechaFin(LocalDate.now().plusDays(5));

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgInactiva);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> campaniaService.crearCampania(
                        actorId.toString(), null, request
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(campaniaRepository, never()).saveAndFlush(any());
    }

    @Test
    void cambiarEstado_lanzaBadRequest_cuandoCampaniaYaEstaCerrada() {
        UUID actorId = UUID.randomUUID();
        UUID campaniaId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        Campania campaniaCerrada = new Campania();
        campaniaCerrada.setId(campaniaId);
        campaniaCerrada.setOrganizacionId(orgId);
        campaniaCerrada.setEstado("CERRADA");

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(campaniaRepository.findById(campaniaId))
                .thenReturn(Optional.of(campaniaCerrada));
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(actorId, orgId))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> campaniaService.cambiarEstado(
                        actorId.toString(), campaniaId, "ACTIVA"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(campaniaRepository, never()).save(any());
    }
}
