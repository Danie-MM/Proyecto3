CREATE TABLE evento_solicitud_adopcion (
                                           id UUID PRIMARY KEY,

                                           creado_en TIMESTAMP WITH TIME ZONE NOT NULL
                                               DEFAULT CURRENT_TIMESTAMP,

                                           solicitud_adopcion_id UUID NOT NULL,
                                           adopcion_id UUID,
                                           actor_usuario_id UUID NOT NULL,

                                           accion VARCHAR(255) NOT NULL,
                                           estado_anterior VARCHAR(255),
                                           estado_nuevo VARCHAR(255) NOT NULL,

                                           motivo VARCHAR(1000),

                                           version_anterior INTEGER,
                                           version_nueva INTEGER NOT NULL,

                                           detalle_correccion JSONB,

                                           CONSTRAINT fk_evento_solicitud
                                               FOREIGN KEY (solicitud_adopcion_id)
                                                   REFERENCES solicitud_adopcion (solicitud_adopcion_id),

                                           CONSTRAINT fk_evento_actor
                                               FOREIGN KEY (actor_usuario_id)
                                                   REFERENCES usuarios (id_publico),

                                           CONSTRAINT ck_evento_version_anterior
                                               CHECK (version_anterior IS NULL OR version_anterior >= 0),

                                           CONSTRAINT ck_evento_version_nueva
                                               CHECK (version_nueva >= 0),

                                           CONSTRAINT ck_evento_detalle_correccion
                                               CHECK (
                                                   detalle_correccion IS NULL
                                                       OR accion = 'CORRECCION_ADOPCION'
                                                   )
);

CREATE INDEX ix_evento_solicitud_fecha
    ON evento_solicitud_adopcion (
                                  solicitud_adopcion_id,
                                  creado_en,
                                  id
        );