import { ChangeDetectorRef, Component, HostListener, inject, OnDestroy } from '@angular/core';
import { textoCatalogo } from '../../../mascotas/mascotas.model';
import { FormsModule } from '@angular/forms';
<<<<<<< HEAD
import { AsyncPipe } from '@angular/common';
import { AuthService } from '../../../acceso/auth/services/auth.service';
import { ReemplazarTamanoPipe } from '../../pipe-reemplazar-texto/ReemplazarTamanoPipe';
import { HeaderComponent } from '../../../../shared/components/header/header.component';
=======
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { FiltrosCatalogoData, MascotaData } from '../catalogointerface/CatalogoData';
import { CatalogoService } from '../catalogoservice/CatalogoService';
>>>>>>> origin/main

@Component({
    selector: 'app-catalogo',
    standalone: true,
    imports: [RouterLink, FormsModule, AsyncPipe, ReemplazarTamanoPipe, HeaderComponent],
    templateUrl: './catalogo.component.html',
    styleUrl: './catalogo.component.css'
})
<<<<<<< HEAD
export class CatalogoComponent {

    readonly authService: AuthService = inject(AuthService);

    catalogoService: CatalogoService = inject(CatalogoService);

    paginaActual = 0;
    totalPaginas = 0;
    cargando = false;
    errorCarga = '';

    allMascotas: MascotaData[] = [];
    catalogoList: MascotaData[] = [];
    limite = 20;
    filtros: FiltrosCatalogoData = {};
    mascotaSeleccionada: MascotaData | null = null;

    private readonly changeDetectorReference = inject(ChangeDetectorRef);

    constructor() {
        this.cargarCatalogo();
        // this.loadMascotas();
    }
    async cargarCatalogo(): Promise<void> {
        this.cargando = true;
        this.errorCarga = '';

        try {
            this.allMascotas =
                await this.catalogoService.getAllMascotas();

            this.loadMascotas();
        } catch {
            this.errorCarga = 'No se pudo cargar el catálogo.';
        } finally {
            this.cargando = false;
            this.changeDetectorReference.markForCheck();
        }
    }

    loadMascotas(pagina: number = 0): void {
        const nombre = (this.filtros.nombre ?? '').trim().toLowerCase();

        const resultados = this.allMascotas.filter(mascota =>
            mascota.disponibilidad === 'DISPONIBLE' &&
            mascota.nombre.toLowerCase().includes(nombre) &&
            (!this.filtros.especie ||
                mascota.especie === this.filtros.especie) &&
            (this.filtros.edadEstimadaMeses === undefined ||
                mascota.edadEstimadaMeses === this.filtros.edadEstimadaMeses) &&
            (!this.filtros.tamano ||
                mascota.tamano === this.filtros.tamano) &&
            (!this.filtros.energia ||
                mascota.energia === this.filtros.energia)
        );

        this.totalPaginas = Math.ceil(resultados.length / this.limite);

        this.paginaActual = Math.max(
            0,
            Math.min(pagina, this.totalPaginas - 1)
        );

        const inicio = this.paginaActual * this.limite;

        this.catalogoList = resultados.slice(inicio, inicio + this.limite);
    }

    abrirPanel(mascota: MascotaData, panel: HTMLDialogElement): void {
        this.mascotaSeleccionada = mascota;
        panel.showModal();
    }
=======
export class CatalogoComponent implements OnDestroy {
  private readonly catalogoService = inject(CatalogoService);
  private readonly cambios = inject(ChangeDetectorRef);
  private peticion?: Subscription;
  private filtrosAplicados: FiltrosCatalogoData = {};

  readonly texto = textoCatalogo;
  paginaActual = 0;
  totalPaginas = 0;
  cargando = false;
  errorCarga = '';
  catalogoList: MascotaData[] = [];
  filtros: FiltrosCatalogoData = {};

  constructor() {
    this.buscar();
  }

  @HostListener('document:visibilitychange')
  alVolver(): void {
    if (document.visibilityState === 'visible') this.cargarPagina(this.paginaActual);
  }

  get portada(): string | undefined {
    return this.catalogoList.find(m => m.fotoUrl)?.fotoUrl ?? undefined;
  }

  buscar(): void {
    this.filtrosAplicados = { ...this.filtros };
    this.cargarPagina(0);
  }

  cargarPagina(pagina: number): void {
    this.peticion?.unsubscribe();
    this.cargando = true;
    this.catalogoList = [];
    this.errorCarga = '';
    this.peticion = this.catalogoService.consultarPagina(this.filtrosAplicados, pagina).subscribe({
      next: resultado => {
        this.catalogoList = resultado.elementos;
        this.paginaActual = resultado.pagina;
        this.totalPaginas = Math.ceil(resultado.totalElementos / resultado.limite);
        this.cargando = false;
        this.cambios.markForCheck();
      },
      error: () => {
        this.catalogoList = [];
        this.totalPaginas = 0;
        this.cargando = false;
        this.errorCarga = 'No se pudo cargar el catálogo.';
        this.cambios.markForCheck();
      }
    });
  }

  ngOnDestroy(): void {
    this.peticion?.unsubscribe();
  }
>>>>>>> origin/main
}
