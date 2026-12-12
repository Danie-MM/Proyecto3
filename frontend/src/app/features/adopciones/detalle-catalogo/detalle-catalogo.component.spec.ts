import { TestBed } from '@angular/core/testing';
import { Location } from '@angular/common';
import { By } from '@angular/platform-browser';
import { provideRouter, Router, RouterLink } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../../acceso/auth/services/auth.service';
import { DetalleCatalogoComponent } from './detalle-catalogo.component';

/** El contacto usa el identificador persistido y deja el nombre legible de la ficha. */
describe('DetalleCatalogoComponent', () => {
  it('conecta Contactar al refugio con el seguimiento de la mascota seleccionada', async () => {
    await TestBed.configureTestingModule({ imports: [DetalleCatalogoComponent], providers: [provideRouter([]),
      { provide: AuthService, useValue: { sesionIniciada$: of(true) } },
      { provide: Location, useValue: { getState: () => ({ mascota: {
        id: 'm1', nombre: 'Luna', especie: 'GATO', edadEstimadaMeses: 12, tamano: 'MEDIANO',
        comportamientos: [], fotoUrl: null
      } }) } }
    ] }).compileComponents();
    const fixture = TestBed.createComponent(DetalleCatalogoComponent);
    fixture.detectChanges();
    const enlace = fixture.debugElement.query(By.css('#contactar-button')).injector.get(RouterLink);
    expect(TestBed.inject(Router).serializeUrl(enlace.urlTree!)).toBe('/contactar-refugio/m1');
  });
});