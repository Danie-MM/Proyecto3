import { of, Subject } from 'rxjs';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AppComponent } from './app.component';
import { AuthService } from './features/acceso/auth/services/auth.service';

@Component({ standalone: true, template: '<p>Pantalla de prueba</p>' })
class VistaPrueba {}

describe('Menú común de módulos', () => {
  let token: string | null;
  let solicitudesCierre: number;
  let cierrePendiente: Subject<void> | null;
  const rutas = ['login', 'registro', 'mascotas', 'catalogo', 'mi-ubicacion', 'comprobar-entorno'];
  beforeEach(() => {
    token = null;
    solicitudesCierre = 0;
    cierrePendiente = null;
    TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideRouter(rutas.map(path => ({ path, component: VistaPrueba }))),
        { provide: AuthService, useValue: { obtenerToken: () => token,
          usuarioEnSesion: () => null,
          hasRole: () => false,
          cerrarSesionEnServidor: () => {
            solicitudesCierre++;
            return cierrePendiente ?? of(undefined);
          },
          cerrarSesion: () => token = null } },
      ],
    });
  });

  it('mantiene los cuatro enlaces al pasar por los módulos con cookie de demostración', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);
    fixture.detectChanges();
    for (const url of ['/mascotas', '/catalogo', '/mi-ubicacion', '/comprobar-entorno']) {
      await router.navigateByUrl(url);
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();
      const nav: HTMLElement = fixture.nativeElement.querySelector('nav');
      expect(Array.from(nav.querySelectorAll('a')).map(a => a.getAttribute('href'))).toEqual(
        ['/mascotas','/catalogo','/mi-ubicacion','/comprobar-entorno']);
      expect(nav.querySelector('[aria-current="page"]')?.getAttribute('href')).toBe(url);
      expect(fixture.nativeElement.textContent).toContain('Ingresar con Google');
      expect(fixture.nativeElement.querySelector('.cuenta').getAttribute('href')).toContain(
        'returnUrl=' + encodeURIComponent(url));
    }
  });

  it('cierra la cuenta desde Catálogo y oculta la navegación en el ingreso', async () => {
    token = 'sesion-de-prueba';
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);
    fixture.detectChanges();
    await router.navigateByUrl('/catalogo');
    fixture.detectChanges();
    const boton: HTMLButtonElement = fixture.nativeElement.querySelector('.cuenta');
    expect(boton.textContent).toContain('Cerrar sesión');
    boton.click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(solicitudesCierre).toBe(1);
    expect(token).toBeNull();
    expect(router.url).toBe('/login');
    expect(fixture.nativeElement.querySelector('nav')).toBeNull();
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
    window.alert = mensaje => { aviso = String(mensaje); };
    try {
      const fixture = TestBed.createComponent(AppComponent);
      const router = TestBed.inject(Router);
      fixture.detectChanges();
      fixture.componentInstance.cerrarSesion();
      cierrePendiente.error(new Error('Servidor no disponible'));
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
