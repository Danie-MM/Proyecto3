import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
    ORGANIZACIONES_LOCALES,
    ORG_ACTIVA_ID,
    SesionLocalService
} from '../acceso/sesion-local.service';
import {
    AporteDetalleRespuesta,
    AporteResumenRespuesta,
    AportesApiService,
    FiltrosAportes
} from './aportes-api.service';

@Component({
    selector: 'app-historial-aportes',
    standalone: true,
    imports: [FormsModule, RouterLink],
    templateUrl: './historial-aportes.component.html',
    styleUrl: './historial-aportes.component.css'
})
export class HistorialAportesComponent implements OnInit {

    private readonly aportesApi = inject(AportesApiService);
    readonly sesion = inject(SesionLocalService);

    readonly organizaciones = ORGANIZACIONES_LOCALES;

    // Vista y filtros
    vista: 'PROPIOS' | 'RECIBIDOS' = 'PROPIOS';
    filtroOrganizacionId = '';
    filtroCampaniaId = '';
    filtroEstado = '';
    filtroDesde = '';
    filtroHasta = '';
    filtroModo = '';
    pagina = 0;
    limite = 20;
    totalElementos = 0;

    aportes: AporteResumenRespuesta[] = [];
    cargandoLista = false;
    errorLista = '';

    // Consulta directa y detalle privado
    aporteIdConsulta = '';
    cargandoDetalle = false;
    errorDetalle = '';
    aporteDetalle: AporteDetalleRespuesta | null = null;

    ngOnInit(): void {
        this.consultarAportes(true);
    }

    cambiarVista(nuevaVista: 'PROPIOS' | 'RECIBIDOS'): void {
        this.vista = nuevaVista;
        this.errorLista = '';
        this.aporteDetalle = null;
        this.errorDetalle = '';
        this.cargandoDetalle = false;

        if (
            nuevaVista === 'RECIBIDOS' &&
            !this.filtroOrganizacionId
        ) {
            this.filtroOrganizacionId = ORG_ACTIVA_ID;
        }

        if (nuevaVista === 'PROPIOS') {
            this.filtroOrganizacionId = '';
        }

        this.consultarAportes(true);
    }

    consultarAportes(reiniciarPagina = false): void {

        if (reiniciarPagina) {
            this.pagina = 0;
        }

        this.errorLista = '';

        if (
            this.filtroDesde &&
            this.filtroHasta &&
            this.filtroDesde > this.filtroHasta
        ) {
            this.aportes = [];
            this.totalElementos = 0;

            this.errorLista =
                "Error 400: La fecha 'desde' no puede ser posterior a 'hasta'.";

            return;
        }

        const limiteNormalizado = Math.min(
            Math.max(Number(this.limite) || 20, 1),
            100
        );

        this.limite = limiteNormalizado;

        const filtros: FiltrosAportes = {
            vista: this.vista,
            pagina: this.pagina,
            limite: this.limite
        };

        if (this.filtroOrganizacionId.trim()) {
            filtros.organizacionId =
                this.filtroOrganizacionId.trim();
        }

        if (this.filtroCampaniaId.trim()) {
            filtros.campaniaId = this.filtroCampaniaId.trim();
        }

        if (this.filtroEstado.trim()) {
            filtros.estado = this.filtroEstado.trim();
        }

        if (this.filtroDesde.trim()) {
            filtros.desde = this.filtroDesde.trim();
        }

        if (this.filtroHasta.trim()) {
            filtros.hasta = this.filtroHasta.trim();
        }

        if (this.filtroModo.trim()) {
            filtros.modo = this.filtroModo.trim();
        }

        this.cargandoLista = true;

        this.aportesApi.listar(filtros).subscribe({
            next: (res) => {
                this.cargandoLista = false;
                this.aportes = res.elementos ?? [];
                this.pagina = res.pagina;
                this.limite = res.limite;
                this.totalElementos = res.totalElementos;
            },

            error: (err: unknown) => {
                this.cargandoLista = false;
                this.aportes = [];
                this.totalElementos = 0;

                this.errorLista =
                    this.extraerMensajeError(
                        err,
                        'No se pudo consultar el historial de aportes.'
                    );
            }
        });
    }

    limpiarFiltros(): void {
        this.filtroOrganizacionId =
            this.vista === 'RECIBIDOS' ? ORG_ACTIVA_ID : '';

        this.filtroCampaniaId = '';
        this.filtroEstado = '';
        this.filtroDesde = '';
        this.filtroHasta = '';
        this.filtroModo = '';
        this.limite = 20;

        this.consultarAportes(true);
    }

    paginaAnterior(): void {
        if (this.pagina > 0) {
            this.pagina--;
            this.consultarAportes();
        }
    }

    paginaSiguiente(): void {
        if (this.hayPaginaSiguiente) {
            this.pagina++;
            this.consultarAportes();
        }
    }

    verDetalle(aporteId: string): void {

        const idLimpio = aporteId.trim();

        // Limpiar el detalle anterior antes de validar
        // la nueva consulta.
        this.aporteDetalle = null;
        this.errorDetalle = '';
        this.cargandoDetalle = false;

        if (!idLimpio) {
            this.aporteIdConsulta = '';

            this.errorDetalle =
                'Ingresá un UUID de aporte válido para consultar.';

            return;
        }

        this.aporteIdConsulta = idLimpio;
        this.cargandoDetalle = true;

        this.aportesApi.obtenerPorId(idLimpio).subscribe({
            next: (detalle) => {
                this.cargandoDetalle = false;
                this.aporteDetalle = detalle;
            },

            error: (err: unknown) => {
                this.cargandoDetalle = false;

                this.errorDetalle =
                    this.extraerMensajeError(
                        err,
                        'No se pudo obtener el detalle del aporte.'
                    );
            }
        });
    }

    nombreOrganizacion(orgId: string): string {
        const encontrada = this.organizaciones.find(
            (o) => o.id === orgId
        );

        return encontrada ? encontrada.nombre : orgId;
    }

    get hayPaginaSiguiente(): boolean {
        return (
            (this.pagina + 1) * this.limite <
            this.totalElementos
        );
    }

    private extraerMensajeError(
        err: unknown,
        respaldo: string
    ): string {

        if (err instanceof HttpErrorResponse) {
            const cuerpo = err.error;

            if (
                typeof cuerpo === 'string' &&
                cuerpo.trim()
            ) {
                return `Error ${err.status}: ${cuerpo}`;
            }

            if (cuerpo && typeof cuerpo === 'object') {
                const msg =
                    cuerpo.message ||
                    cuerpo.detail ||
                    cuerpo.error;

                if (
                    typeof msg === 'string' &&
                    msg.trim()
                ) {
                    return `Error ${err.status}: ${msg}`;
                }
            }

            return `Error HTTP ${err.status || 0}: ${err.statusText || respaldo}`;
        }

        return respaldo;
    }
}