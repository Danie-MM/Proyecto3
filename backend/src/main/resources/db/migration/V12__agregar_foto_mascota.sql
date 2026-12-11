ALTER TABLE mascota
    ADD COLUMN IF NOT EXISTS foto_url VARCHAR(2048);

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
    OUT p_id uuid
) LANGUAGE plpgsql AS $$
DECLARE
    v_nombre text := regexp_replace(p_nombre, '^[[:space:]]+|[[:space:]]+$', '', 'g');
    v_huella text;
    v_operacion mascota_operacion_idempotente%ROWTYPE;
BEGIN
    IF p_actor IS NULL OR p_clave IS NULL THEN
        RAISE EXCEPTION 'Falta el actor o la clave de la operación.' USING ERRCODE = 'P0400';
    END IF;
    IF p_organizacion IS NOT NULL AND NOT COALESCE(p_organizacion = ANY(p_organizaciones), false) THEN
        RAISE EXCEPTION 'No encontramos una organización autorizada.' USING ERRCODE = 'P0404';
    END IF;
    -- El orden de los comportamientos no cambia la intención de la solicitud.
    v_huella := encode(sha256(convert_to(
            (
                jsonb_build_object(
                        'nombre', v_nombre,
                        'especie', p_especie,
                        'edad', p_edad,
                        'tamano', p_tamano,
                        'energia', p_energia,
                        'etiquetas', ARRAY(
                                SELECT x FROM unnest(p_etiquetas) x ORDER BY x
                                     ),
                        'organizacion', p_organizacion
                )
                    || CASE
                           WHEN p_foto_url IS NULL THEN '{}'::jsonb
                           ELSE jsonb_build_object('fotoUrl', p_foto_url)
                    END
                )::text,
            'UTF8'
                              )), 'hex');
    INSERT INTO mascota_operacion_idempotente(actor_usuario_id, operacion, clave, huella_solicitud)
    VALUES (p_actor, 'MASCOTA_CREAR', p_clave, v_huella) ON CONFLICT DO NOTHING;
    SELECT * INTO v_operacion FROM mascota_operacion_idempotente
    WHERE actor_usuario_id = p_actor AND operacion = 'MASCOTA_CREAR' AND clave = p_clave FOR UPDATE;
    IF v_operacion.recurso_id IS NOT NULL THEN
        -- Repetir una petición no permite recuperar un objeto cuyo permiso se perdió.
        PERFORM 1 FROM mascota m WHERE m.id = v_operacion.recurso_id
                                   AND b_mascota_autorizada_pr(m.responsable_usuario_id, m.organizacion_id, p_actor, p_organizaciones);
        IF NOT FOUND THEN
            RAISE EXCEPTION 'No encontramos esa mascota.' USING ERRCODE = 'P0404';
        END IF;
        IF v_operacion.huella_solicitud <> v_huella THEN
            RAISE EXCEPTION 'La clave ya fue usada con otros datos.' USING ERRCODE = 'P0410';
        END IF;
        p_id := v_operacion.recurso_id;
        RETURN;
    END IF;
    CALL b_validar_perfil_mascota_pr(v_nombre, p_especie, p_edad, p_tamano, p_energia, p_etiquetas, NULL);
    INSERT INTO mascota (
        responsable_usuario_id, organizacion_id, nombre,
        especie, edad_estimada_meses, tamano, energia, foto_url
    )
    VALUES (
               p_actor, p_organizacion, v_nombre,
               p_especie, p_edad, p_tamano, p_energia, p_foto_url
           )
    RETURNING id INTO p_id;
    INSERT INTO mascota_comportamiento(mascota_id, etiqueta_id)
    SELECT p_id, x FROM unnest(p_etiquetas) x;
    UPDATE mascota_operacion_idempotente SET recurso_id = p_id WHERE id = v_operacion.id;
END;
$$;