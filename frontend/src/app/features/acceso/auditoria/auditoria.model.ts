/**
 * @author Daniela Morales
 * @version 1.0
 * @description Modelo de los eventos registrados en auditoría.
 */
export interface EventoAuditoria {
  id: string;
  creadoEn: string;
  actorUsuarioId: string | null;
  tipoActor: string;
  tipoEvento: string;
  recursoTipo: string;
  recursoId: string | null;
  resultado: string;
  trazaId: string;
  resumenSeguro: string | null;
}

/** Filtros utilizados para consultar los eventos. */
export interface FiltroAuditoria {
  fechaInicio: string;
  fechaFin: string;
  tipoEvento: string;
  recursoTipo: string;
  recursoId: string;
  limite: number;
  desplazamiento: number;
}