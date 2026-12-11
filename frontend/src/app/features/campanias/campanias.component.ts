import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
    ORGANIZACIONES_LOCALES,
    ORG_ACTIVA_ID
} from '../acceso/sesion-local.service';
import {
    CampaniaCreadaRespuesta,
    CampaniaPublicaRespuesta,
    CampaniasApiService,
    FiltrosCampanias
} from './campanias-api.service';

@Component({
    selector: 'app-campanias',
    standalone: true,
    imports: [FormsModule, RouterLink],
    templateUrl: './campanias.component.html',
    styleUrl: './campanias.component.css'
})
export class CampaniasComponent implements OnInit {
    private readonly campaniasApi = inject(CampaniasApiService);

    readonly organizaciones = ORGANIZACIONES_LOCALES;

    // Formulario de creación (POST /api/v1/campanias)
    organizacionId = ORG_ACTIVA_ID;
    nombre = '';
    descripcion = '';
    fechaInicio = this.fechaHoyCR();
    fechaFin = this.fechaEnDiasCR(30);
    idempotencyKey = '';

    creando = false;
    errorCreacion = '';
    campaniaCreada: CampaniaCreadaRespuesta | null = null;

    // Filtros y paginación (GET /api/v1/campanias)
    filtroOrganizacionId = '';
    filtroEstado = '';
    filtroVigentes: '' | 'true' | 'false' = '';
    pagina = 0;
    limite = 20;
    totalElementos = 0;

    campanias: CampaniaPublicaRespuesta[] = [];
    cargandoLista = false;
    errorLista = '';

    // Detalle público (GET /api/v1/campanias/{campaniaId})
    cargandoDetalle = false;
    errorDetalle = '';
    campaniaDetalle: CampaniaPublicaRespuesta | null = null;

    ngOnInit(): void {
        this.regenerarClave();
        this.cargarCampanias();
    }

    regenerarClave(): void {
        this.idempotencyKey = this.campaniasApi.generarClaveIdempotencia();
    }

    crearCampania(): void {
        this.errorCreacion = '';
        this.campaniaCreada = null;

        const nombreLimpio = this.nombre.trim();
        const descripcionLimpia = this.descripcion.trim();

        if (nombreLimpio.length < 3 || nombreLimpio.length > 150) {
            this.errorCreacion = 'El nombre debe tener entre 3 y 150 caracteres útiles.';
            return;
        }
        if (descripcionLimpia.length < 1 || descripcionLimpia.length > 2000) {
            this.errorCreacion = 'La descripción debe tener entre 1 y 2000 caracteres útiles.';
            return;
        }
        if (!this.fechaInicio || !this.fechaFin) {
            this.errorCreacion = 'Debes indicar fecha de inicio y fecha de fin (YYYY-MM-DD).';
            return;
        }
        if (this.fechaFin < this.fechaInicio) {
            this.errorCreacion = 'La fecha de fin no puede ser anterior a la fecha de inicio.';
            return;
        }

        this.creando = true;
        this.campaniasApi
            .crear(
                {
                    organizacionId: this.organizacionId,
                    nombre: nombreLimpio,
                    descripcion: descripcionLimpia,
                    fechaInicio: this.fechaInicio,
                    fechaFin: this.fechaFin
                },
                this.idempotencyKey
            )
            .subscribe({
                next: (respuesta) => {
                    this.creando = false;
                    this.campaniaCreada = respuesta;
                    this.cargarCampanias(true);
                },
                error: (err: unknown) => {
                    this.creando = false;
                    this.errorCreacion = this.extraerMensajeError(err, 'No se pudo crear la campaña.');
                }
            });
    }

    cargarCampanias(reiniciarPagina = false): void {
        if (reiniciarPagina) {
            this.pagina = 0;
        }

        const limiteNormalizado = Math.min(Math.max(Number(this.limite) || 20, 1), 100);
        this.limite = limiteNormalizado;

        const filtros: FiltrosCampanias = {
            pagina: this.pagina,
            limite: this.limite
        };

        if (this.filtroOrganizacionId) {
            filtros.organizacionId = this.filtroOrganizacionId;
        }
        if (this.filtroEstado) {
            filtros.estado = this.filtroEstado;
        }
        if (this.filtroVigentes === 'true') {
            filtros.vigentes = true;
        } else if (this.filtroVigentes === 'false') {
            filtros.vigentes = false;
        }

        this.cargandoLista = true;
        this.errorLista = '';

        this.campaniasApi.listar(filtros).subscribe({
            next: (res) => {
                this.cargandoLista = false;
                this.campanias = res.elementos ?? [];
                this.pagina = res.pagina;
                this.limite = res.limite;
                this.totalElementos = res.totalElementos;
            },
            error: (err: unknown) => {
                this.cargandoLista = false;
                this.campanias = [];
                this.errorLista = this.extraerMensajeError(err, 'Error al cargar el listado de campañas.');
            }
        });
    }

    limpiarFiltros(): void {
        this.filtroOrganizacionId = '';
        this.filtroEstado = '';
        this.filtroVigentes = '';
        this.limite = 20;
        this.cargarCampanias(true);
    }

    paginaAnterior(): void {
        if (this.pagina > 0) {
            this.pagina--;
            this.cargarCampanias();
        }
    }

    paginaSiguiente(): void {
        if ((this.pagina + 1) * this.limite < this.totalElementos) {
            this.pagina++;
            this.cargarCampanias();
        }
    }

    verDetalle(campaniaId: string): void {
        this.cargandoDetalle = true;
        this.errorDetalle = '';
        this.campaniaDetalle = null;

        this.campaniasApi.obtenerPorId(campaniaId).subscribe({
            next: (detalle) => {
                this.cargandoDetalle = false;
                this.campaniaDetalle = detalle;
            },
            error: (err: unknown) => {
                this.cargandoDetalle = false;
                this.errorDetalle = this.extraerMensajeError(err, 'No se pudo cargar el detalle de la campaña.');
            }
        });
    }

    nombreOrganizacion(orgId: string): string {
        const encontrada = this.organizaciones.find((o) => o.id === orgId);
        return encontrada ? encontrada.nombre : orgId;
    }

    get hayPaginaSiguiente(): boolean {
        return (this.pagina + 1) * this.limite < this.totalElementos;
    }

    private fechaHoyCR(): string {
        return new Intl.DateTimeFormat('en-CA', {
            timeZone: 'America/Costa_Rica',
            year: 'numeric',
            month: '2-digit',
            day: '2-digit'
        }).format(new Date());
    }

    private fechaEnDiasCR(dias: number): string {
        const fecha = new Date();
        fecha.setDate(fecha.getDate() + dias);
        return new Intl.DateTimeFormat('en-CA', {
            timeZone: 'America/Costa_Rica',
            year: 'numeric',
            month: '2-digit',
            day: '2-digit'
        }).format(fecha);
    }

    private extraerMensajeError(err: unknown, respaldo: string): string {
        if (err instanceof HttpErrorResponse) {
            const cuerpo = err.error;
            if (typeof cuerpo === 'string' && cuerpo.trim()) {
                return `Error ${err.status}: ${cuerpo}`;
            }
            if (cuerpo && typeof cuerpo === 'object') {
                const msg = cuerpo.message || cuerpo.detail || cuerpo.error;
                if (typeof msg === 'string' && msg.trim()) {
                    return `Error ${err.status}: ${msg}`;
                }
            }
            return `Error HTTP ${err.status || 0}: ${err.statusText || respaldo}`;
        }
        return respaldo;
    }
}