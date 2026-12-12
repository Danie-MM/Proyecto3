import { auditoriaGuard } from './features/acceso/auditoria/auditoria.guard';

import { Routes } from '@angular/router';

import { Login } from './features/acceso/auth/login/login';
import { Registro } from './features/acceso/auth/registro/registro';
import { authGuard } from './features/acceso/auth/guards/auth.guard';
import { loggedInGuard } from './features/acceso/auth/guards/logged-in.guard';
import { ComprobarEntornoComponent } from './features/entorno/comprobar-entorno.component';
import { entradaMascotasGuard, entradaModulosGuard } from './features/mascotas/entrada-mascotas.guard';
import { CatalogoComponent } from './features/adopciones/catalogo/catalogo/catalogo.component';
import { SolicitudAdopcionComponent } from './features/adopciones/solicitud-adopcion/solicitud-adopcion/solicitud-adopcion.component';
import { DetalleCatalogoComponent } from './features/adopciones/detalle-catalogo/detalle-catalogo.component';

export const routes: Routes = [
  {
    path: 'revision-adopciones', canActivate: [authGuard],
    loadComponent: () => import('./features/adopciones/revision-adopciones/revision-adopciones.component')
      .then(m => m.RevisionAdopcionesComponent)
  },
  {
    path: 'organizaciones/:organizacionId/solicitudes-adopcion', canActivate: [authGuard],
    loadComponent: () => import('./features/adopciones/revision-adopciones/revision-adopciones.component')
      .then(m => m.RevisionAdopcionesComponent)
  },
  {
    path: 'contactar-refugio/:mascotaId', canActivate: [authGuard],
    loadComponent: () => import('./features/adopciones/revision-adopciones/contacto-refugio.component')
      .then(m => m.ContactoRefugioComponent)
  },
  { path: 'solicitudes-refugio', canActivate: [authGuard], loadComponent: () => import('./features/acceso/solicitudes-refugio/solicitudes-refugio.component').then(m => m.SolicitudesRefugioComponent) },

  {
    path: 'login',
    component: Login,
    canActivate: [loggedInGuard]
  },
  {
    path: 'registro',
    component: Registro,
    canActivate: [loggedInGuard]
  },
  {
    path: 'comprobar-entorno',
    component: ComprobarEntornoComponent,
    canActivate: [entradaModulosGuard]
  },
  {
    path: 'catalogo',
    canActivate: [authGuard],
    children: [
      {
        path: '', title: 'Catálogo de mascotas | PetMatchCR',
        pathMatch: 'full',
        component: CatalogoComponent,
      },
      {
        path: ':id', title: 'Detalles de mascotas | PetMatchCR',
        component: DetalleCatalogoComponent
      }
    ]
  },
  {
    path:'solicitud-adopcion',
    component: SolicitudAdopcionComponent,
    canActivate: [authGuard]
  },
  {
    path: 'mascotas',
    canActivate: [entradaMascotasGuard],
    loadComponent: () => import('./features/mascotas/mascotas-layout.component')
      .then(modulo => modulo.MascotasLayoutComponent),
    children: [
      {
        path: '', pathMatch: 'full', title: 'Mis mascotas | PetMatchCR',
        loadComponent: () => import('./features/mascotas/mascotas-lista.component')
          .then(modulo => modulo.MascotasListaComponent)
      },
      {
        path: 'nueva', title: 'Registrar mascota | PetMatchCR',
        loadComponent: () => import('./features/mascotas/mascota-formulario.component')
          .then(modulo => modulo.MascotaFormularioComponent)
      },
      {
        path: ':id/editar', data: { editar: true }, title: 'Editar mascota | PetMatchCR',
        loadComponent: () => import('./features/mascotas/mascota-formulario.component')
          .then(modulo => modulo.MascotaFormularioComponent)
      },
      {
        path: ':id', title: 'Perfil de mascota | PetMatchCR',
        loadComponent: () => import('./features/mascotas/mascota-detalle.component')
          .then(modulo => modulo.MascotaDetalleComponent)
      }
    ]
  },

  // C-01: Preferencias de ubicación
  {
    path: 'mi-ubicacion',
    title: 'Mi ubicación | PetMatchCR',
    canActivate: [entradaModulosGuard],
    loadComponent: () => import('./features/extravios/preferencias-ubicacion/preferencias-ubicacion.component')
      .then(modulo => modulo.PreferenciasUbicacionComponent)
  },

  // C-02: Publicación de reportes de extravío
  {
    path: 'publicar-extravio',
    title: 'Publicar extravío | PetMatchCR',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/extravios/publicar-extravio/publicar-extravio.component')
        .then(modulo => modulo.PublicarExtravioComponent)
  },

  // C-03: Listado de reportes activos
  {
    path: 'reportes-extravio',
    pathMatch: 'full',
    title: 'Reportes de extravío | PetMatchCR',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/extravios/reportes-extravio/reportes-extravio.component')
        .then(modulo => modulo.ReportesExtravioComponent)
  },

  // C-03: Edición de un reporte
  {
    path: 'reportes-extravio/:id/editar',
    title: 'Editar reporte de extravío | PetMatchCR',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/extravios/editar-extravio/editar-extravio.component')
        .then(modulo => modulo.EditarExtravioComponent)
  },

  // C-03: Consulta del detalle de un reporte
  {
    path: 'reportes-extravio/:id',
    title: 'Detalle del extravío | PetMatchCR',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/extravios/detalle-extravio/detalle-extravio.component')
        .then(modulo => modulo.DetalleExtravioComponent)
  },

  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'login'
  },
  {
    path: 'organizaciones',
    title: 'Mis organizaciones | PetMatchCR',
    canActivate: [authGuard],
    loadComponent: () => import('./features/acceso/organizaciones/lista/organizaciones')
      .then(modulo => modulo.Organizaciones)
  },
  {
    path: 'organizaciones/:id',
    title: 'Miembros | PetMatchCR',
    canActivate: [authGuard],
    loadComponent: () => import('./features/acceso/organizaciones/miembros/miembros')
      .then(modulo => modulo.Miembros)
  },
  { path: 'auditoria', canActivate: [auditoriaGuard], loadComponent: () => import('./features/acceso/auditoria/auditoria.component').then(m => m.AuditoriaComponent) },
  {
    path: '**',
    redirectTo: 'login'
  }
];
