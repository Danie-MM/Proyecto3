import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PaginaRespuesta } from '../campanias/campanias-api.service';

export interface AporteCreacionRequest {
    organizacionId: string;
    campaniaId?: string | null;
    monto: string; // Debe enviarse como texto decimal (ej. "2500.00")
    moneda: 'CRC';
    mensaje?: string | null;
}

export interface AporteCreadoRespuesta {
    id: string;
    referenciaOperacion: string;
    organizacionId: string;
    campaniaId: string | null;
    donanteId: string;
    monto: string;
    moneda: string;
    estado: string;
    modo: string;
    conciliacionPendiente: boolean;
    mensaje: string | null;
    creadoEn: string;
    version: number;
}

export interface AporteResumenRespuesta {
    id: string;
    referenciaOperacion: string;
    organizacionId: string;
    campaniaId: string | null;
    donanteId: string;
    monto: string;
    moneda: string;
    estado: string;
    modo: string;
    creadoEn: string;
    confirmadoEn: string | null;
}

export interface AporteDetalleRespuesta {
    id: string;
    referenciaOperacion: string;
    organizacionId: string;
    campaniaId: string | null;
    donanteId: string;
    monto: string;
    moneda: string;
    estado: string;
    modo: string;
    conciliacionPendiente: boolean;
    mensaje: string | null;
    creadoEn: string;
    confirmadoEn: string | null;
    version: number;
}

export interface FiltrosAportes {
    vista?: 'PROPIOS' | 'RECIBIDOS';
    organizacionId?: string;
    campaniaId?: string;
    estado?: string;
    desde?: string; // YYYY-MM-DD
    hasta?: string; // YYYY-MM-DD
    modo?: string;
    pagina?: number;
    limite?: number;
}

@Injectable({ providedIn: 'root' })
export class AportesApiService {
    private readonly http = inject(HttpClient);
    private readonly baseUrl = '/api/v1/aportes';

    registrar(request: AporteCreacionRequest, idempotencyKey?: string): Observable<AporteCreadoRespuesta> {
        let headers = new HttpHeaders();
        if (idempotencyKey && idempotencyKey.trim().length > 0) {
            headers = headers.set('Idempotency-Key', idempotencyKey.trim());
        }
        return this.http.post<AporteCreadoRespuesta>(this.baseUrl, request, { headers });
    }

    obtenerPorId(aporteId: string): Observable<AporteDetalleRespuesta> {
        return this.http.get<AporteDetalleRespuesta>(`${this.baseUrl}/${aporteId}`);
    }

    listar(filtros: FiltrosAportes = {}): Observable<PaginaRespuesta<AporteResumenRespuesta>> {
        let params = new HttpParams()
            .set('pagina', String(filtros.pagina ?? 0))
            .set('limite', String(filtros.limite ?? 20));

        if (filtros.vista) {
            params = params.set('vista', filtros.vista);
        }
        if (filtros.organizacionId && filtros.organizacionId.trim().length > 0) {
            params = params.set('organizacionId', filtros.organizacionId.trim());
        }
        if (filtros.campaniaId && filtros.campaniaId.trim().length > 0) {
            params = params.set('campaniaId', filtros.campaniaId.trim());
        }
        if (filtros.estado && filtros.estado.trim().length > 0) {
            params = params.set('estado', filtros.estado.trim());
        }
        if (filtros.desde && filtros.desde.trim().length > 0) {
            params = params.set('desde', filtros.desde.trim());
        }
        if (filtros.hasta && filtros.hasta.trim().length > 0) {
            params = params.set('hasta', filtros.hasta.trim());
        }
        if (filtros.modo && filtros.modo.trim().length > 0) {
            params = params.set('modo', filtros.modo.trim());
        }

        return this.http.get<PaginaRespuesta<AporteResumenRespuesta>>(this.baseUrl, { params });
    }

    generarClaveIdempotencia(): string {
        if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
            return crypto.randomUUID();
        }
        return 'idem-' + Date.now() + '-' + Math.random().toString(36).substring(2, 10);
    }
}