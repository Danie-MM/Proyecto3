# Revisar solicitudes por organización y comunicar decisiones al adoptante

Las solicitudes enviadas ya se guardaban, pero el refugio no podía iniciar revisión
ni decidir. Este cambio conecta el panel del representante con los registros de
D-02 y muestra al adoptante un historial comunicable desde sus solicitudes y desde
«Contactar al refugio» en la ficha del catálogo.

## Comportamiento

- ENVIADA → EN_REVISION → APROBADA o RECHAZADA; el rechazo exige motivo.
- Permiso vigente, disponibilidad y versión comprobados en el servidor bajo bloqueo.
- Decisión, evento y auditoría común atómicos; conflictos 409 sin sobrescritura.
- Lectura solo para titular o representante vigente; ámbitos ajenos y revocación devuelven 404.
- Aprobar no formaliza, no transfiere y no cambia disponibilidad.
- Historial comunicable sin identificadores de actores ni detalles internos.

## Validación ejecutada

- 120 pruebas backend correctas; incluye 18 casos D-03 con PostgreSQL real.
- 11 pruebas frontend de adopciones correctas en Edge headless.
- Compilaciones Java y Angular de desarrollo correctas.
- OpenAPI: 6 rutas y 43 referencias internas válidas.
- Migraciones comprobadas en el esquema independiente `pruebas_d03_20261211_a73b`.

Casos, comandos, fixtures ficticios y límites de las verificaciones:
`docs/D03_REVISION_ADOPCIONES.md`.

## Integración

Incluye V30 y el contrato `contratos/openapi.yaml`. Se corrigen además los imports
faltantes y los marcadores de conflicto heredados del catálogo que impedían compilar
esta copia, y se adaptan sus pruebas al flujo actualmente usado por esa pantalla.

Pendientes externos: revisión de QA/suplente y recorrido manual con login real.
No se declara aprobación ni integración en develop. Esta descripción está preparada
para un PR borrador; crearla no publica ni autoaprueba el cambio.

Refs: #14, #13.
