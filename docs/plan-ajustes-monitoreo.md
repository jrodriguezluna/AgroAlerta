# Plan de ajustes de monitoreo

## Alcance

Propuesta para resolver los problemas observados después de integrar el trabajo de Persona B. Las decisiones de comportamiento están acordadas en la sección final; este documento no modifica la lógica de la app ni del backend.

## Diagnóstico del comportamiento actual

| Tema | Comportamiento observado |
|---|---|
| Registro | El correo tiene restricción de unicidad en la base de datos. El teléfono sólo valida formato, por eso se puede reutilizar. |
| Estado de cuartel | El backend trata sensores en `ERROR` igual que sensores sin datos. Luego excluye `SIN_DATOS` al calcular el estado del cuartel; por eso un sensor en error puede quedar oculto si los demás están normales. |
| Umbrales de sensores | El backend ya calcula `NORMAL`, `PRECAUCION` y `CRITICO`. Un valor fuera de umbral por más de 5 % es crítico; una desviación menor o cercanía de hasta 10 % al límite es precaución. Para el técnico, la UI presenta `PRECAUCION` como “Normal”. |
| Mantención y error | Cualquier estado operativo distinto de `OK` se muestra actualmente como `SIN_DATOS`. Mantención debe seguir así; error necesita distinguirse para que se pueda revisar. |
| Lecturas | Los valores sembrados no cambian solos. Cambian cuando un dispositivo o una prueba envía `POST /api/sensores/:id/lecturas`. La app consulta el backend cada 20 segundos, así que los cambios pueden tardar hasta ese intervalo en aparecer. |
| Estanque | El porcentaje se lee de `predio.estanque_pct`; el seed lo deja en 72 y no existe un proceso que lo actualice. |
| Clima | El backend calcula un promedio de los sensores de temperatura operativos que tienen valor. La tarjeta sólo se llama “Clima”, sin explicar el promedio. |
| Antiheladas | El estado se calcula a partir de las torres. La UI del técnico reutiliza la conversión genérica que oculta `PRECAUCION` como “Normal”, por lo que no expresa “Parcial”. |
| Actuadores | El seed contiene actuadores en falla, mantención o sin respuesta. La UI deshabilita su control y la API responde 409 si se intenta accionarlos. Los actuadores en `ENCENDIDO`/`APAGADO` sí se pueden cambiar; el resto de clientes debería ver el estado actualizado en el siguiente sondeo. |

## Cambios propuestos y responsables

