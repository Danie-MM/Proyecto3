import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, Observable } from 'rxjs';
import { SolicitudAdopcionData } from '../solicitud-adopcion/solicitud-adopcion-interface/SolicitudAdopcionData';
import { HeaderComponent } from '../../../shared/components/header/header.component';
import { HistorialAdopcionComponent } from './historial-adopcion.component';
import { EventoAdopcion, OrganizacionRevision, RevisionAdopcionService } from './revision-adopcion.service';

/** Panel del representante; el servidor autoriza cada consulta y transición. */
@Component({
  standalone: true, selector: 'app-revision-adopciones',
  imports: [FormsModule, RouterLink, HeaderComponent, HistorialAdopcionComponent],
  templateUrl: './revision-adopciones.component.html', styleUrl: './revision-adopciones.component.css'
})
export class RevisionAdopcionesComponent {
  private readonly servicio = inject(RevisionAdopcionService);
  private readonly ruta = inject(ActivatedRoute);
  organizaciones = signal<OrganizacionRevision[]>([]);
  solicitudes = signal<SolicitudAdopcionData[]>([]);
  seleccionada = signal<SolicitudAdopcionData | null>(null);
  historial = signal<EventoAdopcion[]>([]);
  cargando = signal(false);
  guardando = signal(false);
  conflicto = signal(false);
  error = signal('');
  mensaje = signal('');
  organizacionId = '';
  motivo = '';

  constructor() {
    this.cargando.set(true);
    this.servicio.contexto().subscribe({
      next: contexto => {
        this.organizaciones.set(contexto.organizaciones);
        const id = this.ruta.snapshot.paramMap.get('organizacionId');
        this.organizacionId = id ?? contexto.organizaciones[0]?.id ?? '';
        if (this.organizacionId) this.cargar();
        else this.cargando.set(false);
      },
      error: () => this.falloAcceso('No se pudieron consultar tus organizaciones.')
    });
  }

  cargar(): void {
    this.seleccionada.set(null);
    this.historial.set([]);
    this.solicitudes.set([]);
    this.error.set('');
    this.conflicto.set(false);
    this.cargando.set(true);
    this.servicio.listar(this.organizacionId).subscribe({
      next: datos => { this.solicitudes.set(datos); this.cargando.set(false); },
      error: () => this.falloAcceso('No tenés acceso vigente a las solicitudes de esta organización.')
    });
  }

  verDetalle(id: string): void {
    this.error.set('');
    this.cargando.set(true);
    this.seleccionada.set(null);
    this.historial.set([]);
    forkJoin({ solicitud: this.servicio.detalle(id), historial: this.servicio.historial(id) }).subscribe({
      next: datos => {
        this.seleccionada.set(datos.solicitud);
        this.historial.set(datos.historial);
        this.conflicto.set(false);
        this.motivo = '';
        this.cargando.set(false);
      },
      error: () => this.falloAcceso('La solicitud ya no está disponible para tu cuenta. Actualizá el panel.')
    });
  }

  revisar(): void {
    const solicitud = this.seleccionada();
    if (!solicitud || this.guardando() || this.conflicto()) return;
    this.enviar(this.servicio.revisar(solicitud.solicitudAdopcionId, solicitud.version));
  }

  decidir(estado: 'APROBADA' | 'RECHAZADA'): void {
    const solicitud = this.seleccionada();
    if (!solicitud || this.guardando() || this.conflicto()) return;
    if ((estado === 'RECHAZADA' && !this.motivo.trim()) || this.motivo.trim().length > 1000) {
      this.error.set('El rechazo requiere un motivo comunicable de hasta 1000 caracteres.');
      return;
    }
    this.enviar(this.servicio.decidir(solicitud.solicitudAdopcionId,
      solicitud.version, estado, this.motivo.trim()));
  }

  private enviar(peticion: Observable<SolicitudAdopcionData>): void {
    this.guardando.set(true);
    this.error.set('');
    this.mensaje.set('');
    peticion.subscribe({
      next: solicitud => {
        this.guardando.set(false);
        this.solicitudes.update(lista => lista.map(actual =>
          actual.solicitudAdopcionId === solicitud.solicitudAdopcionId ? solicitud : actual));
        this.mensaje.set('Cambio guardado. El adoptante puede consultar el historial.');
        this.verDetalle(solicitud.solicitudAdopcionId);
      },
      error: respuesta => {
        this.guardando.set(false);
        if (respuesta.status === 409) {
          this.conflicto.set(true);
          this.error.set('La solicitud o la disponibilidad cambió. Actualizá el detalle antes de continuar.');
        } else if ([401, 403, 404].includes(respuesta.status)) {
          this.falloAcceso('Tu permiso ya no está vigente o la solicitud no está disponible.');
        } else this.error.set(respuesta.error?.mensaje ?? 'No se pudo guardar el cambio. Revisá el motivo.');
      }
    });
  }

  private falloAcceso(mensaje: string): void {
    this.seleccionada.set(null);
    this.historial.set([]);
    this.solicitudes.set([]);
    this.cargando.set(false);
    this.error.set(mensaje);
  }
}
