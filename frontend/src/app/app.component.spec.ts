import { of, Subject } from 'rxjs';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AppComponent } from './app.component';
import { AuthService } from './features/acceso/auth/services/auth.service';

@Component({
  standalone: true,
  template: '<p>Pantalla de prueba</p>'
})
class VistaPrueba {}

describe('Menú común de módulos', () => {
  let token: string | null;
  let administrador: boolean;
  let solicitudesCierre: number;
  let cierrePendiente: Subject<void> | null;

  const rutas = [
    'login',
    'registro',
    'mascotas',
    'organizaciones',
    'catalogo',
    'mi-ubicacion',
    'publicar-extravio',
    'reportes-extravio',
    'comprobar-entorno',
    'auditoria',
    'solicitudes-refugio'
  ];

  const enlacesAutenticados = [
    '/mascotas',
    '/organizaciones',
    '/catalogo',
    '/mi-ubicacion',
    '/publicar-extravio',
    '/reportes-extravio',
    '/comprobar-entorno',
    '/solicitudes-refugio'
  ];

  beforeEach(() => {
    token = null;
    administrador = false;
    solicitudesCierre = 0;
    cierrePendiente = null;

    TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideRouter(
          rutas.map(path => ({
            path,
            component: VistaPrueba
          }))
        ),
        {
          provide: AuthService,
          useValue: {
            obtenerToken: () => token,

            usuarioEnSesion: () =>
              token ? { nombreCompleto: 'Persona de Prueba' } : null,

            hasRole: (rol: string) =>
              administrador && rol === 'ADMINISTRADOR',

            cerrarSesionEnServidor: () => {
              solicitudesCierre++;
              return cierrePendiente ?? of(undefined);
            },

            cerrarSesion: () => token = null
          }
        }
      ]
    });
  });

  it('muestra solamente el catálogo cuando no existe sesión', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    for (const url of ['/catalogo', '/login', '/registro']) {
      await router.navigateByUrl(url);
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();

      const nav: HTMLElement =
        fixture.nativeElement.querySelector('nav');

      expect(
        Array.from(nav.querySelectorAll('a'))
          .map(a => a.getAttribute('href'))
      ).toEqual(['/catalogo']);

      expect(fixture.nativeElement.textContent)
        .toContain('Iniciar sesión');

      expect(
        fixture.nativeElement.querySelector('.cuenta')
          .getAttribute('href')
      ).toContain('returnUrl=%2Fcatalogo');
    }
  });

  it('mantiene los enlaces de los módulos para usuarios autenticados', async () => {
    token = 'sesion-de-prueba';

    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    for (const url of enlacesAutenticados) {
      await router.navigateByUrl(url);
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();

      const nav: HTMLElement =
        fixture.nativeElement.querySelector('nav');

      expect(
        Array.from(nav.querySelectorAll('a'))
          .map(a => a.getAttribute('href'))
      ).toEqual(enlacesAutenticados);

      expect(
        nav.querySelector('[aria-current="page"]')
          ?.getAttribute('href')
      ).toBe(url);

      expect(fixture.nativeElement.textContent)
        .toContain('Cerrar sesión');
    }
  });

  it('muestra el enlace de auditoría para administradores', async () => {
    token = 'sesion-de-prueba';
    administrador = true;

    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    await router.navigateByUrl('/catalogo');
    await fixture.whenStable();
    fixture.detectChanges();

    const nav: HTMLElement =
      fixture.nativeElement.querySelector('nav');

    expect(
      nav.querySelector('a[href="/auditoria"]')
    ).not.toBeNull();
  });

  it('cierra la cuenta desde Catálogo y conserva la navegación pública', async () => {
    token = 'sesion-de-prueba';

    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);

    fixture.detectChanges();

    await router.navigateByUrl('/catalogo');
    fixture.detectChanges();

    const boton: HTMLButtonElement =
      fixture.nativeElement.querySelector('.cuenta');

    expect(boton.textContent).toContain('Cerrar sesión');

    boton.click();

    await fixture.whenStable();
    fixture.detectChanges();

    expect(solicitudesCierre).toBe(1);
    expect(token).toBeNull();
    expect(router.url).toBe('/login');

    const nav: HTMLElement =
      fixture.nativeElement.querySelector('nav');

    expect(nav).not.toBeNull();

    expect(
      Array.from(nav.querySelectorAll('a'))
        .map(a => a.getAttribute('href'))
    ).toEqual(['/catalogo']);

    expect(fixture.nativeElement.textContent)
      .toContain('Iniciar sesión');
  });

  /** Comprueba que no se repita la solicitud de cierre. */
  it('evita solicitudes duplicadas al cerrar sesion', async () => {
    token = 'sesion-de-prueba';
    cierrePendiente = new Subject<void>();

    const fixture = TestBed.createComponent(AppComponent);

    fixture.detectChanges();

    fixture.componentInstance.cerrarSesion();
    fixture.componentInstance.cerrarSesion();

    expect(solicitudesCierre).toBe(1);
    expect(fixture.componentInstance.cerrandoSesion).toBe(true);

    cierrePendiente.complete();

    await fixture.whenStable();

    expect(token).toBeNull();
    expect(fixture.componentInstance.cerrandoSesion).toBe(false);
  });

  /** Comprueba el cierre local cuando falla el servidor. */
  it('cierra la sesion local cuando falla el servidor', async () => {
    token = 'sesion-de-prueba';
    cierrePendiente = new Subject<void>();

    const alertaOriginal = window.alert;
    let aviso = '';

    window.alert = mensaje => {
      aviso = String(mensaje);
    };

    try {
      const fixture = TestBed.createComponent(AppComponent);
      const router = TestBed.inject(Router);

      fixture.detectChanges();
      fixture.componentInstance.cerrarSesion();

      cierrePendiente.error(
        new Error('Servidor no disponible')
      );

      await fixture.whenStable();

      expect(solicitudesCierre).toBe(1);
      expect(token).toBeNull();
      expect(aviso).toContain('No se pudo confirmar');
      expect(router.url).toBe('/login');
      expect(fixture.componentInstance.cerrandoSesion).toBe(false);

    } finally {
      window.alert = alertaOriginal;
    }
  });
});