| Cambio | Propuesta | Responsable principal |
|---|---|---|
| Teléfono único | Añadir unicidad de teléfono en PostgreSQL, después de comprobar que no haya duplicados existentes. El backend debe responder 409 con un mensaje específico para teléfono duplicado; la app debe mostrar el mensaje del backend y seguir distinguiendo el correo duplicado. | **A** — `backend/src/schema.sql`, una migración segura, `backend/src/routes/auth.js` y `AuthRepository.kt`. |
| Estados de sensor | Conservar los umbrales existentes. `OK` más valor dentro de rango produce el estado calculado actual; `MANTENCION` produce `SIN_DATOS`; `ERROR` produce estado de revisión (`CRITICO`) incluso si conserva el último valor. Para el técnico: `NORMAL` se muestra “Normal”; `PRECAUCION` y `CRITICO`, “Revisar”; `SIN_DATOS`, “Sin datos”. El supervisor conserva el detalle y los valores. | **A** — `backend/src/services/monitoreo.js`. **B** — `Estados.kt` y `CuartelDetalleScreen.kt`. |
| Estado del cuartel y hogar | Incluir el error operativo en el peor estado del cuartel en vez de descartarlo como falta de datos. La tarjeta de hogar debe reflejar ese resultado como revisión/atención. Mantención o sensores sin lectura no deberían provocar por sí solos un estado crítico. | **A** — cálculo en `backend/src/services/monitoreo.js`. **B** — presentación en `HomeScreen.kt`. |
| Estado del sistema de riego | El contador indica cuántos cuarteles tienen al menos una electroválvula encendida. El estado se calcula sólo con la salud de electroválvulas y bombas: falla = crítico; mantención/sin respuesta = precaución; sólo encendido/apagado = normal; sin actuadores = sin datos. Sensores críticos no afectan esta tarjeta. | **A** — `backend/src/services/monitoreo.js`. |
| Umbrales visibles | Mantener los valores configurados en el seed y mostrarlos como referencia. | **A** — datos/umbrales de `backend/src/seed.js`. **B** — presentación para supervisor y etiquetas para técnico. |
| Lecturas dinámicas | En modo demo, variar cada 10 segundos los sensores operativos con cambios pequeños que conservan la clasificación de umbral; persistir valor e historial en PostgreSQL. Fuera del modo demo, recibir lecturas por el endpoint de dispositivos. | **A** — `backend/src/services/simulacionDemo.js` y `backend/src/routes/sensores.js`. **B** — verificar actualización de las pantallas con el sondeo actual. |
| Ciclo del estanque | Añadir una simulación única en el backend que actualice el porcentaje guardado en `predio`, para que API y todas las apps vean el mismo valor. Como punto de partida para una demo: ciclo triangular entre 30 % y 90 %, en pasos de 5 puntos cada 10 segundos (aprox. 4 minutos por ciclo completo). | **A** — backend y persistencia. **B** — confirmar que el medidor de `HomeScreen.kt` se refresca. |
| Tarjeta de clima | Mantener el cálculo del promedio actual y cambiar la etiqueta de UI a “Temperatura promedio” (opcionalmente indicar que considera sensores operativos). No se necesita un cálculo nuevo para aclarar el dato. | **B** — `HomeScreen.kt`. |
| Estado de antiheladas | Mostrar al técnico “Normal” cuando todas las torres estén disponibles; “Parcial” en amarillo cuando el sistema funcione sólo parcialmente; “Revisar” ante falla; y “Sin datos” cuando no haya torres disponibles. | **A** — cálculo de estado en `backend/src/services/monitoreo.js`. **B** — presentación específica para antiheladas en `HomeScreen.kt`/`Estados.kt`. |
| Actuadores accionables | Para que la demo permita operar todos, dejar los actuadores del seed en `ENCENDIDO` o `APAGADO`. Conservar la protección del backend para estados no accionables y probar el 409 con un estado de falla preparado sólo durante esa prueba. La API sigue usando esos estados y todos los roles siguen leyendo el estado actualizado; sólo el supervisor lo cambia. | **A** — `backend/src/seed.js`; conservar la validación en `backend/src/routes/actuadores.js`. **B** — `CuartelDetalleScreen.kt`, controles y actualización visible para los demás roles. |

## Pruebas de aceptación propuestas

1. Intentar registrar dos usuarios con el mismo correo y dos con el mismo teléfono; cada caso debe mostrar su mensaje específico y no crear una segunda cuenta.
2. Cambiar un sensor de `OK` a `ERROR`: debe indicar “Revisar” para el técnico y hacer que su cuartel y hogar reflejen la revisión aunque los otros sensores estén normales.
3. Cambiar un sensor a `MANTENCION`: debe indicar “Sin datos” y no fingir que el valor anterior sigue siendo una lectura actual.
4. Enviar una lectura dentro del rango, cerca del umbral y fuera del umbral usando `POST /api/sensores/:id/lecturas`; verificar valor, estado, historial y actualización en la app.
5. Observar el estanque durante un ciclo completo; todas las sesiones deben ver el mismo porcentaje y el valor debe persistir en PostgreSQL.
6. Ver que la tarjeta de clima identifica el dato como promedio de temperatura.
7. Probar antiheladas en estados normal, parcial, falla y sin datos; comprobar los textos y colores para técnico y el detalle para supervisor.
8. Cambiar un actuador como supervisor; confirmar que otros clientes ven el nuevo estado en el siguiente sondeo. Preparar un actuador no accionable y comprobar que la API responde 409.

## Decisiones acordadas

1. **Teléfono:** será único y el duplicado devolverá 409 con “Ese teléfono ya está registrado”. Antes de agregar la restricción hay que comprobar duplicados en la base RDS y resolverlos sin borrar datos arbitrariamente.
2. **Ciclo del estanque:** 30–90 %, en pasos de 5 puntos cada 10 segundos (unos 4 minutos por ciclo completo).
3. **Actuadores de demo:** los 12 quedarán operables por defecto en el seed. Se preparará un estado de falla temporal para probar el 409.
4. **Técnico y precaución:** `PRECAUCION` y `CRITICO` se mostrarán como “Revisar”; `NORMAL` como “Normal” y `SIN_DATOS` como “Sin datos”.
