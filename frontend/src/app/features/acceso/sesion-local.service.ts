import { Injectable, signal } from '@angular/core';

export interface OrganizacionCatalogo {
    id: string;
    nombre: string;
    activa: boolean;
}

export interface PerfilSesion {
    etiqueta: string;
    valorHeader: string;
    rol: string;
}

export const ORG_ACTIVA_ID =
    '11111111-1111-1111-1111-111111111111';

export const ORG_INACTIVA_ID =
    '22222222-2222-2222-2222-222222222222';

export const ORG_ACTIVA_2_ID =
    '33333333-3333-3333-3333-333333333333';

export const ACTOR_REPRESENTANTE_ID =
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

export const ACTOR_DONANTE_ID =
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

export const ACTOR_REPRESENTANTE_2_ID =
    'cccccccc-cccc-cccc-cccc-cccccccccccc';

export const ACTOR_DONANTE_2_ID =
    'dddddddd-dddd-dddd-dddd-dddddddddddd';

export const ORGANIZACIONES_LOCALES: OrganizacionCatalogo[] = [
    {
        id: ORG_ACTIVA_ID,
        nombre: 'Refugio Patitas Felices CR',
        activa: true
    },
    {
        id: ORG_ACTIVA_2_ID,
        nombre: 'Asociación Rescate Animal Limón (Prueba)',
        activa: true
    },
    {
        id: ORG_INACTIVA_ID,
        nombre: 'Fundación Huellas Cerradas (Inactiva)',
        activa: false
    }
];

export const PERFILES_SESION: PerfilSesion[] = [
    {
        etiqueta: 'Donante 1 (bbbbbbbb-...)',
        valorHeader: ACTOR_DONANTE_ID,
        rol: 'Puede donar y consultar sus propios aportes'
    },
    {
        etiqueta: 'Donante 2 (dddddddd-...)',
        valorHeader: ACTOR_DONANTE_2_ID,
        rol: 'Segundo donante ficticio para pruebas de aislamiento'
    },
    {
        etiqueta: 'Representante Refugio (aaaaaaaa-...)',
        valorHeader: ACTOR_REPRESENTANTE_ID,
        rol: 'Administra Refugio Patitas Felices CR'
    },
    {
        etiqueta: 'Representante Organización 2 (cccccccc-...)',
        valorHeader: ACTOR_REPRESENTANTE_2_ID,
        rol: 'Administra la segunda organización de prueba'
    },
    {
        etiqueta: 'Visitante sin sesión',
        valorHeader: '',
        rol: 'Solo lectura pública; no puede crear aportes ni consultar detalles privados'
    },
    {
        etiqueta: 'Sesión expirada (prueba 401)',
        valorHeader: 'expirado',
        rol: 'Simula rechazo por sesión expirada'
    }
];

const CLAVE_STORAGE = 'petmatchcr_actor_header';

@Injectable({
    providedIn: 'root'
})
export class SesionLocalService {

    readonly actorHeader = signal<string>(this.leerInicial());

    cambiarActor(valorHeader: string): void {
        this.actorHeader.set(valorHeader);
        localStorage.setItem(CLAVE_STORAGE, valorHeader);
    }

    private leerInicial(): string {
        const guardado = localStorage.getItem(CLAVE_STORAGE);

        return guardado !== null
            ? guardado
            : ACTOR_DONANTE_ID;
    }
}