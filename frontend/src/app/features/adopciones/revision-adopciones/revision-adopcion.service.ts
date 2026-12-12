import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { EscriturasHttpService } from '../../../shared/escrituras-http.service';
import { SolicitudAdopcionData } from '../solicitud-adopcion/solicitud-adopcion-interface/SolicitudAdopcionData';

export interface EventoAdopcion {
  id: string;
  creadoEn: string;
  accion: string;
  estadoAnterior: string | null;
  estadoNuevo: string;
  motivo: string | null;
  versionAnterior: number | null;
  versionNueva: number;
}

export interface OrganizacionRevision { id: string; nombre: string; }

/** Consulta el ámbito actual y envía decisiones con el CSRF común del proyecto. */
@Injectable({ providedIn: 'root' })
export class RevisionAdopcionService {
  private readonly http = inject(HttpClient);
  private readonly escrituras = inject(EscriturasHttpService);
  private readonly url = '/api/v1/solicitudes-adopcion';

  contexto() {
    return this.http.get<{ organizaciones: OrganizacionRevision[] }>('/api/v1/mascotas/contexto');
  }

  listar(organizacionId: string) {
    return this.http.get<SolicitudAdopcionData[]>(
      '/api/v1/organizaciones/' + organizacionId + '/solicitudes-adopcion');
  }

  detalle(id: string) {
    return this.http.get<SolicitudAdopcionData>(this.url + '/' + id);
  }

  historial(id: string) {
    return this.http.get<EventoAdopcion[]>(this.url + '/' + id + '/historial');
  }

  revisar(id: string, versionEsperada: number) {
    return this.escrituras.enviar<SolicitudAdopcionData>('POST',
      this.url + '/' + id + '/revision', { versionEsperada });
  }

  decidir(id: string, versionEsperada: number, estado: string, motivo: string) {
    return this.escrituras.enviar<SolicitudAdopcionData>('POST',
      this.url + '/' + id + '/decision', { versionEsperada, estado, motivo });
  }
}
