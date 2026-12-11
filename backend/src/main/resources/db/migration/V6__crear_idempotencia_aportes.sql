CREATE TABLE aporte_idempotencias (
                                      actor_id UUID NOT NULL,
                                      clave_idempotencia VARCHAR(128) NOT NULL,
                                      huella CHAR(64) NOT NULL,
                                      aporte_id UUID,
                                      creado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                      CONSTRAINT pk_aporte_idempotencias
                                          PRIMARY KEY (actor_id, clave_idempotencia),

                                      CONSTRAINT fk_aporte_idempotencias_aporte
                                          FOREIGN KEY (aporte_id) REFERENCES aportes(id)
);

CREATE INDEX idx_aporte_idempotencias_aporte
    ON aporte_idempotencias(aporte_id);