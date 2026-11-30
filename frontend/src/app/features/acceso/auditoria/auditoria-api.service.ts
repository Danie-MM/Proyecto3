import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, timeout } from 'rxjs';
import { EventoAuditoria, FiltroAuditoria } from './auditoria.model';

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Servicio encargado de consultar los eventos de auditoría.
 */
@Injectable({ providedIn: 'root' })
export class AuditoriaApiService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/auditoria';

  /** Consulta los eventos según los filtros seleccionados. */
  consultar(filtro: FiltroAuditoria): Observable<EventoAuditoria[]> {
    let params = new HttpParams()
      .set('limite', filtro.limite)
      .set('desplazamiento', filtro.desplazamiento);

    if (filtro.fechaInicio) {
      params = params.set('fechaInicio', filtro.fechaInicio);
    }

    if (filtro.fechaFin) {
      params = params.set('fechaFin', filtro.fechaFin);
    }

    if (filtro.tipoEvento) {
      params = params.set('tipoEvento', filtro.tipoEvento);
    }

    if (filtro.recursoTipo) {
      params = params.set('recursoTipo', filtro.recursoTipo);
    }

    if (filtro.recursoId) {
      params = params.set('recursoId', filtro.recursoId);
    }

    return this.http.get<EventoAuditoria[]>(this.baseUrl, { params }).pipe(timeout(15000));
  }
}