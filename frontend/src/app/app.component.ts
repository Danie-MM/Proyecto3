
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  NavigationEnd,
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet
} from '@angular/router';
import { filter, map } from 'rxjs';
import { AuthService } from './features/acceso/auth/services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
<<<<<<< HEAD
    <!-- @if (auth.usuarioEnSesion()) {
      <nav class="navegacion-modulos" aria-label="Secciones de PetMatchCR">
        <a routerLink="/mascotas" routerLinkActive="actual">Mis mascotas</a>
        <a routerLink="/catalogo" routerLinkActive="actual">Adoptar</a>
        <a routerLink="/mi-ubicacion" routerLinkActive="actual">Mi ubicación</a>
        <a routerLink="/comprobar-entorno" routerLinkActive="actual">Comprobar entorno</a>
        <a routerLink="/solicitud-adopcion" routerLinkActive="actual">Solicitudes de adopción</a>

      </nav>
    } -->
    <router-outlet />`,
=======
    @if (mostrarNavegacion()) {
      <header class="cabecera">
        <div class="barra">
          <a class="marca" routerLink="/catalogo">
            <span class="huella" aria-hidden="true"></span>PetMatchCR
          </a>

          <nav aria-label="Secciones de PetMatchCR">

            @if (auth.usuarioEnSesion()) {
              <a routerLink="/mascotas"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Mis mascotas
              </a>

              <a routerLink="/organizaciones"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Mis organizaciones
              </a>
            }

            <a routerLink="/catalogo"
               routerLinkActive="actual"
               ariaCurrentWhenActive="page">
              Catálogo
            </a>

            @if (auth.usuarioEnSesion()) {
              <a routerLink="/mi-ubicacion"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Mi ubicación
              </a>

              <a routerLink="/publicar-extravio"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Publicar extravío
              </a>

              <a routerLink="/reportes-extravio"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Reportes de extravío
              </a>

              <a routerLink="/comprobar-entorno"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Entorno
              </a>
            }

            @if (auth.obtenerToken() && auth.hasRole('ADMINISTRADOR')) {
              <a routerLink="/auditoria"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Auditoría
              </a>
            }

            @if (auth.usuarioEnSesion()) {
              <a routerLink="/solicitudes-refugio"
                 routerLinkActive="actual"
                 ariaCurrentWhenActive="page">
                Solicitudes de refugio
              </a>
            }

          </nav>

          @if (auth.obtenerToken()) {
            <button class="cuenta"
                    type="button"
                    [disabled]="cerrandoSesion"
                    (click)="cerrarSesion()">
              Cerrar sesión
            </button>
          } @else {
            <a class="cuenta"
               routerLink="/login"
               [queryParams]="{
                 returnUrl: router.url.startsWith('/login')
                   || router.url.startsWith('/registro')
                   ? '/catalogo'
                   : router.url
               }">
              Iniciar sesión
            </a>
          }
        </div>
      </header>
    }

    <router-outlet />
  `,
>>>>>>> origin/main
  styles: [`
    .cabecera {
      color: #233c4b;
      background: white;
      border-bottom: 1px solid #ccd9e1;
    }

    .barra {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      width: min(1140px, calc(100% - 3rem));
      min-height: 4.25rem;
      margin: auto;
    }

    .marca {
      display: inline-flex;
      align-items: center;
      gap: .55rem;
      color: #19445c;
      font-size: clamp(1.35rem, 3vw, 1.7rem);
      font-weight: 800;
      letter-spacing: -.05em;
      text-decoration: none;
    }

    .huella {
      width: 1.8rem;
      height: 1.8rem;
      background: #245b78;
      mask: url('/assets/icons/pets-svgrepo-com.svg')
        center / contain no-repeat;
    }

    nav {
      display: flex;
      align-self: stretch;
      align-items: stretch;
      flex-wrap: wrap;
      gap: .25rem 1.2rem;
    }

    nav a {
      display: inline-flex;
      align-items: center;
      color: #233c4b;
      text-decoration: none;
      font-size: .95rem;
      font-weight: 600;
      border-bottom: 3px solid transparent;
    }

    nav a:hover,
    nav a.actual {
      color: #245b78;
      border-bottom-color: #245b78;
    }

    .cuenta {
      display: inline-flex;
      align-items: center;
      padding: .35rem .8rem;
      border: 0;
      border-radius: .6rem;
      color: #643626;
      background: #f9ded5;
      font: inherit;
      font-size: .9rem;
      font-weight: 650;
      text-decoration: none;
    }

    .cuenta:hover {
      background: #e29782;
    }

    :is(a, button):focus-visible {
      outline: 3px solid #245b78;
      outline-offset: 2px;
    }

    @media (max-width: 720px) {
      .barra {
        flex-wrap: wrap;
        gap: .3rem 1rem;
        width: calc(100% - 1.7rem);
        padding-top: .6rem;
      }

      nav {
        order: 1;
        flex-basis: 100%;
        gap: .25rem 1rem;
        min-height: 2.5rem;
      }
    }
  `]
})
/**
 * @author Daniela Morales
 * @version 1.0
 * @description Componente principal de navegación y cierre de sesión.
 */
export class AppComponent {
  readonly auth = inject(AuthService);
  cerrandoSesion = false;
  protected readonly router = inject(Router);

  // Muestra la navegación en las vistas de trabajo del sistema.
  readonly mostrarNavegacion = toSignal(
    this.router.events.pipe(
      filter(
        (evento): evento is NavigationEnd =>
          evento instanceof NavigationEnd
      ),
      map(evento =>
        /^\/(login|registro|mascotas|organizaciones|catalogo|mi-ubicacion|publicar-extravio|reportes-extravio|comprobar-entorno|auditoria|solicitudes-refugio)(?:$|[/?#;])/
          .test(evento.urlAfterRedirects)
      )
    ),
    { initialValue: false }
  );

  /**
   * Cierra la sesión y redirige al usuario al inicio de sesión.
   */
  cerrarSesion(): void {
    if (this.cerrandoSesion) return;

    this.cerrandoSesion = true;

    this.auth.cerrarSesionEnServidor().subscribe({
      complete: () => this.finalizarCierreSesion(),
      error: () => {
        alert('No se pudo confirmar el cierre de sesión en el servidor.');
        this.finalizarCierreSesion();
      }
    });
  }

  /** Finaliza el cierre de sesión local. */
  private finalizarCierreSesion(): void {
    this.auth.cerrarSesion();
    this.cerrandoSesion = false;
    void this.router.navigateByUrl('/login', { replaceUrl: true });
  }
}
