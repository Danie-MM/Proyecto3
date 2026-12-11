import { HttpClient } from '@angular/common/http'
import { inject, Injectable } from '@angular/core'
import { Observable } from 'rxjs';
import { SolicitudAdopcionData, CrearSolicitudAdopcionData } from '../solicitud-adopcion-interface/SolicitudAdopcionData';
import { EscriturasHttpService } from '../../../../shared/escrituras-http.service';

@Injectable({
    providedIn: 'root',
})
export class SolicitudAdopcionService {

    private http = inject(HttpClient);
    readonly url = '/api/v1/solicitudes-adopcion'
    private escrituras = inject(EscriturasHttpService);

    crearSolicitud(solicitud: CrearSolicitudAdopcionData): Observable<SolicitudAdopcionData> {
        return this.escrituras.enviar<SolicitudAdopcionData>(
            'POST',
            `${this.url}/`,
            solicitud
        );
    }

    getAllSolicitudes(): Observable<SolicitudAdopcionData[]> {
        return this.http.get<SolicitudAdopcionData[]>(
            this.url
        );
    }

    getSolicitudById(id: string): Observable<SolicitudAdopcionData> {
        return this.http.get<SolicitudAdopcionData>(
            `${this.url}/${id}`
        );
    }

    cancelarSolicitud(id: string, versionEsperada: number): Observable<void> {
        return this.escrituras.enviar<void>(
            'DELETE',
            `${this.url}/${id}/cancelacion?versionEsperada=${versionEsperada}`
        );
    }

}