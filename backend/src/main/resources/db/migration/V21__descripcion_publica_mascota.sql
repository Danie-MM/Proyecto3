-- B-04. Los perfiles previos siguen sin descripción. Los textos son públicos
-- únicamente cuando el perfil cumple las mismas reglas de publicación que la foto.
ALTER TABLE mascota ADD COLUMN descripcion varchar(500) NOT NULL DEFAULT '';

-- La descripción forma parte del alta idempotente. Un reintento después de editar
-- devuelve el perfil vigente y nunca restaura la descripción de la primera alta.
CREATE PROCEDURE create_mascota_privada_pr(
    IN p_actor uuid, IN p_organizaciones uuid[], IN p_clave uuid,
    IN p_nombre text, IN p_especie text, IN p_edad integer, IN p_tamano text,
    IN p_energia text, IN p_etiquetas uuid[], IN p_organizacion uuid, IN p_descripcion text, OUT p_id uuid
) LANGUAGE plpgsql AS $$
DECLARE
    v_nombre text := regexp_replace(p_nombre, '^[[:space:]]+|[[:space:]]+$', '', 'g');
    v_descripcion text := COALESCE(btrim(p_descripcion), '');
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
    v_huella := encode(sha256(convert_to(jsonb_build_object(
        'nombre', v_nombre, 'especie', p_especie, 'edad', p_edad, 'tamano', p_tamano,
        'energia', p_energia, 'etiquetas', ARRAY(SELECT x FROM unnest(p_etiquetas) x ORDER BY x),
        'organizacion', p_organizacion
    )::text, 'UTF8')), 'hex');
    -- Conservar la huella histórica de las altas sin descripción.
    IF v_descripcion <> '' THEN
        v_huella := encode(sha256(convert_to(v_huella || ':' || v_descripcion, 'UTF8')), 'hex');
    END IF;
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
    INSERT INTO mascota(responsable_usuario_id, organizacion_id, nombre, especie, edad_estimada_meses, tamano, energia, descripcion)
    VALUES (p_actor, p_organizacion, v_nombre, p_especie, p_edad, p_tamano, p_energia, v_descripcion)
    RETURNING id INTO p_id;
    INSERT INTO mascota_comportamiento(mascota_id, etiqueta_id)
        SELECT p_id, x FROM unnest(p_etiquetas) x;
    UPDATE mascota_operacion_idempotente SET recurso_id = p_id WHERE id = v_operacion.id;
END;
$$;

-- Los clientes anteriores mantienen la misma firma y la misma huella.
CREATE OR REPLACE PROCEDURE create_mascota_privada_pr(
    IN p_actor uuid, IN p_organizaciones uuid[], IN p_clave uuid,
    IN p_nombre text, IN p_especie text, IN p_edad integer, IN p_tamano text,
    IN p_energia text, IN p_etiquetas uuid[], IN p_organizacion uuid, OUT p_id uuid
) LANGUAGE plpgsql AS $$
BEGIN
    CALL create_mascota_privada_pr(p_actor, p_organizaciones, p_clave, p_nombre, p_especie,
                                  p_edad, p_tamano, p_energia, p_etiquetas, p_organizacion, NULL, p_id);
END;
$$;

-- El procedimiento de V6 verifica actor, bloqueo, versión y etiquetas. La segunda
-- escritura usa el mismo bloqueo y la misma transacción, sin incrementar dos veces.
CREATE PROCEDURE update_mascota_privada_pr(
    IN p_id uuid, IN p_actor uuid, IN p_organizaciones uuid[], IN p_nombre text,
    IN p_especie text, IN p_edad integer, IN p_tamano text, IN p_energia text,
    IN p_etiquetas uuid[], IN p_version integer, IN p_descripcion text, OUT p_resultado uuid
) LANGUAGE plpgsql AS $$
BEGIN
    CALL update_mascota_privada_pr(p_id, p_actor, p_organizaciones, p_nombre, p_especie,
                                   p_edad, p_tamano, p_energia, p_etiquetas, p_version, p_resultado);
    -- Si un cliente anterior omite el campo se conserva el texto. Para quitarlo envía ''.
    IF p_descripcion IS NOT NULL THEN
        UPDATE mascota SET descripcion = btrim(p_descripcion) WHERE id = p_resultado;
    END IF;
END;
$$;
