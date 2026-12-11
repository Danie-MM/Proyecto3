import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { inject } from '@angular/core';
import { AsyncPipe, Location } from '@angular/common';
import { MascotaData } from '../catalogo/catalogointerface/CatalogoData';
import { AuthService } from '../../acceso/auth/services/auth.service';
import { ReemplazarTamanoPipe } from '../pipe-reemplazar-texto/ReemplazarTamanoPipe';
import { HeaderComponent } from '../../../shared/components/header/header.component';

@Component({
  selector: 'app-detalle-catalogo',
  standalone: true,
  imports: [RouterLink, AsyncPipe, ReemplazarTamanoPipe, HeaderComponent],
  templateUrl: './detalle-catalogo.component.html',
  styleUrl: './detalle-catalogo.component.css'
})
export class DetalleCatalogoComponent {
  readonly authService = inject(AuthService);

  private location = inject(Location);
  mascota: MascotaData | null = null;

  constructor() {
    this.recibirMascota();
  }

  recibirMascota(): void {
    const datos = this.location.getState() as { mascota?: MascotaData; } | null;
    this.mascota = datos?.mascota ?? null;
  }
}
