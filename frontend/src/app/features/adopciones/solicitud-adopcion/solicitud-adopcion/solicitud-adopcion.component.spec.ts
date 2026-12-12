import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { NgForm } from '@angular/forms';
import { of } from 'rxjs';
import { AuthService } from '../../../acceso/auth/services/auth.service';
import { SolicitudAdopcionComponent } from './solicitud-adopcion.component';

/** Recorrido del adoptante con mascotas públicas e historial persistido. */
describe('SolicitudAdopcionComponent', () => {
  let fixture: ComponentFixture<SolicitudAdopcionComponent>;
  let http: HttpTestingController;
  const url = '/api/v1/solicitudes-adopcion';
  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [SolicitudAdopcionComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]),
        { provide: AuthService, useValue: { usuarioEnSesion: () => ({ email: 'ficticio@example.test' }), sesionIniciada$: of(true) } }]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(SolicitudAdopcionComponent);
    http.expectOne(url).flush([]);
  });
  afterEach(() => http.verify());

  it('envía la solicitud de una mascota pública sin requerir activa', () => {
    const componente = fixture.componentInstance;
    componente.mascotaSeleccionada = {
      id: 'm1', nombre: 'Luna', especie: 'GATO', edadEstimadaMeses: 12, tamano: 'MEDIANO', energia: 'MEDIA',
      disponibilidad: 'DISPONIBLE', organizacion: { id: 'o1', nombre: 'Refugio ficticio' }, comportamientos: [], fotoUrl: null
    };
    componente.datosSolicitud.motivacion = 'Deseo darle un hogar responsable y seguro.';
    componente.enviarSolicitud({ resetForm: () => {} } as unknown as NgForm);
    http.expectOne('/api/v1/sesion/csrf').flush({ token: 'ficticio' });
    const alta = http.expectOne(url + '/');
    expect(alta.request.body.mascotaId).toBe('m1');
    expect(alta.request.body.autorizarContacto).toBeTrue();
    alta.flush({ solicitudAdopcionId: 's1', estado: 'ENVIADA' });
    http.expectOne(url).flush([]);
    expect(componente.mensajeExito).toContain('ENVIADA');
  });

  it('muestra el motivo comunicado por el refugio en el historial del titular', () => {
    fixture.componentInstance.verDetalle('s1');
    http.expectOne(url + '/s1').flush({ solicitudAdopcionId: 's1', mascotaId: 'm1', estado: 'RECHAZADA', version: 2 });
    http.expectOne(url + '/s1/historial').flush([
      { id: 'e1', creadoEn: '2026-12-11T12:00:00Z', accion: 'RECHAZO', estadoAnterior: 'EN_REVISION', estadoNuevo: 'RECHAZADA', motivo: 'Espacio insuficiente.' }
    ]);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Espacio insuficiente.');
  });
});