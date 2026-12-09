# Registro de Campo · App Android offline-first

Aplicación Android nativa para que promotores registren datos de clientes en campo **aun sin señal**.
Los registros se guardan en el dispositivo y se **sincronizan automáticamente** con un servidor MySQL en
cuanto vuelve la conexión.

> Proyecto de portafolio. Los datos de ejemplo son ficticios.

## Tecnologías

| Componente | Stack |
|------------|-------|
| App | Kotlin, Jetpack Compose (Material 3), MVVM, Room, WorkManager, Retrofit + kotlinx.serialization, Android Keystore |
| API de sincronización | Java 17, Spring Boot 3, Spring Security + JWT, Flyway |
| Base de datos | MySQL 8 (H2 en desarrollo y pruebas) |
| Calidad | JUnit, MockMvc, GitHub Actions (genera el APK en cada push) |

## Arquitectura

```
┌──────────────── App Android ────────────────┐          ┌──── server/ ────┐
│ Compose UI ─► ViewModel (StateFlow)          │          │ Spring Boot     │
│                   │                          │  HTTPS   │  /auth/login    │
│                   ▼                          │   JWT    │  /registros/sync│──► MySQL
│            RegistroRepository ──► Retrofit ──┼─────────►│  /registros/    │
│                   │                          │          │      cambios    │
│                   ▼                          │          └─────────────────┘
│        Room (fuente única de verdad)         │
│                   ▲                          │
│     SyncWorker (WorkManager, con red) ───────┘
└──────────────────────────────────────────────┘
```

**Offline-first:** la interfaz solo lee de Room (con `Flow`), así que la app funciona igual con o sin
conexión. La red se usa únicamente para sincronizar.

## Cómo funciona la sincronización

1. Cada registro nace con un **UUID generado en el dispositivo** y estado `PENDIENTE`.
2. Al guardar, se encola un `SyncWorker` con la restricción *"requiere red"*; además corre uno periódico
   cada 15 minutos. Si falla la red, WorkManager reintenta con *backoff* exponencial.
3. **Subida por lotes** (`POST /registros/sync`): el servidor hace un *upsert* idempotente por UUID, por lo
   que reenviar un lote tras un corte de red no duplica datos.
4. **Conflictos**: gana la última edición (`actualizadoEn`). Si el servidor tiene una versión más nueva,
   responde `CONFLICTO` con esa versión y el dispositivo la adopta.
5. **Descarga incremental** (`GET /registros/cambios?desde=`): solo trae lo recibido desde la última
   sincronización, paginado, para mantener varios dispositivos del mismo usuario al día.
6. Un registro editado *mientras* se enviaba no se marca como sincronizado (la actualización es condicional
   a `actualizadoEn`), así que se reenvía en el siguiente ciclo.

## Seguridad

- **Token JWT cifrado** con AES-256/GCM y clave guardada en el **Android Keystore** (no sale del hardware seguro).
- Solo HTTPS en producción (`network_security_config`); HTTP permitido únicamente hacia el emulador.
- Base de datos y preferencias **excluidas de las copias de seguridad** en la nube.
- Al cerrar sesión o cambiar de usuario se borran los datos locales (se advierte si hay pendientes).
- Logs de red sin cuerpos (no se registran datos personales) y solo en *debug*.
- Servidor: contraseñas con BCrypt, mensaje de login genérico con tiempo de respuesta constante, cada usuario
  solo puede leer y modificar sus propios registros (protección contra IDOR), validación de todos los campos.

## Funcionalidades

- Inicio de sesión y sesión persistente.
- Lista de registros con búsqueda por nombre o DNI e indicador de estado (sincronizado, pendiente, error).
- Formulario con validaciones (DNI de 8 dígitos, celular que empieza en 9, correo, solo letras en nombres).
- Aviso de modo sin conexión, contador de pendientes y sincronización manual.

## Cómo ejecutarlo

**1. Servidor**

```bash
# Rápido (H2 en memoria, usuarios promotor1 / promotor2, clave Promotor123!)
cd server && mvn spring-boot:run

# Con MySQL
cp .env.example .env   # completar valores
docker compose up --build
```

**2. App**

Abrir la carpeta `android/` en Android Studio y ejecutar en un emulador. En *debug* la app apunta a
`http://10.0.2.2:8081/api/` (el `localhost` de la PC vista desde el emulador).

También puede descargar el APK de depuración desde la pestaña **Actions** del repositorio (artefacto
`registro-campo-debug-apk`).

## Pruebas

```bash
cd android && ./gradlew testDebugUnitTest   # validaciones y reglas de fusión de la sincronización
cd server && mvn test                         # login, idempotencia, conflictos, IDOR, descarga incremental
```

## Estructura

```
android/app/src/main/java/pe/kennyh/registrocampo/
├── data/        Room (local), Retrofit (remote), repositorio y reglas de fusión
├── domain/      Validaciones (Kotlin puro, probado con JUnit)
├── security/    Sesión cifrada con Android Keystore
├── sync/        SyncWorker y programación con WorkManager
└── ui/          Pantallas Compose y ViewModels
server/          API de sincronización Spring Boot + Flyway
```

## Autor

**Kennyh Roussell Alban Alderete** · [LinkedIn](https://www.linkedin.com/in/kennyh-alban-alderete-5bbb0635b)
