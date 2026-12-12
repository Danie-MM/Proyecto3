import { DatePipe } from '@angular/common';
import { Component, Input } from '@angular/core';
import { EventoAdopcion } from './revision-adopcion.service';

/** Presenta únicamente los eventos comunicables entregados por el servidor. */
@Component({
  selector: 'app-historial-adopcion', standalone: true, imports: [DatePipe],
  templateUrl: './historial-adopcion.component.html',
  styleUrl: './revision-adopciones.component.css'
})
export class HistorialAdopcionComponent {
  @Input() eventos: EventoAdopcion[] = [];

  texto(valor: string): string { return valor.replaceAll('_', ' '); }
}
