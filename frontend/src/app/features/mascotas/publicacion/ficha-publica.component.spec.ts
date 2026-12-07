import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { FichaPublicaComponent } from './ficha-publica.component';

describe('Ficha pública de mascota', () => {
  const id = '10000000-0000-4000-8000-000000000004';
  const url = '/api/v1/mascotas/' + id;
  const mascota = {
    id, nombre: 'Coco', especie: 'PERRO', edadEstimadaMeses: 18, tamano: 'GRANDE', energia: 'ALTA',
    organizacion: { id: 'org', nombre: 'Refugio A' }, disponibilidad: 'DISPONIBLE',
    descripcion: 'Le gusta jugar en el parque.', comportamientos: [], fotoUrl: url + '/foto/publica',
  };
  let http: HttpTestingController;
  let navegador: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'catalogo/:id', component: FichaPublicaComponent }]),
        provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    navegador = await RouterTestingHarness.create('/catalogo/' + id);
  });

  afterEach(() => http.verify());

  it('usa solo la lectura pública y quita la foto si se retira la publicación', () => {
    http.expectOne({ method: 'GET', url: url + '/publica' }).flush(mascota);
    navegador.detectChanges();
    const ficha = navegador.routeNativeElement!;
    expect(ficha.textContent).toContain(mascota.descripcion);
    expect(ficha.querySelector('img')?.getAttribute('src')).toBe(mascota.fotoUrl);
    spyOnProperty(document, 'visibilityState', 'get').and.returnValue('visible');
    document.dispatchEvent(new Event('visibilitychange'));
    http.expectOne(url + '/publica').flush({}, { status: 404, statusText: 'No encontrada' });
    navegador.detectChanges();
    expect(ficha.querySelector('img')).toBeNull();
    expect(ficha.textContent).not.toContain('Coco');
    expect(ficha.textContent).toContain('ya no está disponible');
  });

  it('ignora una URL privada y nunca muestra datos de expediente', () => {
    http.expectOne(url + '/publica').flush({ ...mascota, fotoUrl: url + '/foto', vacunas: ['Dato privado'] });
    navegador.detectChanges();
    expect(navegador.routeNativeElement!.querySelector('img')).toBeNull();
    expect(navegador.routeNativeElement!.textContent).not.toContain('Dato privado');
  });

  it('permite reintentar tras una falla temporal sin confundirla con un retiro', () => {
    http.expectOne(url + '/publica').flush({}, {status: 503, statusText: 'Servicio no disponible'});
    navegador.detectChanges();
    navegador.routeNativeElement!.querySelector('button')!.click();
    http.expectOne(url + '/publica').flush(mascota);
    navegador.detectChanges();
    expect(navegador.routeNativeElement!.textContent).toContain('Coco');
  });
});
