import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface CampaniaCreacionRequest {
    organizacionId: string;
    nombre: string;
    descripcion: string;
    fechaInicio: string; // YYYY-MM-DD
    fechaFin: string;    // YYYY-MM-DD
}

export interface CampaniaCreadaRespuesta {
    id: string;
    organizacionId: string;
    creadoPorId: string;
    nombre: string;
    descripcion: string;
    fechaInicio: string;
    fechaFin: string;
    estado: string;
    creadoEn: string;
    version: number;
    disponibleParaAporte: boolean;
}

export interface CampaniaPublicaRespuesta {
    id: string;
    organizacionId: string;
    nombre: string;
    descripcion: string;
    fechaInicio: string;
    fechaFin: string;
    estado: string;
    disponibleParaAporte: boolean;
}

export interface PaginaRespuesta<T> {
    elementos: T[];
    pagina: number;
    limite: number;
    totalElementos: number;
}

export interface FiltrosCampanias {
    organizacionId?: string;
    estado?: string;
    vigentes?: boolean;
    pagina?: number;
    limite?: number;
}

@Injectable({ providedIn: 'root' })
export class CampaniasApiService {
    private readonly http = inject(HttpClient);
    private readonly baseUrl = '/api/v1/campanias';

    crear(request: CampaniaCreacionRequest, idempotencyKey?: string): Observable<CampaniaCreadaRespuesta> {
        let headers = new HttpHeaders();
        if (idempotencyKey && idempotencyKey.trim().length > 0) {
            headers = headers.set('Idempotency-Key', idempotencyKey.trim());
        }
        return this.http.post<CampaniaCreadaRespuesta>(this.baseUrl, request, { headers });
    }

    obtenerPorId(campaniaId: string): Observable<CampaniaPublicaRespuesta> {
        return this.http.get<CampaniaPublicaRespuesta>(`${this.baseUrl}/${campaniaId}`);
    }

    listar(filtros: FiltrosCampanias = {}): Observable<PaginaRespuesta<CampaniaPublicaRespuesta>> {
        let params = new HttpParams()
            .set('pagina', String(filtros.pagina ?? 0))
            .set('limite', String(filtros.limite ?? 20));

        if (filtros.organizacionId && filtros.organizacionId.trim().length > 0) {
            params = params.set('organizacionId', filtros.organizacionId.trim());
        }
        if (filtros.estado && filtros.estado.trim().length > 0) {
            params = params.set('estado', filtros.estado.trim());
        }
        if (filtros.vigentes !== undefined) {
            params = params.set('vigentes', String(filtros.vigentes));
        }

        return this.http.get<PaginaRespuesta<CampaniaPublicaRespuesta>>(this.baseUrl, { params });
    }

    generarClaveIdempotencia(): string {
        if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
            return crypto.randomUUID();
        }
        return 'idem-' + Date.now() + '-' + Math.random().toString(36).substring(2, 10);
    }
}