import {
  Component,
  OnInit,
  OnDestroy,
  inject
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';

import {
  Subject,
  Subscription,
  takeUntil,
  finalize,
  TimeoutError
} from 'rxjs';

import {
  ReporteExtravioService
} from '../publicar-extravio/reporte-extravio.service';

import {
  ReporteExtravioResumen,
  EstadoReporteExtravio
} from '../publicar-extravio/reporte-extravio.model';

/** Vistas disponibles en el listado de reportes. */
type VistaReportes = 'ACTIVOS' | 'MIS_CERRADOS';

/**
 * Presenta los reportes de extravío activos
 * y el historial privado del usuario autenticado.
 */
@Component({
  selector: 'app-reportes-extravio',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink
  ],
  providers: [
    ReporteExtravioService
  ],
  templateUrl: './reportes-extravio.component.html',
  styleUrl: './reportes-extravio.component.css'
})
export class ReportesExtravioComponent
  implements OnInit, OnDestroy {

  private readonly reporteService =
    inject(ReporteExtravioService);

  private readonly destruir$ = new Subject<void>();

  private consultaReportes?: Subscription;

  private componenteDestruido = false;

  // ======================================================
  // Estado del listado
  // ======================================================

  reportes: ReporteExtravioResumen[] = [];

  cargando = false;

  mensajeError = '';

  // ======================================================
  // C-06: Selección de vista
  // ======================================================

  vistaActual: VistaReportes = 'ACTIVOS';

  /** Carga los reportes activos al ingresar al componente. */
  ngOnInit(): void {

    this.cargarReportes();

  }

  /**
   * Indica si se está consultando el listado
   * general de reportes activos.
   */
  get mostrandoActivos(): boolean {

    return this.vistaActual === 'ACTIVOS';

  }

  /**
   * Indica si se está consultando el historial
   * privado del usuario autenticado.
   */
  get mostrandoCerrados(): boolean {

    return this.vistaActual === 'MIS_CERRADOS';

  }

  /**
   * Devuelve el título correspondiente
   * a la vista seleccionada.
   */
  get tituloListado(): string {

    return this.mostrandoActivos
      ? 'Reportes activos'
      : 'Mis reportes cerrados';

  }

  /**
   * Devuelve la cantidad de reportes
   * de la vista actualmente seleccionada.
   */
  get cantidadReportes(): number {

    return this.reportes.length;

  }

  /**
   * Cambia entre los reportes activos
   * y el historial privado del usuario.
   */
  cambiarVista(vista: VistaReportes): void {

    if (
      this.componenteDestruido ||
      this.vistaActual === vista
    ) {
      return;
    }

    // Cancela cualquier consulta anterior.
    this.consultaReportes?.unsubscribe();

    // Evita conservar información de la vista anterior.
    this.reportes = [];

    this.mensajeError = '';

    this.vistaActual = vista;

    this.cargarReportes();

  }

  /**
   * Consulta nuevamente el listado correspondiente
   * a la vista seleccionada.
   */
  cargarReportes(): void {

    if (
      this.cargando ||
      this.componenteDestruido
    ) {
      return;
    }

    this.cargando = true;

    this.mensajeError = '';

    this.reportes = [];

    const vistaConsultada = this.vistaActual;

    // Selecciona el endpoint correspondiente.
    const consulta$ =
      vistaConsultada === 'ACTIVOS'
        ? this.reporteService.listarActivos()
        : this.reporteService.listarMisCerrados();

    this.consultaReportes = consulta$
      .pipe(
        takeUntil(this.destruir$),
        finalize(() => {

          this.cargando = false;

        })
      )
      .subscribe({

        next: (reportes) => {

          // Evita mostrar resultados de una vista anterior.
          if (
            this.vistaActual !== vistaConsultada ||
            this.componenteDestruido
          ) {
            return;
          }

          this.reportes = reportes;

        },

        error: (error: unknown) => {

          if (
            this.vistaActual !== vistaConsultada ||
            this.componenteDestruido
          ) {
            return;
          }

          this.mensajeError =
            this.obtenerMensajeError(error);

        }

      });

  }

  // ======================================================
  // C-06: Presentación de estados
  // ======================================================

  /**
   * Devuelve una descripción legible
   * del estado del reporte.
   */
  obtenerEstado(
    estado: EstadoReporteExtravio
  ): string {

    switch (estado) {

      case 'ACTIVO':
        return 'Activo';

      case 'ENCONTRADA':
        return 'Mascota encontrada';

      case 'CANCELADO':
        return 'Cancelado';

      default:
        return 'Estado desconocido';

    }

  }

  /**
   * Devuelve un símbolo visual complementario
   * al texto del estado.
   */
  obtenerIconoEstado(
    estado: EstadoReporteExtravio
  ): string {

    switch (estado) {

      case 'ACTIVO':
        return '●';

      case 'ENCONTRADA':
        return '✓';

      case 'CANCELADO':
        return '✕';

      default:
        return '?';

    }

  }

  // ======================================================
  // Manejo de errores
  // ======================================================

  /**
   * Obtiene un mensaje comprensible
   * ante un error de consulta.
   */
  private obtenerMensajeError(
    error: unknown
  ): string {

    if (error instanceof TimeoutError) {

      return 'La consulta está tardando demasiado. ' +
        'Intentá nuevamente.';

    }

    if (error instanceof HttpErrorResponse) {

      switch (error.status) {

        case 0:

          return 'No fue posible establecer comunicación ' +
            'con el servidor.';

        case 401:

          return 'Tu sesión ha expirado. ' +
            'Iniciá sesión nuevamente.';

        case 403:

          return this.mostrandoActivos
            ? 'No tenés permisos para consultar los reportes.'
            : 'No tenés permisos para consultar este historial.';

        default:

          return this.mostrandoActivos
            ? 'No fue posible cargar los reportes de extravío. ' +
              'Intentá nuevamente.'
            : 'No fue posible cargar tu historial de reportes. ' +
              'Intentá nuevamente.';

      }

    }

    return 'Ocurrió un error inesperado al consultar los reportes.';

  }

  /**
   * Libera las suscripciones y elimina los datos
   * del listado al abandonar el componente.
   */
  ngOnDestroy(): void {

    this.componenteDestruido = true;

    this.destruir$.next();

    this.destruir$.complete();

    this.consultaReportes?.unsubscribe();

    this.reportes = [];

    this.mensajeError = '';

  }

}