-- RF-28: Registro de operaciones sensibles.
-- Autor: Daniela Morales
-- Version: 1.0

CREATE TABLE evento_auditoria (
    id UUID NOT NULL DEFAULT gen_random_uuid(),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor_usuario_id UUID,
    tipo_actor VARCHAR(40) NOT NULL,
    tipo_evento VARCHAR(80) NOT NULL,
    recurso_tipo VARCHAR(80) NOT NULL,
    recurso_id UUID,
    resultado VARCHAR(40) NOT NULL,
    traza_id UUID NOT NULL,
    resumen_seguro VARCHAR(500),

    CONSTRAINT pk_evento_auditoria
        PRIMARY KEY (id),

    CONSTRAINT fk_evento_auditoria_usuario
        FOREIGN KEY (actor_usuario_id)
        REFERENCES usuarios(id_publico),

    CONSTRAINT chk_evento_auditoria_tipo_actor
        CHECK (tipo_actor IN ('USUARIO', 'SISTEMA', 'ANONIMO')),

    CONSTRAINT chk_evento_auditoria_resultado
        CHECK (resultado IN ('EXITO', 'RECHAZADO', 'ERROR')),

    CONSTRAINT chk_evento_auditoria_actor
        CHECK (
            (tipo_actor = 'USUARIO' AND actor_usuario_id IS NOT NULL)
            OR
            (tipo_actor IN ('SISTEMA', 'ANONIMO')
                AND actor_usuario_id IS NULL)
        )
);

-- Indices para las consultas de auditoria.

CREATE INDEX idx_evento_auditoria_creado_en
    ON evento_auditoria(creado_en);

CREATE INDEX idx_evento_auditoria_tipo_evento
    ON evento_auditoria(tipo_evento);

CREATE INDEX idx_evento_auditoria_recurso
    ON evento_auditoria(recurso_tipo, recurso_id);

CREATE INDEX idx_evento_auditoria_actor_usuario_id
    ON evento_auditoria(actor_usuario_id);

CREATE INDEX idx_evento_auditoria_traza_id
    ON evento_auditoria(traza_id);
-- Procedimiento para registrar eventos.
CREATE PROCEDURE registrar_evento_auditoria(
    p_actor_usuario_id UUID,
    p_tipo_actor VARCHAR,
    p_tipo_evento VARCHAR,
    p_recurso_tipo VARCHAR,
    p_recurso_id UUID,
    p_resultado VARCHAR,
    p_traza_id UUID,
    p_resumen_seguro VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO evento_auditoria (
        actor_usuario_id, tipo_actor, tipo_evento, recurso_tipo,
        recurso_id, resultado, traza_id, resumen_seguro
    ) VALUES (
        p_actor_usuario_id, p_tipo_actor, p_tipo_evento, p_recurso_tipo,
        p_recurso_id, p_resultado, p_traza_id, p_resumen_seguro
    );
END;
$$;

-- Proteccion de los registros de auditoria.
CREATE FUNCTION proteger_evento_auditoria()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Los eventos de auditoria no se pueden modificar ni eliminar.';
END;
$$;

CREATE TRIGGER trg_proteger_evento_auditoria
BEFORE UPDATE OR DELETE OR TRUNCATE
ON evento_auditoria
FOR EACH STATEMENT
EXECUTE FUNCTION proteger_evento_auditoria();

-- Consulta de eventos con filtros opcionales.
CREATE FUNCTION consultar_eventos_auditoria(
    p_fecha_inicio TIMESTAMPTZ,
    p_fecha_fin TIMESTAMPTZ,
    p_tipo_evento VARCHAR,
    p_recurso_tipo VARCHAR,
    p_recurso_id UUID,
    p_limite INTEGER,
    p_desplazamiento INTEGER
)
RETURNS SETOF evento_auditoria
LANGUAGE sql
STABLE
AS $$
    SELECT * FROM evento_auditoria e
    WHERE (p_fecha_inicio IS NULL OR e.creado_en >= p_fecha_inicio)
      AND (p_fecha_fin IS NULL OR e.creado_en <= p_fecha_fin)
      AND (p_tipo_evento IS NULL OR e.tipo_evento = p_tipo_evento)
      AND (p_recurso_tipo IS NULL OR e.recurso_tipo = p_recurso_tipo)
      AND (p_recurso_id IS NULL OR e.recurso_id = p_recurso_id)
    ORDER BY e.creado_en DESC, e.id DESC
    LIMIT p_limite OFFSET p_desplazamiento;
$$;
