import { TestBed } from '@angular/core/testing';
import { provideRouter, ActivatedRoute } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../acceso/auth/services/auth.service';
import { CatalogoService } from '../catalogo/catalogoservice/CatalogoService';
import { SolicitudAdopcionService } from '../solicitud-adopcion/solicitud-adopcion-service/SolicitudAdopcionService';
import { RevisionAdopcionService } from './revision-adopcion.service';
import { ContactoRefugioComponent } from './contacto-refugio.component';

describe('Seguimiento comunicable para el adoptante', () => {
  it('conserva el historial propio aunque la mascota haya salido del catálogo público', async () => {
    const solicitud = { solicitudAdopcionId: 's1', mascotaId: 'm1', estado: 'RECHAZADA', motivoUltimaDecision: 'Espacio insuficiente.' };
    await TestBed.configureTestingModule({
      imports: [ContactoRefugioComponent],
      providers: [provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => 'm1' } } } },
        { provide: AuthService, useValue: { sesionIniciada$: of(true) } },
        { provide: CatalogoService, useValue: { getMascotaById: () => throwError(() => ({ status: 404 })) } },
        { provide: SolicitudAdopcionService, useValue: { getAllSolicitudes: () => of([solicitud]) } },
        { provide: RevisionAdopcionService, useValue: { detalle: () => of(solicitud), historial: () => of([
          { id: 'e1', creadoEn: '2026-12-11T12:00:00Z', accion: 'RECHAZO', estadoAnterior: 'EN_REVISION', estadoNuevo: 'RECHAZADA', motivo: 'Espacio insuficiente.' }
        ]) } }]
    }).compileComponents();
    const fixture = TestBed.createComponent(ContactoRefugioComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Espacio insuficiente.');
    expect(fixture.nativeElement.textContent).toContain('EN REVISION → RECHAZADA');
  });
});
