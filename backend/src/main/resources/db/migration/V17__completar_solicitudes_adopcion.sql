-- Esto lo hago por si acaso; las migraciones anteriores puede que ya hayan tenido efecto (teniendo errores)
-- en el proyecto y yo no lo sé.

UPDATE solicitud_adopcion
SET estado = 'ENVIADA'
WHERE estado IN('PENDIENTE', 'ENVADA');

ALTER TABLE solicitud_adopcion
    ALTER COLUMN estado SET DEFAULT 'ENVIADA';

DROP INDEX IF EXISTS uq_solicitud_adopcion_activa;

CREATE UNIQUE INDEX uq_solicitud_adopcion_activa
    ON solicitud_adopcion (adoptante_usuario_id, mascota_id)
    WHERE estado IN ('ENVIADA', 'EN_REVISION', 'APROBADA');

--

CREATE TABLE solicitud_adopcion_intento (
    usuario_id UUID NOT NULL REFERENCES usuarios(id_publico),
    clave UUID NOT NULL,
    huella VARCHAR(64) NOT NULL,
    solicitud_id UUID REFERENCES solicitud_adopcion(solicitud_adopcion_id),
    creado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (usuario_id, clave)
);