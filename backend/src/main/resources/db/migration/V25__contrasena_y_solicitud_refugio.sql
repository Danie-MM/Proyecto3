-- Autora: Daniela Morales
-- Version 01
-- Registro con contrasena y solicitud de refugio.

ALTER TABLE usuarios
    ADD COLUMN contrasena_hash VARCHAR(255),
    ADD COLUMN estado_solicitud_refugio VARCHAR(15),
    ADD CONSTRAINT chk_estado_solicitud_refugio
        CHECK (estado_solicitud_refugio IN ('PENDIENTE', 'APROBADA', 'RECHAZADA'));