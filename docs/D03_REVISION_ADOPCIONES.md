# D-03: revisión de solicitudes e historial comunicable

Implementación local del [issue D-03](https://github.com/Danie-MM/Proyecto3/issues/14),
conectada a las solicitudes de [D-02](https://github.com/Danie-MM/Proyecto3/issues/13).
El contrato de estas rutas se encuentra en `contratos/openapi.yaml`; complementa
los contratos existentes. La revisión de QA y la integración mediante PR siguen
siendo pasos humanos pendientes: este documento no declara su aprobación.

## Recorrido de pantalla

1. El adoptante entra al catálogo y abre la ficha de una mascota.
2. «Contactar al refugio» abre `/contactar-refugio/{mascotaId}`. Si todavía no tiene
   solicitud, ofrece enviarla mediante el formulario existente. Si ya la tiene,
   consulta su detalle y los cambios comunicables del refugio.
3. El representante entra a «Revisar solicitudes» o al enlace de una organización.
   El panel usa `/api/v1/mascotas/contexto` para ofrecer ámbitos administrables.
4. Puede abrir el detalle, iniciar revisión y aprobar o rechazar con motivo.
5. El adoptante actualiza su seguimiento o abre el detalle desde sus solicitudes.
   El mismo componente de historial muestra los eventos entregados por el servidor.

La comunicación de este alcance se realiza mediante la solicitud, su contacto
autorizado y los motivos de las decisiones. No se inventan teléfonos o correos
del refugio: las organizaciones actuales solo tienen identificador y nombre.
Una solicitud sigue siendo consultable por su titular aunque la mascota salga
del catálogo público.

## Reglas del servidor

| Origen | Operación | Destino |
|---|---|---|
| ENVIADA | Iniciar revisión | EN_REVISION |
| EN_REVISION | Aprobar | APROBADA |
| EN_REVISION | Rechazar con motivo no vacío | RECHAZADA |

Las demás transiciones ordinarias reciben 409. APROBADA tampoco permite otra
decisión. CANCELADA, RECHAZADA, FORMALIZADA y CERRADA_POR_INDISPONIBILIDAD no admiten
revisión ni decisión. Aprobar conserva responsable, organización y disponibilidad
de la mascota; no formaliza ni reserva una adopción.

Cada escritura vuelve a consultar el ámbito vigente de A. Los bloqueos mantienen
estables organización, miembro y usuario mientras se decide; una revocación
concurrente se revalida tras obtener el bloqueo. Después se bloquea la mascota
con el mismo mecanismo usado por B y finalmente la solicitud. El orden es
permiso → mascota → solicitud. La versión JPA se incrementa con `saveAndFlush`.

Estado, evento y auditoría común se confirman en una sola transacción. Un fallo
revierte las tres escrituras. Actor y fecha proceden del servidor. El historial
público autorizado omite UUID de actores, referencias de adopción, detalles de
corrección y eventos internos de corrección; la tabla conserva la trazabilidad.
La ruta anterior `/eventos` conserva el acceso con esa misma proyección segura.

El adoptante conserva exclusividad para editar o cancelar su propia solicitud.
Ampliar la lectura al representante no le concede esas operaciones.

## Conflictos y privacidad

- 400: versión inválida, decisión fuera del conjunto permitido o rechazo sin motivo.
- 401: sesión ausente o identidad no vigente.
- 403: token CSRF ausente o inválido.
- 404: solicitud u organización inexistente, ajena o permiso revocado.
- 409: versión obsoleta, transición no permitida o mascota ya no disponible/en otro ámbito.

Los errores conservan el formato común `codigo`, `mensaje`, `erroresCampos` y
`trazaId`. El panel bloquea nuevas decisiones tras un 409 hasta que la persona
actualice el detalle; no reintenta silenciosamente una decisión con otra versión.
Ante pérdida de acceso retira de la pantalla el detalle, el contacto y el historial.

## Migraciones y entorno

`V30__revision_solicitudes_adopcion.sql` agrega el índice del panel y una condición
de motivo para nuevos rechazos. Normaliza los nombres antiguos del estado y la
acción de cierre. No cambia el contenido de las migraciones ya existentes.

Se verificaron las migraciones desde una base de esquema vacía en
`pruebas_d03_20261211_a73b`, dentro del PostgreSQL local. No se ejecutó Flyway
contra `integracion_abc`, `public` ni `demo_b01` para esta entrega.

## Pruebas reproducibles

Con PostgreSQL disponible y las variables DB_URL, DB_USERNAME y DB_PASSWORD
configuradas para la base local de pruebas, desde `backend`:

```powershell
$env:TEST_DB_SCHEMA = 'pruebas_d03_revision'
mvn -o '-Dtest=RevisionSolicitudAdopcionIntegrationTest,B01MascotasIntegrationTest,PublicacionIntegrationTest,AuditoriaAdopcionTest,CrearMascotaSolicitudTest' test
```

Usar un nombre de esquema que comience con `pruebas_`. La prueba rechaza otros
esquemas antes de insertar sus fixtures. El esquema de integración de la aplicación
no debe usarse como TEST_DB_SCHEMA.

Desde `frontend`, con Edge o Chrome instalado:

```powershell
$env:CHROME_BIN = 'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
node node_modules/@angular/cli/bin/ng.js test --watch=false --browsers=ChromeHeadlessDocker --include='**/adopciones/**/*.spec.ts' --progress=false
node node_modules/@angular/cli/bin/ng.js build --configuration development
```

Los fixtures del test de D-03 crean cuentas con correos `UUID@example.test`, dos
organizaciones, un representante con permiso persistido en cada ámbito y mascotas
disponibles. Los estados terminales se preparan directamente en SQL como fixtures,
sin depender de una formalización todavía no implementada. Solo la traducción de
la identidad de la sesión se controla en el test: permisos, organizaciones,
solicitudes, eventos, auditoría, versiones y bloqueos usan PostgreSQL real.

## Evidencia ejecutada el 11 de diciembre de 2026

| Comprobación | Resultado |
|---|---|
| Compilación Java y compilación de todas las clases de prueba | Correcta |
| D-03: integración HTTP y PostgreSQL | 18 casos, 0 fallos, 0 errores |
| D-03 y regresión relacionada de mascotas/publicación/auditoría/DTO | 120 casos, 0 fallos, 0 errores |
| Angular: catálogo, detalle, formulario, panel, CSRF e historial | 11 casos correctos en Edge headless |
| Compilación Angular de desarrollo y producción | Correcta; producción avisa 459,01 kB frente al umbral orientativo de 450 kB |
| OpenAPI: sintaxis YAML y referencias internas | 6 rutas y 43 referencias válidas |

El caso válido crea ENVIADA por HTTP, inicia revisión con versión 0 y aprueba con
versión 1. El titular lee APROBADA, versión 2 y tres eventos. PostgreSQL conserva
el responsable y DISPONIBLE; registra al representante como último decisor y
una entrada de auditoría común.

El rechazo vacío devuelve 400 y conserva los dos eventos anteriores. Un rechazo
motivado devuelve 200 y el titular recibe el texto recortado en su historial.
Dos decisiones simultáneas desde versión 1 devuelven 200 y 409: queda una sola
decisión, tres eventos y una auditoría. Una revocación concurrente del miembro
hace esperar y posteriormente rechazar la decisión con 404 sin agregar eventos.
Se comprueban también ámbitos ajenos, CSRF, disponibilidad cambiada, versiones
obsoletas, estados concluidos, privacidad del historial y rollback de auditoría.

Las pruebas de Angular verifican el enlace del botón, el formulario con datos
públicos, la consulta del historial, la retirada de información ante revocación,
el bloqueo de decisiones después de 409 y las cabeceras CSRF. Usan respuestas HTTP
controladas; no se presentan como una prueba de navegador completo con login real.

## Revisión pendiente

La suite completa del repositorio y el recorrido manual con login real de A no
se declaran verificados por estos resultados. QA o su suplente debe revisar los
cambios y ejecutar el recorrido de pantalla antes de aprobar el PR hacia develop.
No se modifica el historial de Flyway de la aplicación para ocultar diferencias.
