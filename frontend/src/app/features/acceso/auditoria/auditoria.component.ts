import { CommonModule } from '@angular/common';
import { Component, DestroyRef, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { AuditoriaApiService } from './auditoria-api.service';
import { EventoAuditoria, FiltroAuditoria } from './auditoria.model';

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Componente encargado de mostrar los eventos de auditoría.
 */
@Component({
  selector: 'app-auditoria',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './auditoria.component.html',
  styleUrl: './auditoria.component.css'
})
export class AuditoriaComponent {

  private readonly api = inject(AuditoriaApiService);
  private readonly destroyRef = inject(DestroyRef);

  eventos: EventoAuditoria[] = [];
  cargando = false;
  consultado = false;
  error = '';
  pagina = 0;
  haySiguiente = false;

  filtro: FiltroAuditoria = {
    fechaInicio: '',
    fechaFin: '',
    tipoEvento: '',
    recursoTipo: '',
    recursoId: '',
    limite: 20,
    desplazamiento: 0
  };

  /** Consulta los eventos de auditoría. */
  cargar(pagina = 0): void {
    if (this.cargando || pagina < 0) return;

    this.error = '';
    this.eventos = [];
    this.consultado = false;
    this.haySiguiente = false;

    if (this.filtro.fechaInicio && this.filtro.fechaFin && this.filtro.fechaInicio > this.filtro.fechaFin) {
      this.error = 'La fecha inicial no puede ser mayor que la fecha final.';
      return;
    }

    const recursoId = this.filtro.recursoId.trim();
    if (recursoId && !/^[\da-f]{8}(?:-[\da-f]{4}){3}-[\da-f]{12}$/i.test(recursoId)) {
      this.error = 'El identificador del recurso no es válido.';
      return;
    }

    const filtro: FiltroAuditoria = {
      ...this.filtro,
      recursoId,
      fechaInicio: this.filtro.fechaInicio ? this.filtro.fechaInicio + 'T00:00:00-06:00' : '',
      fechaFin: this.filtro.fechaFin ? this.filtro.fechaFin + 'T23:59:59.999999-06:00' : '',
      limite: 21,
      desplazamiento: pagina * 20
    };

    this.cargando = true;
    this.api.consultar(filtro)
      .pipe(takeUntilDestroyed(this.destroyRef), finalize(() => this.cargando = false))
      .subscribe({
        next: datos => {
          this.pagina = pagina;
          this.haySiguiente = datos.length > 20;
          this.eventos = datos.slice(0, 20);
          this.consultado = true;
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 403) {
            this.error = 'No tenés permiso para consultar la auditoría.';
          } else if (error.status === 401) {
            this.error = 'Necesitás iniciar sesión.';
          } else {
            this.error = 'No se pudieron consultar los eventos. Intentá nuevamente.';
          }
        }
      });
  }

  /** Limpia los filtros de búsqueda. */
  limpiar(): void {
    if (this.cargando) return;
    this.filtro = {
      fechaInicio: '',
      fechaFin: '',
      tipoEvento: '',
      recursoTipo: '',
      recursoId: '',
      limite: 20,
      desplazamiento: 0
    };
    this.cargar(0);
  }
}