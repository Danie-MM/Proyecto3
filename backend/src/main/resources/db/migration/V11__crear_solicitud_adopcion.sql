CREATE TABLE solicitud_adopcion (
    solicitud_adopcion_id UUID PRIMARY KEY,
    adoptante_usuario_id UUID NOT NULL,
    mascota_id UUID NOT NULL,
    organizacion_id UUID NOT NULL,
    motivacion VARCHAR(1000) NOT NULL,
    tipo_contacto VARCHAR(255) NOT NULL,
    contacto VARCHAR(254) NOT NULL,
    contacto_autorizado_en TIMESTAMP NOT NULL,
    ultimo_decisor_usuario_id UUID,
    motivo_ultima_decision VARCHAR(1000)
);