import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed, fakeAsync, flushMicrotasks } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../../../acceso/auth/services/auth.service';
import { MascotaData } from '../catalogointerface/CatalogoData';
import { CatalogoComponent } from './catalogo.component';

/** Verifica el catálogo público con la paginación local utilizada por esta pantalla. */
describe('CatalogoComponent', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<CatalogoComponent>;
  const url = '/api/v1/catalogo/mascotas';
  const mascota: MascotaData = {
    id: 'mascota-1', nombre: 'Luna', especie: 'PERRO', edadEstimadaMeses: 8,
    tamano: 'MEDIANO', energia: 'MEDIA', disponibilidad: 'DISPONIBLE',
    organizacion: { id: 'org-1', nombre: 'Refugio ficticio' },
    comportamientos: [{ id: 'etiqueta-1', nombre: 'Sociable' }], fotoUrl: '/foto-ficticia.jpg'
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [CatalogoComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]),
        { provide: AuthService, useValue: { sesionIniciada$: of(true) } }]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(CatalogoComponent);
  });
  afterEach(() => http.verify());

  it('muestra mascotas públicas sin exigir los campos privados activa y organizacionId', fakeAsync(() => {
    http.expectOne(req => req.url === url).flush({ elementos: [mascota], pagina: 0, limite: 100, totalElementos: 1 });
    flushMicrotasks();
    fixture.detectChanges();
    expect(fixture.componentInstance.catalogoList).toEqual([mascota]);
    expect(fixture.nativeElement.textContent).toContain('Luna');

    http.expectNone(req => req.url === '/api/v1/mascotas');
  }));

  it('filtra el catálogo cargado sin consultar el endpoint privado', fakeAsync(() => {
    http.expectOne(req => req.url === url).flush({
      elementos: [mascota, { ...mascota, id: 'm2', nombre: 'Milo', especie: 'GATO' }],
      pagina: 0, limite: 100, totalElementos: 2
    });
    flushMicrotasks();
    fixture.componentInstance.filtros = { especie: 'GATO' };
    fixture.componentInstance.loadMascotas();
    fixture.detectChanges();
    expect(fixture.componentInstance.catalogoList.map(m => m.nombre)).toEqual(['Milo']);
    http.expectNone(req => req.url === '/api/v1/mascotas');
  }));

  it('comunica un fallo de carga', fakeAsync(() => {
    http.expectOne(req => req.url === url).flush({}, { status: 503, statusText: 'No disponible' });
    flushMicrotasks();
    fixture.detectChanges();
    expect(fixture.componentInstance.errorCarga).toContain('No se pudo cargar');
    expect(fixture.componentInstance.catalogoList).toEqual([]);
  }));
});