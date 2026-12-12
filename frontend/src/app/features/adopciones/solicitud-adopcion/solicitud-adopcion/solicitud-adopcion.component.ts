import { Component, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { HistorialAdopcionComponent } from '../../revision-adopciones/historial-adopcion.component';
import { EventoAdopcion, RevisionAdopcionService } from '../../revision-adopciones/revision-adopcion.service';
import { SolicitudAdopcionService } from '../solicitud-adopcion-service/SolicitudAdopcionService';
import { CatalogoService } from '../../catalogo/catalogoservice/CatalogoService';
import { RouterLink } from '@angular/router';
import { SolicitudAdopcionData } from '../solicitud-adopcion-interface/SolicitudAdopcionData';
import { MascotaData } from '../../catalogo/catalogointerface/CatalogoData';
import { Location } from '@angular/common';
import { FormsModule, NgForm } from '@angular/forms';
import { HeaderComponent } from '../../../../shared/components/header/header.component';
import { AuthService } from '../../../acceso/auth/services/auth.service';

@Component({
  selector: 'app-solicitud-adopcion',
  standalone: true,
  imports: [FormsModule, HeaderComponent, RouterLink, HistorialAdopcionComponent],
  templateUrl: './solicitud-adopcion.component.html',
  styleUrl: './solicitud-adopcion.component.css'
})
export class SolicitudAdopcionComponent {
  private location = inject(Location);
  private authService = inject(AuthService);
  private solicitudAdopcionService = inject(SolicitudAdopcionService);
  private catalogoService = inject(CatalogoService);
  private revisionService = inject(RevisionAdopcionService);
  historialSolicitud: EventoAdopcion[] = [];

  correoContacto = this.authService.usuarioEnSesion()?.email ?? '';

  mascotaSeleccionada: MascotaData | null = null;
  solicitudesList: SolicitudAdopcionData[] = [];
  solicitudDetalle: SolicitudAdopcionData | null = null;

  datosSolicitud = {
    motivacion: ''
  };

  procesando = false;
  cargandoDetalle = false;

  errorCarga = '';
  errorOperacion = '';
  errorDetalle = '';
  mensajeExito = '';

  constructor() {
    this.recibirMascota();
    this.loadSolicitudes();
  }

  recibirMascota(): void {
    const datos = this.location.getState() as {
      mascota?: MascotaData;
    } | null;
    this.mascotaSeleccionada = datos?.mascota ?? null;
  }

  loadSolicitudes(): void {
    this.errorCarga = '';

    if (this.usarDatosPrueba) {
      this.solicitudesList = [...this.solicitudesPrueba]
      return;
    }

    this.solicitudAdopcionService.getAllSolicitudes().subscribe({
      next: solicitudes => {
        this.solicitudesList = solicitudes;
      },
      error: () => {
        this.solicitudesList = [];
        this.errorCarga = 'No se pudieron cargar tus solicitudes.'
      }
    });
  }

  enviarSolicitud(formulario: NgForm): void {
    const mascota = this.mascotaSeleccionada;
    const motivacion = this.datosSolicitud.motivacion.trim();

    if (!mascota || this.procesando) return;

    this.errorOperacion = '';
    this.mensajeExito = '';

    if (mascota.disponibilidad !== 'DISPONIBLE' ||
      !mascota.organizacion?.id) {
      this.errorOperacion = 'Esta mascota no está disponible para adopción.';
      return;
    }

    if (motivacion.length < 20 || motivacion.length > 1000) {
      this.errorOperacion = 'La motivación debe tener entre 20 y 1000 caracteres.';
      return;
    }

    if (!this.correoContacto) {
      this.errorOperacion = "No se encontró el correo de tu cuenta. Inicia sesión de nuevo.";
      return;
    }

    const datos = {
      mascotaId: mascota.id,
      motivacion,
      tipoContacto: 'CORREO',
      contacto: this.correoContacto,
      autorizarContacto: true
    };

    this.procesando = true;

    this.solicitudAdopcionService.crearSolicitud(datos).subscribe({
      next: solicitud => {
        this.procesando = false;
        this.mensajeExito = `Solicitud registrada. Estado: ${solicitud.estado}.`;
        formulario.resetForm({ motivacion: '' });
        this.loadSolicitudes();
      },
      error: () => {
        this.procesando = false;
        this.errorOperacion = 'No se pudo enviar la solicitud.';
      }
    });
  }

  cancelarSolicitud(id: string, versionEsperada: number): void {
    if (this.procesando) return;

    this.procesando = true;
    this.errorOperacion = '';
    this.mensajeExito = '';

    this.solicitudAdopcionService.cancelarSolicitud(id, versionEsperada).subscribe({
      next: () => {
        this.procesando = false;
        this.cerrarDetalle();
        this.loadSolicitudes();
      },
      error: () => {
        this.procesando = false;
        this.errorOperacion = 'No se pudo cancelar la solicitud. Recarga el listado e inténtalo de nuevo.';
      }
    });
  }

  verDetalle(id: string): void {
    if (this.cargandoDetalle) return;

    this.cargandoDetalle = true;
    this.errorDetalle = '';
    this.solicitudDetalle = null;

    this.historialSolicitud = [];
    forkJoin({
      solicitud: this.solicitudAdopcionService.getSolicitudById(id),
      historial: this.revisionService.historial(id)
    }).subscribe({
      next: solicitud => {
        this.solicitudDetalle = solicitud.solicitud;
        this.historialSolicitud = solicitud.historial;
        this.cargandoDetalle = false;
      },
      error: () => {
        this.cargandoDetalle = false;
        this.errorDetalle = 'No se pudo cargar el detalle de la solicitud.';
      }
    });
  }

  cerrarDetalle(): void {
    this.solicitudDetalle = null;
    this.errorDetalle = '';
  }


  // emailRegex = '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$';
  // phoneRegex = '^(\\+506\\s?)?[0-9]{4}-?[0-9]{4}$';

  // datosSolicitud = {
  //   motivacion: '',
  //   tipoContacto: '',
  //   contacto: ''
  // }

  // tipoContactoPattern(): string {
  //   if (this.datosSolicitud.tipoContacto === 'CORREO') return this.emailRegex;
  //   if (this.datosSolicitud.tipoContacto === 'TELEFONO') return this.phoneRegex;
  //   return '';
  // }

  mascotasDisponibles: MascotaData[] = [];
  cargandoMascotas = false;
  errorMascotas = '';

  autorizarContacto = false;

  usarDatosPrueba = false;

  solicitudesPrueba: SolicitudAdopcionData[] = [
    {
      solicitudAdopcionId: '44444444-4444-4444-8444-444444444444',
      mascotaId: '11111111-1111-4111-8111-111111111111',
      motivacion: 'Quiero darle un hogar a Luna.',
      tipoContacto: 'CORREO',
      contacto: 'ejemplo@correo.com',
      contactoAutorizadoEn: null,
      motivoUltimaDecision: null,
      estado: "PENDIENTE",
      version: 2
    }
  ];

  async cargarMascotas(): Promise<void> {
    this.cargandoMascotas = true;
    this.errorMascotas = '';

    try {
      const mascotas = await this.catalogoService.getAllMascotas();

      this.mascotasDisponibles = mascotas.filter(mascota =>
        mascota.disponibilidad === 'DISPONIBLE' &&
        Boolean(mascota.organizacion?.id)
      );

      const id = this.mascotaSeleccionada?.id;

      this.mascotaSeleccionada = this.mascotasDisponibles.find(
        mascota => mascota.id === id
      ) ?? null;
    } catch {
      this.mascotasDisponibles = [];
      this.mascotaSeleccionada = null;
      this.errorMascotas = 'No se pudieron cargar las mascotas.';
    } finally {
      this.cargandoMascotas = false;
    }
  }
}
