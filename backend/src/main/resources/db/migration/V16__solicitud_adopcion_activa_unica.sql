CREATE UNIQUE INDEX uq_solicitud_adopcion_activa
ON solicitud_adopcion (
                      adoptante_usuario_id,
                      mascota_id
    )
WHERE estado IN ('ENVIADA', 'EN_REVISION', 'APROBADA');