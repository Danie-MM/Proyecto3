import {
  Component,
  OnInit,
  OnDestroy,
  ElementRef,
  ViewChild,
  inject
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  ActivatedRoute,
  RouterLink
} from '@angular/router';

import { HttpErrorResponse } from '@angular/common/http';

import {
  Subject,
  Subscription,
  takeUntil,
  finalize,
  TimeoutError
} from 'rxjs';

import * as L from 'leaflet';

import {
  ConfirmacionModalComponent
} from '../../../shared/components/confirmacion-modal.component';

import {
  ReporteExtravioService
} from '../publicar-extravio/reporte-extravio.service';

import {
  ReporteExtravioDetalle,
  EstadoReporteExtravio,
  EstadoCierreReporteExtravio,
  CerrarReporteExtravio
} from '../publicar-extravio/reporte-extravio.model';

/**
 * Presenta la información permitida de un reporte de extravío,
 * su ubicación vigente y las operaciones autorizadas de cierre.
 */
@Component({
  selector: 'app-detalle-extravio',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    ConfirmacionModalComponent
  ],
  providers: [
    ReporteExtravioService
  ],
  templateUrl: './detalle-extravio.component.html',
  styleUrl: './detalle-extravio.component.css'
})
export class DetalleExtravioComponent
  implements OnInit, OnDestroy {

  private readonly ruta = inject(ActivatedRoute);

  private readonly reporteService =
    inject(ReporteExtravioService);

  private readonly destruir$ = new Subject<void>();

  private consultaDetalle?: Subscription;

  private solicitudCierre?: Subscription;

  private mapa?: L.Map;

  private temporizadorMapa?: ReturnType<typeof setTimeout>;

  private componenteDestruido = false;

  reporteId = '';

  reporte: ReporteExtravioDetalle | null = null;

  cargando = false;

  mensajeError = '';

  mensajeMapa = '';

  // ======================================================
  // C-06: Estado del formulario de cierre
  // ======================================================

  modalCierreAbierto = false;

  cerrando = false;

  estadoCierre: EstadoCierreReporteExtravio = 'ENCONTRADA';

  motivoCierre = '';

  errorCierre = '';

  mensajeExitoCierre = '';

  conflictoCierre = false;

  cierreIncierto = false;

  readonly maximoMotivoCierre = 500;

  /**
   * Inicializa el mapa cuando su contenedor aparece
   * y libera los recursos cuando desaparece.
   */
  @ViewChild('mapaDetalle')
  set contenedorMapa(
    elemento: ElementRef<HTMLDivElement> | undefined
  ) {

    this.destruirMapa();

    if (!elemento || this.componenteDestruido) {
      return;
    }

    this.temporizadorMapa = setTimeout(() => {

      this.temporizadorMapa = undefined;

      if (!this.componenteDestruido) {
        this.inicializarMapa(elemento.nativeElement);
      }

    }, 0);
  }

  /**
   * Consulta el reporte correspondiente al identificador
   * recibido mediante la ruta.
   */
  ngOnInit(): void {

    this.ruta.paramMap
      .pipe(takeUntil(this.destruir$))
      .subscribe(parametros => {

        const nuevoId = parametros.get('id') ?? '';

        this.consultaDetalle?.unsubscribe();

        this.solicitudCierre?.unsubscribe();

        this.destruirMapa();

        this.reiniciarEstadoCierre();

        this.reporteId = nuevoId;

        this.reporte = null;

        this.mensajeError = '';

        this.mensajeMapa = '';

        if (!this.reporteId) {

          this.mensajeError =
            'No se proporcionó un identificador de reporte.';

          return;
        }

        this.cargarDetalle();

      });
  }

  /**
   * Consulta la información vigente del reporte.
   */
  cargarDetalle(): void {

    if (
      this.cargando ||
      this.cerrando ||
      !this.reporteId ||
      this.componenteDestruido
    ) {
      return;
    }

    this.destruirMapa();

    this.reiniciarEstadoCierre();

    this.cargando = true;

    this.mensajeError = '';

    this.mensajeMapa = '';

    this.reporte = null;

    this.consultaDetalle = this.reporteService
      .consultarDetalle(this.reporteId)
      .pipe(
        takeUntil(this.destruir$),
        finalize(() => {
          this.cargando = false;
        })
      )
      .subscribe({

        next: (reporte) => {

          this.reporte = reporte;

        },

        error: (error: unknown) => {

          this.mensajeError =
            this.obtenerMensajeError(error);

        }

      });
  }

  /**
   * Indica si el reporte vigente puede ser editado
   * por el usuario autenticado.
   */
  get puedeEditar(): boolean {

    return (
      this.reporte?.estado === 'ACTIVO' &&
      this.reporte.puedeEditar === true &&
      !this.cerrando &&
      !this.conflictoCierre &&
      !this.cierreIncierto
    );
  }

  /**
   * Indica si corresponde mostrar la ubicación
   * y los datos de contacto autorizados.
   */
  get mostrarInformacionActiva(): boolean {

    return this.reporte?.estado === 'ACTIVO';
  }

  // ======================================================
  // C-06: Permisos y validaciones del cierre
  // ======================================================

  /**
   * Determina si el usuario puede solicitar el cierre.
   */
  get puedeCerrar(): boolean {

    return (
      this.puedeEditar &&
      !this.cargando &&
      !this.cerrando &&
      !this.conflictoCierre &&
      !this.cierreIncierto
    );
  }

  /**
   * El motivo es obligatorio únicamente al cancelar.
   */
  get requiereMotivoCierre(): boolean {

    return this.estadoCierre === 'CANCELADO';
  }

  /**
   * Cantidad de caracteres ingresados en el motivo.
   */
  get caracteresMotivoCierre(): number {

    return this.motivoCierre.length;
  }

  /**
   * Indica si los datos permiten confirmar el cierre.
   */
  get formularioCierreValido(): boolean {

    const motivo = this.motivoCierre.trim();

    const estadoValido =
      this.estadoCierre === 'ENCONTRADA' ||
      this.estadoCierre === 'CANCELADO';

    return (
      estadoValido &&
      this.motivoCierre.length <= this.maximoMotivoCierre &&
      (!this.requiereMotivoCierre || motivo.length > 0)
    );
  }

  /**
   * Abre el modal de cierre con sus valores iniciales.
   */
  abrirModalCierre(): void {

    if (!this.puedeCerrar || this.modalCierreAbierto) {
      return;
    }

    this.estadoCierre = 'ENCONTRADA';

    this.motivoCierre = '';

    this.errorCierre = '';

    this.mensajeExitoCierre = '';

    this.modalCierreAbierto = true;
  }

  /**
   * Limpia errores de validación al modificar el formulario.
   */
  alCambiarDatosCierre(): void {

    if (!this.conflictoCierre && !this.cierreIncierto) {

      this.errorCierre = '';

    }
  }

  /**
   * Cancela la confirmación sin modificar el reporte.
   */
  cancelarCierre(): void {

    if (this.cerrando) {
      return;
    }

    this.modalCierreAbierto = false;

    this.estadoCierre = 'ENCONTRADA';

    this.motivoCierre = '';

    if (!this.conflictoCierre && !this.cierreIncierto) {

      this.errorCierre = '';

    }
  }

  /**
   * Valida y envía la solicitud de cierre utilizando
   * la versión vigente del reporte.
   */
  confirmarCierre(): void {

    if (
      !this.reporte ||
      !this.modalCierreAbierto ||
      !this.puedeCerrar ||
      this.cerrando
    ) {
      return;
    }

    this.errorCierre = '';

    if (!this.formularioCierreValido) {

      if (
        this.motivoCierre.length >
        this.maximoMotivoCierre
      ) {

        this.errorCierre =
          'El motivo del cierre no puede superar los 500 caracteres.';

      } else if (
        this.requiereMotivoCierre &&
        !this.motivoCierre.trim()
      ) {

        this.errorCierre =
          'Debés indicar el motivo de la cancelación.';

      } else {

        this.errorCierre =
          'Debés seleccionar un estado de cierre válido.';

      }

      return;
    }

    const version = this.reporte.version;

    if (!Number.isInteger(version) || version < 0) {

      this.errorCierre =
        'No se dispone de una versión válida. ' +
        'Actualizá la información del reporte.';

      this.conflictoCierre = true;

      this.modalCierreAbierto = false;

      return;
    }

    const id = this.reporte.id;

    const motivo = this.motivoCierre.trim();

    const datos: CerrarReporteExtravio = {
      estado: this.estadoCierre,
      motivoCierre: motivo || null,
      version: version
    };

    this.cerrando = true;

    this.solicitudCierre = this.reporteService
      .cerrar(id, datos)
      .pipe(
        takeUntil(this.destruir$),
        finalize(() => {
          this.cerrando = false;
        })
      )
      .subscribe({

        next: (reporteCerrado) => {

          this.destruirMapa();

          this.reporte = reporteCerrado;

          this.modalCierreAbierto = false;

          this.motivoCierre = '';

          this.errorCierre = '';

          this.mensajeMapa = '';

          this.conflictoCierre = false;

          this.cierreIncierto = false;

          this.mensajeExitoCierre =
            reporteCerrado.estado === 'ENCONTRADA'
              ? 'El reporte se cerró correctamente. ' +
                'La mascota fue marcada como encontrada.'
              : 'El reporte de extravío fue cancelado correctamente.';

        },

        error: (error: unknown) => {

          this.gestionarErrorCierre(error);

        }

      });
  }

  /**
   * Gestiona los errores de cierre evitando reintentos
   * automáticos cuando el resultado puede ser incierto.
   */
  private gestionarErrorCierre(
    error: unknown
  ): void {

    if (error instanceof TimeoutError) {

      this.cierreIncierto = true;

      this.modalCierreAbierto = false;

      this.errorCierre =
        'La solicitud está tardando demasiado. ' +
        'Actualizá el reporte para comprobar si fue cerrado ' +
        'antes de intentar nuevamente.';

      return;
    }

    if (error instanceof HttpErrorResponse) {

      switch (error.status) {

        case 400:

          this.errorCierre =
            'Revisá el estado y el motivo del cierre.';

          return;

        case 401:

          this.invalidarDetalle(
            'Tu sesión ha expirado. Iniciá sesión nuevamente.'
          );

          return;

        case 403:

          this.invalidarDetalle(
            'No tenés permisos para cerrar este reporte ' +
            'o no fue posible validar la solicitud. ' +
            'Consultá nuevamente su información.'
          );

          return;

        case 404:

          this.invalidarDetalle(
            'El reporte ya no está disponible ' +
            'o no tenés permisos para cerrarlo.'
          );

          return;

        case 409:

          this.conflictoCierre = true;

          this.modalCierreAbierto = false;

          this.errorCierre =
            'El reporte fue modificado o ya se encuentra cerrado. ' +
            'Actualizá su información antes de continuar.';

          return;

        case 0:

          this.cierreIncierto = true;

          this.modalCierreAbierto = false;

          this.errorCierre =
            'Se perdió la comunicación con el servidor. ' +
            'Actualizá el reporte para verificar el resultado del cierre.';

          return;

        default:

          if (error.status >= 500) {

            this.cierreIncierto = true;

            this.modalCierreAbierto = false;

            this.errorCierre =
              'No fue posible confirmar el resultado del cierre. ' +
              'Actualizá el reporte antes de intentar nuevamente.';

            return;
          }

      }
    }

    this.cierreIncierto = true;

    this.modalCierreAbierto = false;

    this.errorCierre =
      'Ocurrió un error inesperado. ' +
      'Consultá nuevamente el reporte antes de continuar.';
  }

  /**
   * Retira la información del detalle cuando ya no
   * se puede garantizar el acceso autorizado.
   */
  private invalidarDetalle(mensaje: string): void {

    this.modalCierreAbierto = false;

    this.destruirMapa();

    this.reporte = null;

    this.motivoCierre = '';

    this.mensajeMapa = '';

    this.errorCierre = '';

    this.mensajeError = mensaje;
  }

  /**
   * Restablece los datos del formulario al consultar
   * nuevamente el reporte o cambiar de ruta.
   */
  private reiniciarEstadoCierre(): void {

    this.modalCierreAbierto = false;

    this.cerrando = false;

    this.estadoCierre = 'ENCONTRADA';

    this.motivoCierre = '';

    this.errorCierre = '';

    this.mensajeExitoCierre = '';

    this.conflictoCierre = false;

    this.cierreIncierto = false;
  }

  // ======================================================
  // C-03: Visualización del mapa
  // ======================================================

  /**
   * Inicializa un mapa de solo consulta utilizando
   * las coordenadas vigentes del reporte.
   */
  private inicializarMapa(
    contenedor: HTMLDivElement
  ): void {

    if (
      !this.reporte ||
      !this.mostrarInformacionActiva ||
      this.componenteDestruido
    ) {
      return;
    }

    const latitud = this.reporte.latitud;

    const longitud = this.reporte.longitud;

    if (
      !Number.isFinite(latitud) ||
      !Number.isFinite(longitud) ||
      latitud < -90 ||
      latitud > 90 ||
      longitud < -180 ||
      longitud > 180
    ) {

      this.mensajeMapa =
        'No se dispone de coordenadas válidas para mostrar el mapa.';

      return;
    }

    this.mensajeMapa = '';

    try {

      const posicion = L.latLng(
        latitud,
        longitud
      );

      this.mapa = L.map(contenedor, {
        zoomControl: true,
        scrollWheelZoom: false,
        dragging: true,
        doubleClickZoom: true,
        keyboard: true
      });

      this.mapa.setView(posicion, 15);

      const capaMapa = L.tileLayer(
        'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
        {
          maxZoom: 19,
          attribution: '&copy; OpenStreetMap contributors'
        }
      );

      capaMapa.on('tileerror', () => {

        if (!this.componenteDestruido) {

          this.mensajeMapa =
            'No fue posible cargar parte del mapa. ' +
            'Las coordenadas del reporte siguen disponibles.';

        }

      });

      capaMapa.addTo(this.mapa);

      L.circleMarker(posicion, {
        radius: 9,
        color: '#FFFFFF',
        weight: 3,
        fillColor: '#245B78',
        fillOpacity: 1
      })
        .addTo(this.mapa)
        .bindTooltip('Ubicación vigente del extravío');

      this.temporizadorMapa = setTimeout(() => {

        this.temporizadorMapa = undefined;

        this.mapa?.invalidateSize();

      }, 200);

    } catch {

      this.destruirMapa();

      this.mensajeMapa =
        'No fue posible inicializar el mapa. ' +
        'Podés consultar las coordenadas del reporte.';

    }
  }

  /**
   * Libera los recursos del mapa y cancela
   * cualquier inicialización pendiente.
   */
  private destruirMapa(): void {

    if (this.temporizadorMapa !== undefined) {

      clearTimeout(this.temporizadorMapa);

      this.temporizadorMapa = undefined;

    }

    if (this.mapa) {

      this.mapa.remove();

      this.mapa = undefined;

    }
  }

  /**
   * Devuelve una descripción legible del estado del reporte.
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
   * Traduce los errores de consulta en mensajes
   * comprensibles para el usuario.
   */
  private obtenerMensajeError(
    error: unknown
  ): string {

    if (error instanceof TimeoutError) {

      return 'La consulta está tardando demasiado. Intentá nuevamente.';

    }

    if (error instanceof HttpErrorResponse) {

      switch (error.status) {

        case 0:
          return 'No fue posible establecer comunicación con el servidor.';

        case 400:
          return 'El identificador del reporte no es válido.';

        case 401:
          return 'Tu sesión ha expirado. Iniciá sesión nuevamente.';

        case 403:
          return 'No tenés permisos para consultar este reporte.';

        case 404:
          return 'No encontramos el reporte de extravío solicitado.';

        default:
          return 'No fue posible consultar el reporte. Intentá nuevamente.';

      }
    }

    return 'Ocurrió un error inesperado al consultar el reporte.';
  }

  /**
   * Libera las suscripciones, el mapa y los datos
   * del reporte al abandonar el componente.
   */
  ngOnDestroy(): void {

    this.componenteDestruido = true;

    this.destruir$.next();

    this.destruir$.complete();

    this.consultaDetalle?.unsubscribe();

    this.solicitudCierre?.unsubscribe();

    this.destruirMapa();

    this.reiniciarEstadoCierre();

    this.reporte = null;

  }
}