package cr.petmatchcr.aportes;

import cr.petmatchcr.campanias.Campania;
import cr.petmatchcr.campanias.CampaniaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AporteServiceTest {

    @Mock
    private AporteRepository aporteRepository;

    @Mock
    private CampaniaRepository campaniaRepository;

    @InjectMocks
    private AporteService aporteService;

    @Test
    void registrarAporte_exitoso_cuandoCampaniaEstaActivaYVigente() {
        UUID orgId = UUID.randomUUID();
        UUID campaniaId = UUID.randomUUID();
        UUID donanteId = UUID.randomUUID();

        Campania campania = new Campania();
        campania.setOrganizacionId(orgId);
        campania.setEstado("ACTIVA");
        campania.setFechaInicio(LocalDate.now().minusDays(2));
        campania.setFechaFin(LocalDate.now().plusDays(10));

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setCampaniaId(campaniaId);
        request.setDonanteId(donanteId);
        request.setMontoCrc(new BigDecimal("15000.00"));
        request.setMensaje("  Apoyo para alimento  ");

        when(campaniaRepository.findById(campaniaId)).thenReturn(Optional.of(campania));
        when(aporteRepository.save(any(Aporte.class))).thenAnswer(inv -> {
            Aporte guardado = inv.getArgument(0);
            guardado.setId(UUID.randomUUID());
            return guardado;
        });

        var resultado = aporteService.registrarAporte("key-unica-001", request);

        assertFalse(resultado.duplicadoPorIdempotencia());
        assertNotNull(resultado.respuesta().getId());
        assertEquals("CRC", resultado.respuesta().getMoneda());
        assertEquals("PENDIENTE", resultado.respuesta().getEstado());
        assertEquals("Apoyo para alimento", resultado.respuesta().getMensaje());
        verify(aporteRepository, times(1)).save(any(Aporte.class));
    }

    @Test
    void registrarAporte_retornaCache_cuandoSeRepiteIdempotencyKey() {
        UUID orgId = UUID.randomUUID();
        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setMontoCrc(new BigDecimal("10000.00"));

        when(aporteRepository.save(any(Aporte.class))).thenAnswer(inv -> {
            Aporte guardado = inv.getArgument(0);
            guardado.setId(UUID.randomUUID());
            return guardado;
        });

        var primerIntento = aporteService.registrarAporte("key-repetida-99", request);
        var segundoIntento = aporteService.registrarAporte("key-repetida-99", request);

        assertFalse(primerIntento.duplicadoPorIdempotencia());
        assertTrue(segundoIntento.duplicadoPorIdempotencia());
        assertEquals(primerIntento.respuesta().getId(), segundoIntento.respuesta().getId());
        verify(aporteRepository, times(1)).save(any(Aporte.class));
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoCampaniaEstaCerrada() {
        UUID orgId = UUID.randomUUID();
        UUID campaniaId = UUID.randomUUID();

        Campania campaniaCerrada = new Campania();
        campaniaCerrada.setOrganizacionId(orgId);
        campaniaCerrada.setEstado("CERRADA");
        campaniaCerrada.setFechaInicio(LocalDate.now().minusDays(5));
        campaniaCerrada.setFechaFin(LocalDate.now().plusDays(5));

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setCampaniaId(campaniaId);
        request.setMontoCrc(new BigDecimal("5000.00"));

        when(campaniaRepository.findById(campaniaId)).thenReturn(Optional.of(campaniaCerrada));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> aporteService.registrarAporte(null, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(aporteRepository, never()).save(any());
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoCampaniaEstaFueraDeFechas() {
        UUID orgId = UUID.randomUUID();
        UUID campaniaId = UUID.randomUUID();

        Campania campaniaVencida = new Campania();
        campaniaVencida.setOrganizacionId(orgId);
        campaniaVencida.setEstado("ACTIVA");
        campaniaVencida.setFechaInicio(LocalDate.now().minusDays(20));
        campaniaVencida.setFechaFin(LocalDate.now().minusDays(3));

        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(orgId);
        request.setCampaniaId(campaniaId);
        request.setMontoCrc(new BigDecimal("5000.00"));

        when(campaniaRepository.findById(campaniaId)).thenReturn(Optional.of(campaniaVencida));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> aporteService.registrarAporte(null, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(aporteRepository, never()).save(any());
    }

    @Test
    void registrarAporte_lanzaBadRequest_cuandoMontoEsCeroONegativo() {
        AporteCreacionRequest request = new AporteCreacionRequest();
        request.setOrganizacionId(UUID.randomUUID());
        request.setMontoCrc(BigDecimal.ZERO);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> aporteService.registrarAporte(null, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(aporteRepository, never()).save(any());
    }

    @Test
    void obtenerPorId_lanzaNotFound_cuandoAporteNoExiste() {
        UUID idInexistente = UUID.randomUUID();
        when(aporteRepository.findById(idInexistente)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> aporteService.obtenerPorId(idInexistente));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}