# AgroAlerta

App Android para el ramo Desarrollo de Aplicaciones Móviles. Permite ver el estado de un predio agrícola y sus alertas desde el celular. Los datos de monitoreo son ficticios.

## Pantallas

- **Login**: inicio de sesión con correo y contraseña.
- **Registro**: crea una cuenta nueva indicando nombre, correo, teléfono y rol.
- **Principal**: tiene una barra inferior con cuatro secciones:
  - Inicio: estado general del predio y sus sistemas.
  - Cuarteles: lista de cuarteles y detalle con sensores.
  - Equipos: estado de válvulas, bombas y anti-heladas.
  - Alertas: alertas activas e historial, con detalle.
- **Perfil**: datos del usuario y cerrar sesión.

La información que se muestra cambia según el rol (Técnico o Supervisor). Solo el Supervisor puede marcar una alerta como revisada.

## Tecnologías

- Kotlin
- Jetpack Compose y Material 3 (Scaffold, TopAppBar, NavigationBar)
- Navigation Compose
- Retrofit para comunicarse con el backend
- DataStore Preferences para guardar la sesión
- ViewModel y StateFlow (MVVM)

## Cómo ejecutarlo

1. Clonar el repositorio.
2. Abrirlo en Android Studio y esperar el Gradle Sync.
3. Ejecutarlo en un emulador o celular con Android 7.0 (API 24) o superior.

## Backend y PostgreSQL/RDS

Requiere Node.js 20 o superior y una instancia PostgreSQL accesible (por ejemplo, AWS RDS). Antes de iniciar la API:

1. Crea una base de datos PostgreSQL en RDS. En el grupo de seguridad permite el puerto `5432` solo desde la IP/red que ejecutará el backend; no la expongas a todo Internet.
2. Desde `backend/`, instala dependencias con `npm install`.
3. Copia `.env.example` a `.env` y configura `DATABASE_URL` con el endpoint, usuario, contraseña y nombre de la base ya creada. Completa también `JWT_SECRET` y `API_KEY_DISPOSITIVOS`. No compartas ni subas `.env` al repositorio.
   ```text
   DATABASE_URL=postgres://USUARIO:CONTRASENA@ENDPOINT_RDS:5432/NOMBRE_BASE
   ```
4. Ejecuta `npm run dev` para desarrollo o `npm start` para iniciar la API. Al arrancar, se aplica `src/schema.sql` y se ejecuta el seed si la tabla `usuarios` está vacía.

Para una demostración con datos vivos, deja `DEMO_MODE=true` en `backend/.env`. El backend actualiza cada 10 segundos el nivel del estanque (30–90 %, pasos de 5) y agrega lecturas pequeñas de sensores operativos a PostgreSQL; la app consulta cada 10 segundos y las mostrará en su siguiente actualización. En ese modo, los actuadores heredados en falla, mantención o sin respuesta se convierten a apagados al iniciar, para que queden accionables por el Supervisor. Desactiva `DEMO_MODE` si el backend debe recibir exclusivamente lecturas reales. Los dispositivos también pueden enviar lecturas con `POST /api/sensores/:id/lecturas`.

El backend crea un índice único para teléfonos normalizados (con o sin `+`). Si ya existen teléfonos duplicados, el arranque se detendrá y habrá que resolver esos registros antes de activar la restricción.

La app apunta actualmente a `https://agroalerta.duckdns.org/api/`. Para desarrollo local, cambia `ApiClient.BASE_URL` a `http://10.0.2.2:3000/api/` desde un emulador Android o a la IP LAN del computador desde un teléfono conectado a la misma red.

El seed crea estas cuentas de prueba:

| Rol | Correo | Contraseña |
|---|---|---|
| Supervisor | supervisor@agroalerta.cl | supervisor123 |
| Técnico | tecnico@agroalerta.cl | tecnico123 |
| Gerente | gerente@agroalerta.cl | gerente123 |

## Integrantes

- Brandom Hormazábal
- Jefferson Rodriguez
