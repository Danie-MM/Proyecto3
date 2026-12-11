import { Component, OnInit, inject } from "@angular/core";
import { AuthService } from "../auth/services/auth.service";
import { SolicitudesRefugioService, SolicitudRefugio } from "./solicitudes-refugio.service";

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Gestiona las solicitudes de refugio.
 */
@Component({
  selector: "app-solicitudes-refugio",
  standalone: true,
  templateUrl: "./solicitudes-refugio.component.html",
  styleUrls: ["./solicitudes-refugio.component.css"]
})
export class SolicitudesRefugioComponent implements OnInit {

  readonly auth = inject(AuthService);
  private readonly servicio = inject(SolicitudesRefugioService);

  estado = "";
  mensaje = "";
  cargando = false;
  solicitudes: SolicitudRefugio[] = [];

  ngOnInit(): void {
    this.cargarDatos();
  }

  /** Consulta las solicitudes segun el rol del usuario. */
  cargarDatos(): void {
    this.cargando = true;

    if (this.auth.hasRole("ADMINISTRADOR")) {
      this.servicio.listarPendientes().subscribe({
        next: datos => {
          this.solicitudes = datos;
          this.cargando = false;
        },
        error: () => this.mostrarError()
      });
    } else {
      this.servicio.consultarEstado().subscribe({
        next: datos => {
          this.estado = datos.estado;
          this.cargando = false;
        },
        error: () => this.mostrarError()
      });
    }
  }

  /** Envia una solicitud de refugio. */
  solicitar(): void {
    if (this.cargando) return;
    this.cargando = true;
    this.mensaje = "";
    this.servicio.solicitar().subscribe({
      next: datos => {
        this.estado = datos.estado;
        this.mensaje = "Solicitud enviada correctamente." ;
        this.cargando = false;
      },
      error: () => this.mostrarError()
    });
  }

  /** Aprueba o rechaza una solicitud. */
  resolver(idPublico: string, aprobada: boolean): void {
    if (this.cargando) return;
    this.cargando = true;
    this.mensaje = "";
    const respuesta = aprobada ? this.servicio.aprobar(idPublico) : this.servicio.rechazar(idPublico);
    respuesta.subscribe({
      next: () => {
        this.mensaje = aprobada ? "Solicitud aprobada." : "Solicitud rechazada.";
        this.cargarDatos();
      },
      error: () => this.mostrarError()
    });
  }

  private mostrarError(): void {
    this.cargando = false;
    this.mensaje = "No se pudo completar la operacion." ;
  }
}