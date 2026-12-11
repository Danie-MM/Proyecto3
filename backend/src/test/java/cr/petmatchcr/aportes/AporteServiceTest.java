
package cr.petmatchcr.aportes;

import cr.petmatchcr.acceso.ContextoAccesoLocal;
import cr.petmatchcr.campanias.Campania;
import cr.petmatchcr.campanias.CampaniaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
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
class AporteServiceTest {

    @Mock
    private AporteRepository aporteRepository;

    @Mock
    private AporteIdempotenciaRepository aporteIdempotenciaRepository;

    @Mock
    private CampaniaRepository campaniaRepository;

    @Mock
    private ContextoAccesoLocal contextoAccesoLocal;

    @InjectMocks
    private AporteService aporteService;

    @Test
    void registrarAporte_exitoso_cuandoCampaniaEstaActivaYVigente() {
        UUID orgId = UUID.randomUUID();
        UUID campaniaId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID aporteId = UUID.randomUUID();

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        Campania campania = new Campania();
        campania.setOrganizacionId(orgId);
        campania.setEstado("ACTIVA");
        campania.setFechaInicio(LocalDate.now().minusDays(2));
        campania.setFechaFin(LocalDate.now().plusDays(10));

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setCampaniaId(campaniaId);
        request.setMonto("15000");
        request.setMoneda("CRC");
        request.setMensaje("  Apoyo para alimento  ");

        Aporte guardado = crearAportePersistido(
                aporteId, orgId, campaniaId, actorId,
                new BigDecimal("15000.00"), "Apoyo para alimento"
        );

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);
        when(campaniaRepository.findById(campaniaId))
                .thenReturn(Optional.of(campania));
        when(aporteIdempotenciaRepository.reservar(
                eq(actorId), eq("key-unica-001"), anyString()))
                .thenReturn(true);
        when(aporteRepository.saveAndFlush(any(Aporte.class)))
                .thenReturn(guardado);

        var resultado = aporteService.registrarAporte(
                actorId.toString(), "key-unica-001", request
        );

        assertFalse(resultado.duplicadoPorIdempotencia());
        assertNotNull(resultado.respuesta().id());
        assertNotNull(resultado.respuesta().referenciaOperacion());
        assertEquals(actorId, resultado.respuesta().donanteId());
        assertEquals("15000.00", resultado.respuesta().monto());
        assertEquals("CRC", resultado.respuesta().moneda());
        assertEquals("PENDIENTE", resultado.respuesta().estado());
        assertEquals("PRUEBA", resultado.respuesta().modo());
        assertFalse(resultado.respuesta().conciliacionPendiente());
        assertEquals("Apoyo para alimento", resultado.respuesta().mensaje());

        verify(aporteRepository, times(1))
                .saveAndFlush(any(Aporte.class));

