# Mis mascotas · B-04 a B-06

## Recorrido de la presentación

Usá **Mis mascotas** con el perfil local de demostración de B. El selector aparece únicamente en desarrollo, desde la máquina local y si el servidor ofrece actores de prueba. En una cuenta real la identidad la da la sesión. El catálogo y las fichas publicadas admiten visitas sin cuenta.

1. Elegí **Representante del Refugio A** y abrí **Nube**. Podés editar la descripción y recargar. El alta empieza en privado. Para ofrecer una mascota en adopción, seleccioná el refugio al registrarla.
2. En **Cambiar o retirar fotografía**, elegí JPEG o PNG de hasta 5 000 000 bytes. Una imagen inválida deja la anterior intacta. Guardar una fotografía y publicar son acciones independientes.
3. Pulsá **Publicar mascota**. Abrí **Ver ficha pública** y **Ver catálogo**. Ambas pestañas deben mostrar los mismos datos y la misma foto. El botón **Conocer** abre una ficha pública en otra pestaña.
4. Volvé a la gestión y elegí **Retirar del catálogo**. Al regresar a las pestañas públicas, la ficha indica que ya no está disponible y la tarjeta desaparece. La foto privada y las vacunas se conservan.
5. Elegí **Responsable de Luna** y abrí el expediente. En **Autorizar veterinario**, usá el botón de prueba, elegí **Solo lectura** y concedé. Como **Veterinario de prueba**, usá el identificador de Luna y consultá. Como responsable, revocá con un motivo. Al consultar otra vez como veterinario, el servidor debe denegar el expediente.

## Ejemplos para Ricardo

En la base local de la presentación estos ejemplos dependen del último estado guardado. Cada refugio modifica únicamente los perfiles bajo su custodia.

| Caso | Actor y mascota | Identificador | Resultado público esperado |
| --- | --- | --- | --- |
| Publicada | Refugio B · Coco | 10000000-0000-4000-8000-000000000004 | Ficha y fotografía disponibles |
| Privada | Responsable de Luna · Luna | 10000000-0000-4000-8000-000000000001 | Fuera del catálogo. Ficha y fotografía públicas devuelven 404 |
| Retirada | Refugio A · Nube tras retirarla | 10000000-0000-4000-8000-000000000003 | Igual que una privada para visitantes. El refugio puede volver a publicarla |

En una base de demostración nueva, publicá a Coco con el Refugio B y ensayá publicar y retirar a Nube con el A. La aplicación conserva el estado previo al reiniciar. No reescribe publicaciones ni reemplaza fotos que ya existan.

## Conexiones del equipo

- **B** mantiene el contrato en `contratos/mascotas.openapi.json`. La migración V21 incorpora la descripción opcional de hasta 500 caracteres. Omitir el campo al editar conserva el texto. Enviar una cadena vacía lo borra. Las bases anteriores conservan sus datos. No editen migraciones aplicadas.
- **D** puede consumir `GET /api/v1/catalogo/mascotas`, `GET /api/v1/mascotas/{id}/publica` y la ruta pública indicada en `fotoUrl`. La ficha web usa `/catalogo/{id}`. Nunca se debe usar el perfil privado como respaldo. Antes de crear una solicitud, el servidor de D debe exigir una cuenta autenticada y volver a validar `MascotasParaAdopciones.esPublicable(id)` dentro de la operación de escritura. Si devuelve falso, debe rechazarla. El envío de solicitudes y el contacto corresponden a D.
- **A** proporciona la sesión y las organizaciones que el usuario puede administrar ahora. Para cuentas reales hace falta vincular el refugio aprobado a su representante y resolver `AmbitosMascotas.organizacionesAdministrables` y `nombreOrganizacionActiva`. Sin la confirmación del padrón, B deniega la publicación. La clínica real requiere `AccesoClinico`, incluido el rol veterinario y la auditoría. El selector de prueba no concede permisos reales.
- **C** mantiene su consulta de extravíos separada. Una publicación de adopción no abre ni cierra un reporte de extravío.

## Entorno

En esta PC se usó PostgreSQL de Docker en 55432, la configuración local **PetMatchCR B demo** de IntelliJ con Java 21 en 8083 y Angular en [Mis mascotas](http://localhost:4200/mascotas). En el frontend el comando habitual es `npm run start:local` con Node 20.11.1. Para el backend usá los perfiles `local,demo-b01` y la configuración de base descrita en [Validación de B](VALIDACION_B02_B03.md). Nunca compartás archivos .env.

Al integrar las ramas de A y C revisen antes el orden de sus migraciones pendientes, especialmente las versiones anteriores a V21. Ensayen la combinación en un esquema de integración nuevo antes de aplicarla a una base existente. Conserven los historiales de Flyway y los volúmenes.
