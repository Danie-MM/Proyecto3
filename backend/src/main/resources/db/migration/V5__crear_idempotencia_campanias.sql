
CREATE TABLE campania_idempotencias (
                                        actor_id UUID NOT NULL,
                                        clave_idempotencia VARCHAR(128) NOT NULL,
                                        huella CHAR(64) NOT NULL,
                                        campania_id UUID,
                                        creado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                        CONSTRAINT pk_campania_idempotencias
                                            PRIMARY KEY (actor_id, clave_idempotencia),

                                        CONSTRAINT fk_campania_idempotencias_campania
                                            FOREIGN KEY (campania_id)
                                                REFERENCES campanias(id)
);

CREATE INDEX idx_campania_idempotencias_campania
    ON campania_idempotencias(campania_id);
