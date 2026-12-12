-- B-04. Agrega la descripción sin eliminar las fotos existentes.
ALTER TABLE mascota
    ADD COLUMN descripcion varchar(500) NOT NULL DEFAULT '';

-- Alta completa con foto y descripción.
-- El orden final coincide con MascotaRepository:
-- organizacionId, fotoUrl, descripcion, identificador de salida.
CREATE PROCEDURE create_mascota_privada_pr(
    IN p_actor uuid,
    IN p_organizaciones uuid[],
    IN p_clave uuid,
    IN p_nombre text,
    IN p_especie text,
    IN p_edad integer,
    IN p_tamano text,
    IN p_energia text,
    IN p_etiquetas uuid[],
    IN p_organizacion uuid,
    IN p_foto_url text,
    IN p_descripcion text,
    OUT p_id uuid
)
    LANGUAGE plpgsql AS $$
DECLARE
v_nombre text := regexp_replace(
        p_nombre,
        '^[[:space:]]+|[[:space:]]+$',
        '',
        'g'
    );
    v_descripcion text := COALESCE(btrim(p_descripcion), '');
    v_huella text;
    v_operacion mascota_operacion_idempotente%ROWTYPE;
BEGIN
    IF p_actor IS NULL OR p_clave IS NULL THEN
        RAISE EXCEPTION 'Falta el actor o la clave de la operación.'
            USING ERRCODE = 'P0400';
END IF;

    IF p_organizacion IS NOT NULL
       AND NOT COALESCE(
           p_organizacion = ANY(p_organizaciones),
           false
       ) THEN
        RAISE EXCEPTION 'No encontramos una organización autorizada.'
            USING ERRCODE = 'P0404';
END IF;

    -- Conserva la huella de V6 cuando no hay foto.
    -- Si hay foto, utiliza el mismo cálculo que V12.
    -- El orden de las etiquetas no cambia la solicitud.
    v_huella := encode(
        sha256(
            convert_to(
                (
                    jsonb_build_object(
                        'nombre', v_nombre,
                        'especie', p_especie,
                        'edad', p_edad,
                        'tamano', p_tamano,
                        'energia', p_energia,
                        'etiquetas', ARRAY(
                            SELECT x
                            FROM unnest(p_etiquetas) x
                            ORDER BY x
                        ),
                        'organizacion', p_organizacion
                    )
                    || CASE
                        WHEN p_foto_url IS NULL THEN '{}'::jsonb
                        ELSE jsonb_build_object('fotoUrl', p_foto_url)
                    END
                )::text,
                'UTF8'
            )
        ),
        'hex'
    );

    -- Una descripción vacía conserva la huella histórica.
    -- Una descripción con contenido también forma parte de la solicitud.
    IF v_descripcion <> '' THEN
        v_huella := encode(
            sha256(
                convert_to(
                    v_huella || ':' || v_descripcion,
                    'UTF8'
                )
            ),
            'hex'
        );
END IF;

INSERT INTO mascota_operacion_idempotente(
    actor_usuario_id,
    operacion,
    clave,
    huella_solicitud
)
VALUES (
           p_actor,
           'MASCOTA_CREAR',
           p_clave,
           v_huella
       )
    ON CONFLICT DO NOTHING;

SELECT *
INTO v_operacion
FROM mascota_operacion_idempotente
WHERE actor_usuario_id = p_actor
  AND operacion = 'MASCOTA_CREAR'
  AND clave = p_clave
    FOR UPDATE;

IF v_operacion.recurso_id IS NOT NULL THEN
        -- Un reintento vuelve a comprobar el acceso.
        PERFORM 1
        FROM mascota m
        WHERE m.id = v_operacion.recurso_id
          AND b_mascota_autorizada_pr(
              m.responsable_usuario_id,
              m.organizacion_id,
              p_actor,
              p_organizaciones
          );

        IF NOT FOUND THEN
            RAISE EXCEPTION 'No encontramos esa mascota.'
                USING ERRCODE = 'P0404';
END IF;

        IF v_operacion.huella_solicitud <> v_huella THEN
            RAISE EXCEPTION 'La clave ya fue usada con otros datos.'
                USING ERRCODE = 'P0410';
