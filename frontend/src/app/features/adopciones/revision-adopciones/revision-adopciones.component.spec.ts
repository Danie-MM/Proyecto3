import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../acceso/auth/services/auth.service';
import { RevisionAdopcionesComponent } from './revision-adopciones.component';
import { RevisionAdopcionService } from './revision-adopcion.service';
import { SolicitudAdopcionData } from '../solicitud-adopcion/solicitud-adopcion-interface/SolicitudAdopcionData';

describe('Panel de revisión de solicitudes', () => {
  let servicio: jasmine.SpyObj<RevisionAdopcionService>;
  const solicitud: SolicitudAdopcionData = {
    solicitudAdopcionId: 'solicitud-1', mascotaId: 'mascota-1', estado: 'EN_REVISION', version: 1,
    motivacion: 'Deseo ofrecer un hogar responsable.', tipoContacto: 'CORREO', contacto: 'ficticio@example.test',
    contactoAutorizadoEn: '2026-12-11T10:00:00', motivoUltimaDecision: null
  };

  beforeEach(async () => {
    servicio = jasmine.createSpyObj('RevisionAdopcionService', ['contexto', 'listar', 'detalle', 'historial', 'revisar', 'decidir']);
    servicio.contexto.and.returnValue(of({ organizaciones: [{ id: 'org-1', nombre: 'Refugio ficticio' }] }));
    servicio.listar.and.returnValue(of([solicitud]));
    servicio.detalle.and.returnValue(of(solicitud));
    servicio.historial.and.returnValue(of([]));
    await TestBed.configureTestingModule({
      imports: [RevisionAdopcionesComponent],
      providers: [provideRouter([]), provideHttpClient(),
        { provide: RevisionAdopcionService, useValue: servicio },
        { provide: AuthService, useValue: { sesionIniciada$: of(true) } }]
    }).compileComponents();
  });

  it('consulta el ámbito actual y exige motivo para rechazar', () => {
    const fixture = TestBed.createComponent(RevisionAdopcionesComponent);
    const panel = fixture.componentInstance;
    panel.verDetalle('solicitud-1');
    panel.motivo = '   ';
    panel.decidir('RECHAZADA');
    fixture.detectChanges();
    expect(servicio.listar).toHaveBeenCalledOnceWith('org-1');
    expect(servicio.decidir).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('requiere un motivo comunicable');
  });

  it('ante un 409 bloquea nuevas decisiones hasta actualizar el detalle', () => {
    const fixture = TestBed.createComponent(RevisionAdopcionesComponent);
    const panel = fixture.componentInstance;
    panel.verDetalle('solicitud-1');
    servicio.decidir.and.returnValue(throwError(() => ({ status: 409 })));
    panel.decidir('APROBADA');
    panel.decidir('APROBADA');
    fixture.detectChanges();
    expect(servicio.decidir).toHaveBeenCalledOnceWith('solicitud-1', 1, 'APROBADA', '');
    expect(panel.conflicto()).toBeTrue();
    const aprobar = Array.from(fixture.nativeElement.querySelectorAll('button'))
      .find((boton: any) => boton.textContent.includes('Aprobar')) as HTMLButtonElement;
    expect(aprobar.disabled).toBeTrue();
    servicio.detalle.and.returnValue(of({ ...solicitud, version: 2 }));
    panel.verDetalle('solicitud-1');
    expect(panel.conflicto()).toBeFalse();
    expect(panel.seleccionada()?.version).toBe(2);
  });

  it('borra detalle, contactos e historial cuando el servidor revoca el acceso', () => {
    const fixture = TestBed.createComponent(RevisionAdopcionesComponent);
    const panel = fixture.componentInstance;
    panel.verDetalle('solicitud-1');
    servicio.decidir.and.returnValue(throwError(() => ({ status: 404 })));
    panel.decidir('APROBADA');
    fixture.detectChanges();
    expect(panel.seleccionada()).toBeNull();
    expect(panel.solicitudes()).toEqual([]);
    expect(panel.historial()).toEqual([]);
    expect(fixture.nativeElement.textContent).not.toContain(solicitud.contacto);
  });
});
