CREATE TABLE aportes (
                         id UUID PRIMARY KEY,
                         organizacion_id UUID NOT NULL,
                         campania_id UUID NULL,
                         donante_id UUID NOT NULL,
                         monto_crc NUMERIC(12, 2) NOT NULL,
                         moneda VARCHAR(3) NOT NULL DEFAULT 'CRC',
                         estado VARCHAR(20) NOT NULL,
                         mensaje VARCHAR(500) NULL,
                         creado_en TIMESTAMP WITH TIME ZONE NOT NULL,
                         version BIGINT NOT NULL DEFAULT 0,

                         CONSTRAINT fk_aportes_campania FOREIGN KEY (campania_id) REFERENCES campanias(id),
                         CONSTRAINT chk_aportes_monto_positivo CHECK (monto_crc > 0),
                         CONSTRAINT chk_aportes_moneda_crc CHECK (moneda = 'CRC')
);

CREATE INDEX idx_aportes_organizacion ON aportes(organizacion_id);
CREATE INDEX idx_aportes_campania ON aportes(campania_id);
CREATE INDEX idx_aportes_donante ON aportes(donante_id);