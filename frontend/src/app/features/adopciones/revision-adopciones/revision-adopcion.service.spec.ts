import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { RevisionAdopcionService } from './revision-adopcion.service';

describe('Escrituras de revisión con CSRF', () => {
  let http: HttpTestingController;
  let servicio: RevisionAdopcionService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    servicio = TestBed.inject(RevisionAdopcionService);
  });
  afterEach(() => http.verify());

  it('envía versión y motivo sin permitir un actor elegido por el navegador', () => {
    servicio.decidir('solicitud-1', 3, 'RECHAZADA', 'Espacio insuficiente.').subscribe();
    http.expectOne('/api/v1/sesion/csrf').flush({ token: 'csrf-ficticio' });
    const peticion = http.expectOne('/api/v1/solicitudes-adopcion/solicitud-1/decision');
    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.headers.get('X-CSRF-TOKEN')).toBe('csrf-ficticio');
    expect(peticion.request.body).toEqual({ versionEsperada: 3, estado: 'RECHAZADA', motivo: 'Espacio insuficiente.' });
    peticion.flush({ estado: 'RECHAZADA', version: 4 });
  });
});
