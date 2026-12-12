-- D-03. Normaliza nombres anteriores del cierre conservando sus eventos.
UPDATE solicitud_adopcion SET estado = 'CERRADA_POR_INDISPONIBILIDAD'
WHERE estado = 'CERRAR_PORINDISPONIBILIDAD';
UPDATE evento_solicitud_adopcion SET estado_anterior = 'CERRADA_POR_INDISPONIBILIDAD'
WHERE estado_anterior = 'CERRAR_PORINDISPONIBILIDAD';
UPDATE evento_solicitud_adopcion SET estado_nuevo = 'CERRADA_POR_INDISPONIBILIDAD'
WHERE estado_nuevo = 'CERRAR_PORINDISPONIBILIDAD';
UPDATE evento_solicitud_adopcion SET accion = 'CIERRE_INDISPONIBILIDAD'
WHERE accion = 'CIERRE_INDISPONIBILDAD';

CREATE INDEX ix_solicitud_adopcion_organizacion
    ON solicitud_adopcion (organizacion_id, solicitud_adopcion_id);

-- Verifica nuevas escrituras sin invalidar posibles rechazos históricos sin motivo.
ALTER TABLE solicitud_adopcion ADD CONSTRAINT ck_solicitud_rechazo_motivado
    CHECK (estado <> 'RECHAZADA' OR NULLIF(btrim(motivo_ultima_decision), '') IS NOT NULL)
    NOT VALID;
