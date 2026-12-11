import { Routes } from '@angular/router';
import { HistorialAportesComponent } from './features/aportes/historial-aportes.component';
import { RegistrarAporteComponent } from './features/aportes/registrar-aporte.component';
import { CampaniasComponent } from './features/campanias/campanias.component';
import { ComprobarEntornoComponent } from './features/entorno/comprobar-entorno.component';

export const routes: Routes = [
  { path: 'campanias', component: CampaniasComponent },
  { path: 'aportes/nuevo', component: RegistrarAporteComponent },
  { path: 'aportes', component: HistorialAportesComponent },
  { path: 'comprobar-entorno', component: ComprobarEntornoComponent },
  { path: '', pathMatch: 'full', redirectTo: 'campanias' },
  { path: '**', redirectTo: 'campanias' }
];