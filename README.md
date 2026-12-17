# EVOLVE

**Tu entrenamiento, medido.** EVOLVE es una app de Android para organizar tu rutina de fuerza en el gimnasio: armas tu plan semanal, entrenas siguiendo ese plan y ves cómo evoluciona tu progreso con datos reales en lugar de sensaciones.

La app se conecta a un backend propio ([back_evolve](https://github.com/GerardoVAZNAV7/back_evolve)), así que tu cuenta, tus planes y tus entrenamientos quedan guardados en el servidor y no solo en el celular.

Proyecto Integrador de la materia **Desarrollo Móvil Nativo**, Licenciatura en Ingeniería en Software, Facultad de Ingeniería Mochis (UAS). Equipo **Los Rivales**.

---

## Estado actual

| Área | Estado |
|---|---|
| Cuenta (registro con correo verificado, inicio de sesión, recuperar contraseña) | Terminado |
| Políticas de privacidad y seguridad con aceptación obligatoria | Terminado |
| Planes semanales (crear, editar, activar, borrar) | Terminado |
| Entrenamiento guiado (series, RPE, notas, descanso, reanudar) | Terminado |
| Catálogo de 1,324 ejercicios en español con animaciones | Terminado |
| Progreso (racha, volumen, récords por periodo, historial) | Terminado |
| Perfil (datos físicos, kg/lb, objetivo y nivel, tema claro/oscuro) | Terminado |
| Notificaciones locales, recordatorio diario y avisos push (Firebase) | Terminado |
| Modo sin conexión y respaldo automático en segundo plano | Terminado |
| Eliminar cuenta desde la app (requisito de Google Play) | Terminado |
| Publicación en Google Play | Pendiente (ver [checklist](docs/play-store-checklist.md)) |

Versión publicada en GitHub: **1.1.0** ([releases](https://github.com/Jimmbo254/Evolve/releases)).

---

## Flujos de la app

### 1. Arranque y sesión

1. Se abre la pantalla de bienvenida (splash) mientras la app revisa si ya hay una sesión guardada.
2. Si hay sesión, entra directo a las pestañas. Si no, muestra **Iniciar sesión / Crear cuenta**.
3. Si la versión de las políticas cambió desde la última vez que las aceptaste, aparece la pantalla de **Privacidad y seguridad** antes de dejarte pasar.
4. Si el servidor está dormido (Render gratuito), la app avisa «Despertando el servidor…» y espera hasta 90 segundos. Si no hay internet, conserva tu sesión en lugar de cerrarla.

### 2. Crear cuenta con verificación de correo

1. Escribes nombre, correo y contraseña (mínimo 8 caracteres) y marcas que aceptas la **Política de privacidad** y las **Políticas de seguridad**.
2. El servidor envía un correo con un enlace de confirmación (vence en 24 horas).
3. La app muestra **Revisa tu correo**, con los botones **Reenviar correo** (con espera entre envíos) y **Ya confirmé, iniciar sesión**.
4. Al tocar el enlace se crea la cuenta y una página web confirma que ya puedes volver a la app.
5. Inicias sesión normalmente. Si el registro falla por red o porque la cuenta ya existe, la app intenta iniciar sesión con esos datos.

### 3. Iniciar sesión y recuperar contraseña

- **Iniciar sesión:** correo y contraseña. Si no puedes entrar, la app te recuerda que quizá aún no confirmas tu correo.
- **¿Olvidaste tu contraseña?:** escribes tu correo, llega un enlace (vence en 30 minutos) que abre una página para elegir una contraseña nueva. Después vuelves a la app e inicias sesión.

### 4. Aceptar las políticas

Pantalla con dos pestañas, **Privacidad** y **Seguridad**. El botón **Acepto** solo se habilita después de abrir la pestaña de Seguridad. Si eliges **No acepto**, se cierra la sesión. La aceptación se registra también en el servidor.

### 5. Planes (pestaña Planes)

1. Arriba ves un resumen: cuántos planes tienes, días activos, ejercicios y cuál es el plan activo.
2. Con el botón **+** creas un plan: nombre, objetivo y los días de la semana que entrenas.
3. En cada día agregas ejercicios desde el selector del catálogo, con series, repeticiones y descanso.
4. **Activas** el plan que estás usando; los demás quedan guardados.
5. Puedes **editar** o **borrar** un plan. Los entrenamientos ya registrados no se pierden.

### 6. Entrenar (pestaña Entrenar)

1. La pestaña muestra la rutina que te toca **hoy** según tu plan activo. Si hoy no hay día en el plan, puedes hacer un **entrenamiento libre**.
2. Al iniciar se abre la sesión de entrenamiento, con el contador **Total | Hechos | Pendientes** y la opción **Ocultar completados**.
3. Registras cada serie: peso (en kg o lb), repeticiones y, si quieres, el **esfuerzo percibido (RPE 1 a 10)**.
4. Al guardar una serie arranca el **temporizador de descanso**; puedes saltarlo. Cuando termina, llega una notificación aunque tengas la app en segundo plano.
5. Puedes agregar ejercicios sobre la marcha y escribir **notas** del entrenamiento (las notas y el RPE se guardan en el teléfono).
6. Si cierras la app a mitad del entrenamiento, al volver puedes **reanudarlo**.
7. Al **finalizar**, la sesión se cierra, recibes la notificación «¡Rutina completada!» y los datos pasan a tu progreso.

### 7. Ejercicios (pestaña Ejercicios)

- Catálogo de **1,324 ejercicios** con nombre en español, grupo muscular, equipamiento, animación y pasos explicados.
- Filtro por músculo con la sección **Más comunes** (los 10 más usados de cada músculo) y luego todos los demás.
- Búsqueda por nombre en español o inglés.
- Desde la ficha de un ejercicio lo agregas o quitas de la rutina.

### 8. Progreso (pestaña Progreso)

- **Racha** de días seguidos, **entrenos** de la semana, **volumen semanal** y **nuevos récords**.
- Gráfica de **volumen por día**.
- **Récords personales** filtrables por periodo (todo el tiempo o un rango de fechas que eliges).
- **Historial de entrenamientos** con series y fecha de cada sesión.
- Sin conexión, muestra tus últimos datos guardados con un aviso.

### 9. Perfil (pestaña Perfil)

- **Datos físicos:** peso, estatura, objetivo (Fuerza, Hipertrofia, Resistencia) y nivel (Principiante, Intermedio, Avanzado).
- **Unidades:** kilogramos o libras. Los pesos se guardan en kg y se convierten para mostrarlos.
- **Recordatorio diario:** activas un aviso a la hora que elijas; solo llega si ese día aún no entrenas.
- **Respaldo del progreso:** copia de tus planes, historial y récords en el teléfono, una vez al día cuando hay internet. Puedes pedir que solo se haga mientras el teléfono está cargando, o respaldar en ese momento con **Respaldar ahora**.
- **Apariencia:** botón animado para cambiar entre tema claro y oscuro.
- **Cuenta:** ver las políticas aceptadas, cerrar sesión y **eliminar cuenta** (borra de forma permanente cuenta, planes, entrenamientos y progreso).

### 10. Notificaciones

| Canal | Para qué |
|---|---|
| Recordatorios de entrenamiento | Aviso diario si aún no registras entrenamiento |
| Durante tu rutina | Fin del descanso y rutina completada |
| Avisos del gimnasio | Mensajes push enviados desde Firebase al tema `avisos` (horarios, clases, novedades) |

En Android 13 o superior la app pide el permiso de notificaciones.

---

## Tus datos

- La contraseña nunca se guarda en el celular.
- Los tokens de acceso se almacenan **cifrados** con el Keystore de Android y se renuevan solos cuando vencen.
- Al cerrar sesión se borran los tokens del dispositivo y se avisa al servidor.
- Puedes eliminar tu cuenta y todos tus datos desde **Perfil → Eliminar cuenta**.
- La app no se incluye en los respaldos del sistema (`allowBackup=false`) y solo usa conexiones cifradas (HTTPS).
- Las políticas completas están dentro de la app y en [`docs/privacidad.html`](docs/privacidad.html).

---

## Historial de cambios

### 1.1.0 (diciembre 2026)
- Registro con verificación de correo y recuperación de contraseña.
- Pantalla de políticas con pestañas Privacidad y Seguridad, y aceptación obligatoria por versión.
- Arquitectura MVVM: ViewModels para Planes, Entrenamiento, Workout, Ejercicios, Progreso y Respaldo.
- Unidades kg/lb, objetivo y nivel, RPE, notas y temporizador de descanso.
- Récords por periodo e historial de entrenamientos.
- Caché sin conexión y respaldo con WorkManager.
- Notificaciones locales, recordatorio diario con WorkManager y push con Firebase Cloud Messaging.
- Nombres en español de todo el catálogo y sección de ejercicios más comunes.
- Tema claro/oscuro con botón animado.
- Eliminar cuenta desde el perfil.
- Pruebas unitarias nuevas (27 en total).

### 1.0.0 (noviembre 2026)
- Primera versión conectada al backend: autenticación con tokens cifrados, planes editables, entrenamientos con registro de series, catálogo de ejercicios y progreso real.

---

## Para quien quiera tocar el código

### Requisitos

- Android Studio (o el SDK de Android por línea de comandos).
- **JDK 17** para compilar. Gradle 8.7 no funciona con versiones más nuevas que JDK 21 ni con el JRE 8 que suele venir en Windows.
- Dispositivo o emulador con **Android 8.0 (API 26)** o superior. Se compila contra Android 15 (API 35).
- `local.properties` con la ruta del SDK (`sdk.dir=...`); Android Studio lo genera solo.
- `app/google-services.json` del proyecto de Firebase. **No se versiona**: pídelo al equipo o descárgalo de la consola de Firebase (paquete `com.evolve.app`).

### Compilar y ejecutar

```bash
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`. Desde Android Studio basta con abrir el proyecto y presionar *Run*.

### Tests

```bash
gradlew.bat testDebugUnitTest
```

27 pruebas unitarias:

| Archivo | Qué revisa |
|---|---|
| `TokenAuthenticatorTest` | Renovación de tokens contra `MockWebServer` y cierre de sesión ante un 401 definitivo |
| `OfflineCacheTest` | Guardado y lectura de la caché sin conexión |
| `RecordsFilterTest` | Filtro de récords por periodo |
| `WeightUnitTest` | Conversión kg/lb |
| `WorkoutExtrasTest` | RPE y notas locales |
| `WorkoutUiStateTest` | Contador Total, Hechos y Pendientes |

### Publicar en Google Play

La guía completa (firma, Seguridad de los datos, clasificación de contenido y borrado de cuenta) está en [`docs/play-store-checklist.md`](docs/play-store-checklist.md).

```bash
# con keystore.properties en la raíz (no se versiona)
gradlew.bat bundleRelease     # app/build/outputs/bundle/release/app-release.aab
```

La política de privacidad y la página de borrado de cuenta están en `docs/` listas para GitHub Pages. Falta poner el correo de contacto real en `CONTACT_EMAIL` (`ApiConfig.kt`) y en esas páginas.

### Stack

| Pieza | Qué se usa |
|---|---|
| Lenguaje y UI | Kotlin + Jetpack Compose (Material 3) |
| Arquitectura | MVVM con ViewModel + StateFlow y contenedor de dependencias manual |
| Navegación | Navigation Compose |
| Red | Retrofit + OkHttp |
| JSON | kotlinx.serialization |
| Imágenes y GIF | Coil |
| Almacenamiento seguro | AndroidX Security Crypto (EncryptedSharedPreferences) |
| Tareas en segundo plano | WorkManager 2.9.1 |
| Push y analítica | Firebase Cloud Messaging + Analytics (BoM 35.2.0) |

### Estructura

```
app/src/main/java/com/evolve/app/
├── EvolveApplication.kt      arranque: Coil, Firebase, canales y contenedor de dependencias
├── MainActivity.kt
├── EvolveApp.kt              decide splash / login / políticas / navegación principal
├── navigation/               las cinco pestañas y sus rutas
├── data/
│   ├── api/                  endpoints, DTOs, cliente HTTP y errores
│   ├── EvolveRepository.kt   comunicación con el backend
│   ├── SessionManager.kt     arranque de sesión, login, registro, verificación y logout
│   ├── TokenStore.kt         tokens cifrados
│   ├── OfflineCache.kt       últimos datos para usar sin conexión
│   ├── Settings.kt           unidades, tema y preferencias
│   ├── PrivacyConsent.kt     versión de políticas aceptada
│   ├── WorkoutExtras.kt      RPE y notas locales
│   ├── RecordsFilter.kt      récords por periodo
│   ├── ExerciseNames.kt      nombres en español (assets/ejercicios_es.json)
│   └── AppContainer.kt       instancia única por proceso
├── notifications/            canales y notificaciones locales
├── push/                     servicio de Firebase Cloud Messaging
├── reminders/                programación del recordatorio diario
├── work/                     DailyReminderWorker, BackupWorker y su programador
└── ui/
    ├── screens/              auth, correo, políticas, planes, editor, entrenamiento, ejercicios, progreso, perfil
    ├── viewmodel/            ViewModels de cada pantalla
    ├── components/           navegador y ficha de ejercicios, selector, carga remota, enlaces, botón de tema
    └── theme/                colores, tipografías y tema claro/oscuro
```

### Backend

- Repositorio: [GerardoVAZNAV7/back_evolve](https://github.com/GerardoVAZNAV7/back_evolve) (Express 5 + TypeScript + PostgreSQL), desplegado en Render.
- URL de la API: `https://back-evolve-yn3t.onrender.com/api/v1/` (constante en `app/src/main/java/com/evolve/app/data/api/ApiConfig.kt`).
- Correos de verificación y recuperación enviados con Brevo.
- El plan gratuito de Render **duerme** tras un rato sin uso: la primera petición puede tardar hasta un minuto.

| Módulo | Endpoints principales |
|---|---|
| Auth | `register`, `verify-email`, `resend-verification`, `login`, `refresh`, `logout`, `forgot-password`, `reset-password`, `privacy-consent`, `sessions` |
| Perfil | `GET`, `PATCH` y `DELETE /profile` |
| Ejercicios | lista con filtros y detalle |
| Planes | CRUD y `/{id}/activate` |
| Entrenamientos | `today`, crear sesión, `/{id}/sets`, `/{id}/finish` |
| Progreso | `summary`, `volume`, `records` |

### Detalles de interfaz

Tipografías Oswald y Manrope, acento lima (`#B7F34A`), tema oscuro y claro. Toda la app está en español, incluidos los nombres de músculos, días y ejercicios que llegan en inglés desde la API.

---

## Equipo

**Los Rivales**, líder: Gerardo Miguel Vazquez Navarro.
