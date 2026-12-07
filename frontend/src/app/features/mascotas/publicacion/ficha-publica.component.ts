import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, HostListener, inject, OnDestroy } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import type { MascotaData } from '../../adopciones/catalogo/catalogointerface/CatalogoData';
import { textoCatalogo } from '../mascotas.model';

type FichaPublica = MascotaData & { descripcion?: string | null };

@Component({
  standalone: true,
  selector: 'app-ficha-publica',
  imports: [RouterLink],
  template: `
    <main>
      <a class="volver" routerLink="/catalogo">← Volver al catálogo</a>
      @if (mascota; as m) {
        <article>
          <div class="retrato">
            @if (m.fotoUrl && !errorFoto) {
              <img [src]="m.fotoUrl" [alt]="'Foto de ' + m.nombre" (error)="errorFoto = true">
            } @else {
              <span>Foto no disponible</span>
            }
          </div>
          <section>
            <span class="estado">Disponible en adopción</span>
            <h1>{{ m.nombre }}</h1>
            <p class="refugio">{{ m.organizacion.nombre }}</p>
            <dl>
              <div><dt>Especie</dt><dd>{{ texto(m.especie) }}</dd></div>
              <div><dt>Edad aproximada</dt><dd>{{ m.edadEstimadaMeses }} {{ m.edadEstimadaMeses === 1 ? 'mes' : 'meses' }}</dd></div>
              <div><dt>Tamaño</dt><dd>{{ texto(m.tamano) }}</dd></div>
              <div><dt>Energía</dt><dd>{{ texto(m.energia) }}</dd></div>
            </dl>
            @if (m.descripcion || m.comportamientos.length) {
              <h2>Sobre {{ m.nombre }}</h2>
              @if (m.descripcion) { <p class="descripcion">{{ m.descripcion }}</p> }
              @for (etiqueta of m.comportamientos; track etiqueta.id) {
                <span class="etiqueta">{{ etiqueta.nombre }}</span>
              }
            }
          </section>
        </article>
      } @else if (error) {
        <section class="mensaje" role="alert">
          <h1>{{ error }}</h1>
          @if (retirada) {
            <p>Volvé al catálogo para conocer otras mascotas en adopción.</p>
          } @else {
            <button type="button" (click)="cargar()">Reintentar</button>
          }
        </section>
      } @else {
        <p role="status">Consultando disponibilidad…</p>
      }
    </main>`,
  styles: [`
    :host { display:block; min-height:100vh; color:#233c4b; background:#f5f8fc; }
    main { width:min(1100px,calc(100% - 2rem)); margin:auto; padding:1.6rem 0 3rem; }
    .volver { display:inline-block; margin-bottom:1.4rem; color:#245b78; font-weight:650; }
    article,.mensaje { background:white; border:1px solid #ccdbe4; border-radius:1.4rem; overflow:hidden; }
    article { display:grid; grid-template-columns:1fr 1fr; padding:1rem; }
    .retrato { position:relative; display:grid; place-items:center; min-height:26rem; background:#e8f1f6;
      border-radius:1rem; overflow:hidden; color:#245b78; }
    img { position:absolute; inset:0; width:100%; height:100%; object-fit:cover; }
    section { min-width:0; overflow-wrap:anywhere; padding:clamp(1rem,4vw,3rem); }
    h1,h2 { margin:.85rem 0 .4rem; color:#153d52; line-height:1.1; letter-spacing:-.04em; }
    h1 { font-size:clamp(2.5rem,5vw,4rem); }
    .mensaje h1 { font-size:1.8rem; }
    .refugio { color:#516775; margin:0; font-size:1.1rem; }
    .estado, .etiqueta { display:inline-block; border-radius:2rem; padding:.3rem .8rem; font-size:.88rem; font-weight:650; }
    .estado { color:#216e45; background:#e8f4ec; }
    .etiqueta { color:#763c2e; background:#f9ded5; margin:.4rem .45rem 0 0; }
    dl { display:grid; grid-template-columns:1fr 1fr; gap:1rem; margin:1.4rem 0; padding:1.15rem 0; border-block:1px solid #dae5ec; }
    dt { color:#516775; font-size:.89rem; }
    dd { margin:0; font-size:1.1rem; font-weight:650; }
    .descripcion { white-space:pre-line; }
    button { border:0; color:white; padding:.6rem 1rem; border-radius:.7rem; background:#245b78; margin-top:1rem; }
    @media(max-width:720px) {
      article { grid-template-columns:1fr; padding:.75rem; }
      .retrato { min-height:0; aspect-ratio:4/3; }
      section { padding:1.25rem .5rem; }
    }
  `],
})
export class FichaPublicaComponent implements OnDestroy {
  private readonly http = inject(HttpClient);
  private peticion?: Subscription;
  private id = '';
  readonly texto = textoCatalogo;
  mascota?: FichaPublica;
  errorFoto = false;
  error = '';
  retirada = false;

  constructor() {
    inject(ActivatedRoute).paramMap.pipe(takeUntilDestroyed()).subscribe(params => {
      this.id = params.get('id') ?? '';
      this.cargar();
    });
  }

  @HostListener('document:visibilitychange')
  alVolver(): void {
    if (document.visibilityState === 'visible') this.cargar();
  }

  cargar(): void {
    this.peticion?.unsubscribe();
    this.mascota = undefined;
    this.errorFoto = false;
    this.error = '';
    this.retirada = false;
    if (!/^[a-f\d]{8}(?:-[a-f\d]{4}){3}-[a-f\d]{12}$/i.test(this.id)) {
      this.noDisponible();
      return;
    }
    const base = '/api/v1/mascotas/' + this.id;
    this.peticion = this.http.get<FichaPublica>(base + '/publica').subscribe({
      next: m => {
        if (m.id !== this.id || m.disponibilidad !== 'DISPONIBLE') {
          this.noDisponible();
          return;
        }
        this.mascota = { ...m, fotoUrl: m.fotoUrl === base + '/foto/publica' ? m.fotoUrl : null };
      },
      error: (error: HttpErrorResponse) => {
        if ([403, 404, 410].includes(error.status)) this.noDisponible();
        else this.error = 'No pudimos cargar la ficha.';
      },
    });
  }

  private noDisponible(): void {
    this.retirada = true;
    this.error = 'Esta mascota ya no está disponible.';
  }

  ngOnDestroy(): void {
    this.peticion?.unsubscribe();
  }
}
