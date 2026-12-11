export interface SolicitudAdopcionData {
    solicitudAdopcionId: string;
    // usuarioId: string;
    mascotaId: string;
    // organizacionId: string;
    motivacion: string;
    tipoContacto: string;
    contacto: string;
    contactoAutorizadoEn: string | null;
    // ultimoDecisorUsuarioId: string;
    motivoUltimaDecision: string | null;
    estado: string;
    version: number;
}

export interface CrearSolicitudAdopcionData {
    mascotaId: string;
    motivacion: string;
    tipoContacto: string;
    contacto: string;
    autorizarContacto: boolean;
}