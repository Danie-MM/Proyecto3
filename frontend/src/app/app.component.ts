import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { PERFILES_SESION, SesionLocalService } from './features/acceso/sesion-local.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  template: `
    <header class="encabezado-app">
      <div class="barra-app">
        <div class="marca-nav">
          <a routerLink="/campanias" class="logo">PetMatch<span>CR</span></a>
          <nav aria-label="Navegación principal">
            <a routerLink="/campanias" routerLinkActive="activo">Campañas (E-01)</a>
            <a routerLink="/aportes/nuevo" routerLinkActive="activo">Donar (E-02)</a>
            <a routerLink="/aportes" [routerLinkActiveOptions]="{ exact: true }" routerLinkActive="activo">Historial (E-03)</a>
            <a routerLink="/comprobar-entorno" routerLinkActive="activo">Entorno</a>
          </nav>
        </div>

        <div class="selector-sesion">
          <label for="actor-select">Sesión simulada:</label>
          <select
            id="actor-select"
            [ngModel]="sesion.actorHeader()"
            (ngModelChange)="sesion.cambiarActor($event)">
            @for (perfil of perfiles; track perfil.etiqueta) {
              <option [value]="perfil.valorHeader">{{ perfil.etiqueta }}</option>
            }
          </select>
        </div>
      </div>
    </header>

    <router-outlet />
  `,
  styles: [`
    .encabezado-app {
      border-bottom: 1px solid #d8e0d7;
      background: #ffffff;
    }
    .barra-app {
      width: min(940px, calc(100% - 40px));
      min-height: 70px;
      margin: auto;
      padding: 10px 0;
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 14px;
    }
    .marca-nav {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 20px;
    }
    .logo {
      font-size: 23px;
      font-weight: 800;
      letter-spacing: -0.8px;
      color: #233830;
      text-decoration: none;
    }
    .logo span {
      color: #247054;
    }
    nav {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
    nav a {
      padding: 6px 11px;
      border-radius: 7px;
      font-size: 14px;
      font-weight: 600;
      color: #39694d;
      text-decoration: none;
    }
    nav a:hover {
      background: #eff5ef;
    }
    nav a.activo {
      background: #236447;
      color: #ffffff;
    }
    .selector-sesion {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .selector-sesion label {
      font-size: 13px;
      font-weight: 650;
      color: #526659;
    }
    .selector-sesion select {
      padding: 6px 10px;
      min-height: 36px;
      border: 1px solid #acbcae;
      border-radius: 7px;
      background: #fcfdfb;
      color: #233830;
      font: inherit;
      font-size: 13px;
    }
  `]
})
export class AppComponent {
  readonly sesion = inject(SesionLocalService);
  readonly perfiles = PERFILES_SESION;
}