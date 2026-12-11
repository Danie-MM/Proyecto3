ALTER TABLE aportes
ALTER COLUMN monto_crc TYPE NUMERIC(14, 2),
    ADD COLUMN referencia_operacion UUID,
    ADD COLUMN modo VARCHAR(20) NOT NULL DEFAULT 'PRUEBA',
    ADD COLUMN conciliacion_pendiente BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN confirmado_en TIMESTAMP WITH TIME ZONE NULL;

UPDATE aportes
SET referencia_operacion = gen_random_uuid()
WHERE referencia_operacion IS NULL;

ALTER TABLE aportes
    ALTER COLUMN referencia_operacion SET NOT NULL,
    ADD CONSTRAINT uq_aportes_referencia_operacion UNIQUE (referencia_operacion),
    ADD CONSTRAINT chk_aportes_monto_maximo CHECK (monto_crc <= 999999999999.99);