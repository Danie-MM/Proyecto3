import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { EscriturasHttpService } from "../../../shared/escrituras-http.service";

export interface SolicitudRefugio {
  idPublico: string;
  nombreCompleto: string;
  email: string;
  estado: string;
}

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Servicio para gestionar las solicitudes de refugio.
 */
@Injectable({ providedIn: "root" })
export class SolicitudesRefugioService {

  private readonly http = inject(HttpClient);
  private readonly escrituras = inject(EscriturasHttpService);
  private readonly url = "/api/v1/solicitudes-refugio";

  consultarEstado() {
    return this.http.get<{ estado: string }>(`${this.url}/estado`);
  }

  solicitar() {
    return this.escrituras.enviar<{ estado: string }>("POST", this.url, {});
  }

  listarPendientes() {
    return this.http.get<SolicitudRefugio[]>(`${this.url}/pendientes`);
  }

  aprobar(idPublico: string) {
    return this.escrituras.enviar<{ estado: string }>("POST", `${this.url}/${idPublico}/aprobar`, {});
  }

  rechazar(idPublico: string) {
    return this.escrituras.enviar<{ estado: string }>("POST", `${this.url}/${idPublico}/rechazar`, {});
  }
}