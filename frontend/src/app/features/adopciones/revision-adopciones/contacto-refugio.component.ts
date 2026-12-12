import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';
import { HeaderComponent } from '../../../shared/components/header/header.component';
import { CatalogoService } from '../catalogo/catalogoservice/CatalogoService';
import { MascotaData } from '../catalogo/catalogointerface/CatalogoData';
import { SolicitudAdopcionService } from '../solicitud-adopcion/solicitud-adopcion-service/SolicitudAdopcionService';
import { SolicitudAdopcionData } from '../solicitud-adopcion/solicitud-adopcion-interface/SolicitudAdopcionData';
import { EventoAdopcion, RevisionAdopcionService } from './revision-adopcion.service';
import { HistorialAdopcionComponent } from './historial-adopcion.component';

/** Conecta al adoptante con la solicitud y las respuestas comunicables del refugio. */
@Component({
  standalone: true, selector: 'app-contacto-refugio',
  imports: [RouterLink, HeaderComponent, HistorialAdopcionComponent],
  templateUrl: './contacto-refugio.component.html', styleUrl: './revision-adopciones.component.css'
})
export class ContactoRefugioComponent {
  private readonly catalogo = inject(CatalogoService);
  private readonly propias = inject(SolicitudAdopcionService);
  private readonly revision = inject(RevisionAdopcionService);
  private readonly mascotaId = inject(ActivatedRoute).snapshot.paramMap.get('mascotaId') ?? '';
  mascota = signal<MascotaData | null>(null);
  solicitudes = signal<SolicitudAdopcionData[]>([]);
  seleccionada = signal<SolicitudAdopcionData | null>(null);
  historial = signal<EventoAdopcion[]>([]);
  error = signal('');
  cargando = signal(false);

  constructor() { this.cargar(); }

  cargar(): void {
    this.error.set('');
    this.cargando.set(true);
    this.seleccionada.set(null);
    this.historial.set([]);
    forkJoin({
      mascota: this.catalogo.getMascotaById(this.mascotaId).pipe(catchError(() => of(null))),
      solicitudes: this.propias.getAllSolicitudes()
    }).subscribe({
      next: datos => {
        this.mascota.set(datos.mascota);
        this.solicitudes.set(datos.solicitudes.filter(s => s.mascotaId === this.mascotaId));
        this.cargando.set(false);
        const primera = this.solicitudes()[0];
        if (primera) this.verDetalle(primera.solicitudAdopcionId);
      },
      error: () => {
        this.solicitudes.set([]);
        this.cargando.set(false);
        this.error.set('No se pudieron consultar tus solicitudes. Comprobá tu sesión e intentá de nuevo.');
      }
    });
  }

  verDetalle(id: string): void {
    this.error.set('');
    this.seleccionada.set(null);
    this.historial.set([]);
    this.cargando.set(true);
    forkJoin({ solicitud: this.revision.detalle(id), historial: this.revision.historial(id) }).subscribe({
      next: datos => {
        this.seleccionada.set(datos.solicitud);
        this.historial.set(datos.historial);
        this.cargando.set(false);
      },
      error: () => {
        this.cargando.set(false);
        this.error.set('La solicitud ya no está disponible para tu cuenta.');
      }
    });
  }
}