END IF;

        -- No sobrescribe la foto ni la descripción actuales.
        p_id := v_operacion.recurso_id;
        RETURN;
END IF;

CALL b_validar_perfil_mascota_pr(
        v_nombre,
        p_especie,
        p_edad,
        p_tamano,
        p_energia,
        p_etiquetas,
        NULL
    );

INSERT INTO mascota(
    responsable_usuario_id,
    organizacion_id,
    nombre,
    especie,
    edad_estimada_meses,
    tamano,
    energia,
    foto_url,
    descripcion
)
VALUES (
           p_actor,
           p_organizacion,
           v_nombre,
           p_especie,
           p_edad,
           p_tamano,
           p_energia,
           p_foto_url,
           v_descripcion
       )
    RETURNING id INTO p_id;

INSERT INTO mascota_comportamiento(
    mascota_id,
    etiqueta_id
)
SELECT p_id, x
FROM unnest(p_etiquetas) x;

UPDATE mascota_operacion_idempotente
SET recurso_id = p_id
WHERE id = v_operacion.id;
END;
$$;

-- Compatibilidad con V12: recibe foto y omite descripción.
-- Reemplaza el procedimiento existente sin cambiar su firma.
CREATE OR REPLACE PROCEDURE create_mascota_privada_pr(
    IN p_actor uuid,
    IN p_organizaciones uuid[],
    IN p_clave uuid,
    IN p_nombre text,
    IN p_especie text,
    IN p_edad integer,
    IN p_tamano text,
    IN p_energia text,
    IN p_etiquetas uuid[],
    IN p_organizacion uuid,
    IN p_foto_url text,
    OUT p_id uuid
)
LANGUAGE plpgsql AS $$
BEGIN
CALL create_mascota_privada_pr(
        p_actor,
        p_organizaciones,
        p_clave,
        p_nombre,
        p_especie,
        p_edad,
        p_tamano,
        p_energia,
        p_etiquetas,
        p_organizacion,
        p_foto_url,
        NULL::text,
        p_id
    );
END;
$$;

-- Compatibilidad con V6: omite foto y descripción.
CREATE OR REPLACE PROCEDURE create_mascota_privada_pr(
    IN p_actor uuid,
    IN p_organizaciones uuid[],
    IN p_clave uuid,
    IN p_nombre text,
    IN p_especie text,
    IN p_edad integer,
    IN p_tamano text,
    IN p_energia text,
    IN p_etiquetas uuid[],
    IN p_organizacion uuid,
    OUT p_id uuid
)
LANGUAGE plpgsql AS $$
BEGIN
CALL create_mascota_privada_pr(
        p_actor,
        p_organizaciones,
        p_clave,
        p_nombre,
        p_especie,
        p_edad,
        p_tamano,
        p_energia,
        p_etiquetas,
        p_organizacion,
        NULL::text,
        NULL::text,
        p_id
    );
END;
$$;

-- Edición con descripción.
-- El procedimiento original de V6 comprueba permisos,
-- bloqueo, versión y etiquetas.
-- La foto existente se conserva.
CREATE PROCEDURE update_mascota_privada_pr(
    IN p_id uuid,
    IN p_actor uuid,
    IN p_organizaciones uuid[],
    IN p_nombre text,
    IN p_especie text,
    IN p_edad integer,
    IN p_tamano text,
    IN p_energia text,
    IN p_etiquetas uuid[],
    IN p_version integer,
    IN p_descripcion text,
    OUT p_resultado uuid
)
    LANGUAGE plpgsql AS $$
BEGIN
CALL update_mascota_privada_pr(
        p_id,
        p_actor,
        p_organizaciones,
        p_nombre,
        p_especie,
        p_edad,
        p_tamano,
        p_energia,
        p_etiquetas,
        p_version,
        p_resultado
    );

-- NULL conserva la descripción actual.
-- Una cadena vacía permite quitarla.
IF p_descripcion IS NOT NULL THEN
UPDATE mascota
SET descripcion = btrim(p_descripcion)
WHERE id = p_resultado;
END IF;
END;
$$;