        verify(aporteIdempotenciaRepository, times(1))
                .asociarAporte(
                        eq(actorId),
                        eq("key-unica-001"),
                        anyString(),
                        eq(aporteId)
                );
    }

    @Test
    void registrarAporte_retornaAporteExistente_cuandoSeRepiteLaMismaClaveYDatos() {
        UUID orgId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID aporteId = UUID.randomUUID();

        String clave = "key-repetida-99";

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setMonto("10000.50");
        request.setMoneda("CRC");

        Aporte guardado = crearAportePersistido(
                aporteId, orgId, null, actorId,
                new BigDecimal("10000.50"), null
        );

        AtomicReference<String> huellaReservada = new AtomicReference<>();

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);

        when(aporteIdempotenciaRepository.reservar(
                eq(actorId), eq(clave), anyString()))
                .thenAnswer(invocation -> {
                    String huella = invocation.getArgument(2);
                    return huellaReservada.compareAndSet(null, huella);
                });

        when(aporteIdempotenciaRepository.buscar(actorId, clave))
                .thenAnswer(invocation -> Optional.of(
                        new AporteIdempotenciaRepository.Registro(
                                huellaReservada.get(), aporteId
                        )
                ));

        when(aporteRepository.saveAndFlush(any(Aporte.class)))
                .thenReturn(guardado);

        when(aporteRepository.findById(aporteId))
                .thenReturn(Optional.of(guardado));

        var primerIntento = aporteService.registrarAporte(
                actorId.toString(), clave, request
        );

        var segundoIntento = aporteService.registrarAporte(
                actorId.toString(), clave, request
        );

        assertFalse(primerIntento.duplicadoPorIdempotencia());
        assertTrue(segundoIntento.duplicadoPorIdempotencia());

        assertEquals(
                primerIntento.respuesta().id(),
                segundoIntento.respuesta().id()
        );

        verify(aporteRepository, times(1))
                .saveAndFlush(any(Aporte.class));

        verify(aporteRepository, times(1))
                .findById(aporteId);

        verify(aporteIdempotenciaRepository, times(1))
                .asociarAporte(
                        eq(actorId),
                        eq(clave),
                        anyString(),
                        eq(aporteId)
                );
    }

    @Test
    void registrarAporte_lanzaConflict_cuandoLaClaveSeReutilizaConDatosDiferentes() {
        UUID orgId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID aporteId = UUID.randomUUID();

        String clave = "key-conflicto";

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        AporteCreacionRequest primerRequest = new AporteCreacionRequest();
        primerRequest.setOrganizacionId(orgId);
        primerRequest.setMonto("5000.00");
        primerRequest.setMoneda("CRC");

        AporteCreacionRequest segundoRequest = new AporteCreacionRequest();
        segundoRequest.setOrganizacionId(orgId);
        segundoRequest.setMonto("9000.00");
        segundoRequest.setMoneda("CRC");

        Aporte guardado = crearAportePersistido(
                aporteId, orgId, null, actorId,
                new BigDecimal("5000.00"), null
        );

        AtomicReference<String> huellaReservada = new AtomicReference<>();

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);

        when(aporteIdempotenciaRepository.reservar(
                eq(actorId), eq(clave), anyString()))
                .thenAnswer(invocation -> {
                    String huella = invocation.getArgument(2);
                    return huellaReservada.compareAndSet(null, huella);
                });

        when(aporteIdempotenciaRepository.buscar(actorId, clave))
                .thenAnswer(invocation -> Optional.of(
                        new AporteIdempotenciaRepository.Registro(
                                huellaReservada.get(), aporteId
                        )
                ));

        when(aporteRepository.saveAndFlush(any(Aporte.class)))
                .thenReturn(guardado);

        aporteService.registrarAporte(
                actorId.toString(), clave, primerRequest
        );

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.registrarAporte(
                        actorId.toString(), clave, segundoRequest
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(aporteRepository, times(1))
                .saveAndFlush(any(Aporte.class));

        verify(aporteIdempotenciaRepository, times(1))
                .asociarAporte(
                        eq(actorId),
                        eq(clave),
                        anyString(),
                        eq(aporteId)
                );
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoMontoEsNumericoOCero() {
        UUID actorId = UUID.randomUUID();

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);

        AporteCreacionRequest montoNumerico = new AporteCreacionRequest();
        montoNumerico.setOrganizacionId(UUID.randomUUID());
        montoNumerico.setMonto(15000);
        montoNumerico.setMoneda("CRC");

        ResponseStatusException exNumero = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.registrarAporte(
                        actorId.toString(), null, montoNumerico
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exNumero.getStatusCode());

        AporteCreacionRequest montoCero = new AporteCreacionRequest();
        montoCero.setOrganizacionId(UUID.randomUUID());
        montoCero.setMonto("0.00");
        montoCero.setMoneda("CRC");

        ResponseStatusException exCero = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.registrarAporte(
                        actorId.toString(), null, montoCero
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exCero.getStatusCode());

        verify(aporteRepository, never())
                .saveAndFlush(any(Aporte.class));
        verify(aporteIdempotenciaRepository, never())
                .reservar(any(), anyString(), anyString());
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoClienteEnviaCamposProhibidos() {
        UUID actorId = UUID.randomUUID();

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(UUID.randomUUID());
        request.setMonto("2500.00");
        request.setMoneda("CRC");
        request.setDonanteId(UUID.randomUUID());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.registrarAporte(
                        actorId.toString(), null, request
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(aporteRepository, never())
                .saveAndFlush(any(Aporte.class));
        verify(aporteIdempotenciaRepository, never())
                .reservar(any(), anyString(), anyString());
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoClaveSupera128Caracteres() {
        UUID actorId = UUID.randomUUID();

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(UUID.randomUUID());
        request.setMonto("2500.00");
        request.setMoneda("CRC");

        String claveLarga = "a".repeat(129);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.registrarAporte(
                        actorId.toString(), claveLarga, request
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(aporteIdempotenciaRepository, never())
                .reservar(any(), anyString(), anyString());
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoCampaniaEstaCerrada() {
        UUID orgId = UUID.randomUUID();
        UUID campaniaId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        var orgActiva = mock(ContextoAccesoLocal.OrganizacionSimulada.class);
        when(orgActiva.id()).thenReturn(orgId);
        when(orgActiva.activa()).thenReturn(true);

        Campania campaniaCerrada = new Campania();
        campaniaCerrada.setOrganizacionId(orgId);
        campaniaCerrada.setEstado("CERRADA");
        campaniaCerrada.setFechaInicio(LocalDate.now().minusDays(5));
        campaniaCerrada.setFechaFin(LocalDate.now().plusDays(5));

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setCampaniaId(campaniaId);
        request.setMonto("5000.00");
        request.setMoneda("CRC");

        when(contextoAccesoLocal.exigirActorAutenticado(actorId.toString()))
                .thenReturn(actorId);
        when(contextoAccesoLocal.obtenerOrganizacion(orgId))
                .thenReturn(orgActiva);
        when(campaniaRepository.findById(campaniaId))
                .thenReturn(Optional.of(campaniaCerrada));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.registrarAporte(
                        actorId.toString(), null, request
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(aporteRepository, never())
                .saveAndFlush(any(Aporte.class));
    }

    @Test
    void obtenerPorId_lanzaNotFound_cuandoAportePerteneceAOtroUsuario() {
        UUID aporteId = UUID.randomUUID();
        UUID duenoReal = UUID.randomUUID();
        UUID otroActor = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        Aporte aporteAjeno = new Aporte();
        aporteAjeno.setId(aporteId);
        aporteAjeno.setDonanteId(duenoReal);
        aporteAjeno.setOrganizacionId(orgId);

        when(contextoAccesoLocal.exigirActorAutenticado(otroActor.toString()))
                .thenReturn(otroActor);
        when(aporteRepository.findById(aporteId))
                .thenReturn(Optional.of(aporteAjeno));
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(otroActor, orgId))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.obtenerPorId(
                        otroActor.toString(), aporteId
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void obtenerPorId_exitoso_cuandoEsRepresentanteDeLaOrganizacionReceptora() {
        UUID aporteId = UUID.randomUUID();
        UUID donante = UUID.randomUUID();
        UUID representanteOrg = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        Aporte aporte = crearAportePersistido(
                aporteId,
                orgId,
                null,
                donante,
                new BigDecimal("12500.00"),
                null
        );

        when(contextoAccesoLocal.exigirActorAutenticado(representanteOrg.toString()))
                .thenReturn(representanteOrg);
        when(aporteRepository.findById(aporteId))
                .thenReturn(Optional.of(aporte));
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(
                representanteOrg, orgId))
                .thenReturn(true);

        AporteDetalleRespuesta detalle =
                aporteService.obtenerPorId(
                        representanteOrg.toString(), aporteId
                );

        assertEquals(aporteId, detalle.id());
        assertEquals("12500.00", detalle.monto());
    }

    @Test
    void listar_lanzaForbidden_cuandoVistaRecibidosSinPermisosDeOrganizacion() {
        UUID actorSinPermisos = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        when(contextoAccesoLocal.exigirActorAutenticado(actorSinPermisos.toString()))
                .thenReturn(actorSinPermisos);
        when(contextoAccesoLocal.puedeAdministrarOrganizacion(
                actorSinPermisos, orgId))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> aporteService.listar(
                        actorSinPermisos.toString(),
                        "RECIBIDOS",
                        orgId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        0,
                        20
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());

        verify(aporteRepository, never())
                .findAll(
                        ArgumentMatchers.<Specification<Aporte>>any(),
                        any(Pageable.class)
                );
    }

    private Aporte crearAportePersistido(
            UUID aporteId,
            UUID orgId,
            UUID campaniaId,
            UUID donanteId,
            BigDecimal monto,
            String mensaje) {

        Aporte aporte = new Aporte();

        aporte.setId(aporteId);
        aporte.setReferenciaOperacion(UUID.randomUUID());
        aporte.setOrganizacionId(orgId);
        aporte.setCampaniaId(campaniaId);
        aporte.setDonanteId(donanteId);
        aporte.setMontoCrc(monto);
        aporte.setMoneda("CRC");
        aporte.setEstado("PENDIENTE");
        aporte.setModo("PRUEBA");
        aporte.setConciliacionPendiente(false);
        aporte.setMensaje(mensaje);
        aporte.setCreadoEn(OffsetDateTime.now(ZoneOffset.UTC));
        aporte.setVersion(0L);

        return aporte;
    }
}
