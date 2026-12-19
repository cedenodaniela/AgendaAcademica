# Agenda Académica en la nube

Actividad formativa #1 · Aplicaciones Móviles. App Android para gestionar tareas académicas en
**Cloud Firestore**, con **Firebase Authentication**, reglas de seguridad por usuario y trabajo
**sin conexión**.

## Tecnologías

| Capa | Tecnología | Para qué |
|---|---|---|
| App | Kotlin + Jetpack Compose (Material 3) | Interfaz nativa de Android |
| Autenticación | Firebase Authentication (correo y contraseña) | Saber quién es el usuario |
| Base de datos | Cloud Firestore (NoSQL) | Guardar las tareas en la nube |
| Sin conexión | Caché persistente de Firestore | Leer y guardar en modo avión; sincroniza al volver la red |
| Seguridad | Reglas de Firestore (`firestore.rules`) | Cada usuario accede solo a sus tareas |

## Modelo de datos

Colección `tareas`, un documento por tarea:

| Campo | Tipo | Propósito |
|---|---|---|
| *(id del documento)* | string | Identificador de la tarea |
| `propietarioId` | string | uid del usuario dueño (Firebase Auth) |
| `titulo` | string (1–120) | Descripción de la actividad |
| `estado` | `"pendiente"` \| `"completa"` | Si la tarea está pendiente o completa |
| `fechaLimite` | timestamp | Cuándo debe entregarse |
| `creadaEn`, `actualizadaEn` | timestamp del servidor | Auditoría |

## Funcionalidades

1. Iniciar sesión (dos cuentas de prueba).
2. Crear una tarea con título y fecha límite.
3. Consultar las tareas del usuario autenticado, en tiempo real.
4. Marcar una tarea como «completa» (y volverla a «pendiente»).
5. Eliminar una tarea, con confirmación.
6. Restringir el acceso a tareas de otros usuarios **en el servidor** (reglas de Firestore).
   El menú ⋮ › *Probar acceso a tareas ajenas* pide toda la colección sin filtrar y muestra el
   rechazo del servidor.
7. Mensajes de carga, error y lista vacía.
8. Sin conexión: aviso en pantalla, las tareas se siguen creando, completando y eliminando, se
   marcan «Sin sincronizar» y se suben solas al volver la red. El borrador del formulario se
   conserva aunque Android cierre la app.

## Configuración

1. En la [consola de Firebase](https://console.firebase.google.com/) crea un proyecto.
2. **Authentication › Método de acceso:** activa *Correo electrónico/contraseña*.
   En **Usuarios**, crea las dos cuentas de prueba (por ejemplo, `estudiante.a@agenda.test` y
   `estudiante.b@agenda.test`).
3. **Firestore Database:** crea la base de datos en modo producción.
4. **Firestore › Reglas:** pega el contenido de [`firestore.rules`](firestore.rules) y publica.
   Con la CLI de Firebase: `firebase deploy --only firestore:rules --project <id-del-proyecto>`.
5. **Configuración del proyecto › Tus apps:** agrega una app Android con el paquete
   `com.agendaacademica` y copia sus datos a `local.properties` (este archivo **no** se sube a Git):

   ```properties
   sdk.dir=C\:/Users/<usuario>/AppData/Local/Android/Sdk
   firebase.app_id=1:000000000000:android:xxxxxxxxxxxxxxxx
   firebase.api_key=AIza...
   firebase.project_id=mi-proyecto
   ```

   No hace falta `google-services.json`: la app lee estos tres datos al compilar.

## Compilar y probar

```powershell
.\gradlew.bat assembleDebug        # APK en app/build/outputs/apk/debug/
.\gradlew.bat installDebug         # instala en el emulador o el teléfono conectado
.\gradlew.bat testDebugUnitTest    # pruebas de validación
```

También se puede abrir la carpeta en Android Studio y ejecutar la configuración `app`.

## Pruebas de la actividad

| Prueba | Resultado esperado | Resultado real |
|---|---|---|
| Crear una tarea con la cuenta A | Se guarda y aparece en su listado | |
| Consultar desde la cuenta B | No accede a las tareas de A | |
| Enviar un título vacío | Rechaza el dato con un mensaje claro | |
| Activar modo avión | Avisa la desconexión, no se cierra y deja seguir guardando | |
| Recuperar la conexión | Sincroniza los cambios con la base de datos | |
| Cerrar y abrir la app | Recupera las tareas persistidas | |

## Seguridad

- El repositorio no contiene credenciales: `local.properties`, `google-services.json` y
  `.firebaserc` están en `.gitignore`.
- Ocultar datos en la interfaz no protege nada: la protección está en `firestore.rules`, que el
  servidor aplica a toda solicitud.
