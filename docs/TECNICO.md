# Haki: documentación técnica

Detalle de cómo funciona la app por dentro. La presentación del proyecto está en el [README](../README.md).

- [Arquitectura](#arquitectura)
- [Sesión y cuentas](#sesión-y-cuentas)
- [Qué se guarda y dónde](#qué-se-guarda-y-dónde)
- [Inteligencia artificial](#inteligencia-artificial)
- [Firebase](#firebase)
- [Cloud Functions](#cloud-functions)
- [Peticiones, tutelas y PDF](#peticiones-tutelas-y-pdf)
- [Guías de derechos](#guías-de-derechos)
- [Sin conexión](#sin-conexión)
- [Diseño y accesibilidad](#diseño-y-accesibilidad)
- [Pruebas](#pruebas)
- [Pendientes antes de publicar](#pendientes-antes-de-publicar)

## Arquitectura

Un solo módulo, `app`, con dos capas:

- **`data/`** tiene los repositorios. No conoce la interfaz y expone su estado con `StateFlow`.
- **`ui/`** tiene las pantallas. Cada una se parte en `XxxDestination`, que conecta el ViewModel y la navegación, y `XxxScreen`, que solo dibuja el estado que recibe. Por eso las pantallas se pueden previsualizar y capturar sin Firebase.

`AppContainer` crea las dependencias a mano, sin librería de inyección. Si existe `app/google-services.json`, usa los repositorios de Firebase; si no, los simulados:

| Dato | Con Firebase | Sin Firebase |
| --- | --- | --- |
| Sesión y cuentas | Firebase Auth | en memoria; cualquier correo y contraseña entran |
| Chat | Firestore y Gemini | dos respuestas de ejemplo |
| Casos | Firestore | en memoria |
| Explicación de respuestas | Gemini | una explicación de ejemplo |
| Peticiones, tutelas y PDF | en el teléfono | en el teléfono |
| Guías de derechos | en la app | en la app |

La navegación usa rutas tipadas (`ui/navigation/Routes.kt`). `MainScreen` contiene las cuatro secciones de la barra inferior: Inicio, Derechos, Chat y Mis casos.

## Sesión y cuentas

- El invitado es un usuario anónimo de Firebase. Consulta, chatea y genera el PDF; la cuenta se pide al guardar un caso o un borrador.
- Al registrarse, la cuenta anónima se vincula con el correo y la contraseña, así que conserva su chat.
- La contraseña se recupera con el enlace de Firebase. La app responde lo mismo exista o no la cuenta, para no revelar quién está registrado.

## Qué se guarda y dónde

Todo lo de una persona queda bajo `users/{uid}` en Cloud Firestore:

| Ruta | Contenido |
| --- | --- |
| `users/{uid}` | nombre, correo, teléfono opcional, documento, avisos aceptados, fecha de registro y foto de perfil (320 × 320) |
| `users/{uid}/cases/{número}` | número, fecha, estado y el caso completo en JSON, con su borrador, su respuesta y la explicación |
| `users/{uid}/messages/{id}` | cada mensaje del chat, con su texto, quién lo escribió y los detalles de la tarjeta |

[`firestore.rules`](../firestore.rules) solo permite leer y escribir a la persona dueña de ese `uid`.

En el teléfono quedan el tamaño de letra, una copia de la foto de perfil y los PDF, que se generan en la caché. Las fotos de las respuestas no se suben a Firestore: se le pasan a la IA y en el caso queda la explicación.

La app pide dos permisos: internet y estado de la red. La cámara, la galería, los archivos y el dictado se abren con las pantallas del sistema, que no necesitan permiso.

## Inteligencia artificial

`GeminiHakiAi` llama a Gemini con Firebase AI Logic, así que la app no lleva ninguna clave de la IA.

- **Modelos:** primero `gemini-3.5-flash-lite`. Si se acaba su cupo, sigue con `gemini-3.5-flash`.
- **Chat:** envía los últimos 20 mensajes y recibe un JSON con el texto, los pasos, la urgencia, la fuente, una pregunta para seguir y si conviene ofrecer una petición o una tutela. La interfaz dibuja cada parte como tarjeta.
- **Explicación de respuestas:** recibe texto, fotos (reducidas a 1600 px) o PDF de hasta 4 MB, y devuelve resumen, decisiones, pasos y plazo.
- **Instrucciones:** están en `HakiPrompts.kt`. Limitan las fuentes a la Constitución, la Ley 1801 de 2016, el Código Sustantivo del Trabajo, la Ley 1988 de 2019, el Decreto 801 de 2022, la Ley 1755 de 2015 y el Decreto 2591 de 1991. Le piden no prometer resultados e indicar la línea 123 si hay peligro.
- **Errores:** si Gemini está saturado, reintenta a los 1,5 y a los 4 segundos. Si no responde, el mensaje queda marcado y se puede reenviar.

En el plan gratis de Gemini, Google puede usar las conversaciones para mejorar sus productos. Con casos reales hay que pasar al plan de pago.

## Firebase

Sin estos pasos la app funciona con datos simulados. Para usar los servicios reales:

1. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com) y registra una app Android con el paquete `com.haki`.
2. Descarga `google-services.json` y ponlo en `app/`. Git lo ignora.
3. En Authentication, activa los métodos **Correo electrónico/contraseña** y **Anónimo**.
4. Crea la base de datos de Cloud Firestore y publica las reglas:

   ```bash
   npx firebase-tools login
   npx firebase-tools deploy --only firestore --project ID_DE_TU_PROYECTO
   ```

5. En AI Logic, activa la API de Gemini para desarrolladores.
6. Vuelve a compilar la app.

## Cloud Functions

`functions/` es una alternativa a Gemini que hoy la app no usa. Tiene dos funciones en TypeScript que llaman a OpenAI desde el servidor:

| Función | Qué hace |
| --- | --- |
| `hakiChat` | Responde en el chat con el mismo JSON que Gemini. |
| `explainResponse` | Explica la respuesta de una entidad o un juzgado. |

Para activarlas hace falta el plan Blaze de Firebase, la clave de OpenAI y Node.js 22:

```bash
npm --prefix functions ci
npx firebase-tools functions:secrets:set OPENAI_API_KEY --project ID_DE_TU_PROYECTO
npx firebase-tools deploy --only functions --project ID_DE_TU_PROYECTO
```

Después, en `AppContainer.kt`, cambia `GeminiHakiAi()` por `CloudFunctionsHakiAi(it)`. El modelo se elige con el parámetro `OPENAI_MODEL`.

## Peticiones, tutelas y PDF

Las dos comparten el mismo recorrido de cuatro pasos y el mismo borrador, `PetitionDraft`:

| Paso | Petición | Tutela |
| --- | --- | --- |
| 1 | qué se pide y a qué entidad | accionado, derechos vulnerados y juez |
| 2 | hechos, testigos y fotos | hechos, pretensiones y pruebas |
| 3 | revisión | revisión |
| 4 | datos de contacto y envío | lo mismo, más el juramento |

- `PetitionText` redacta el documento a partir del borrador. También prepara la tutela de una petición guardada que no tuvo respuesta.
- `PetitionPdfGenerator` lo dibuja en tamaño A4 con `PdfDocument`, sin internet ni librerías externas. Incluye hasta tres fotos como anexos.
- El número interno lleva la fecha y la hora: `HAK-` para peticiones, `TUT-` para tutelas y `RES-` para respuestas de documentos que no se hicieron en Haki. No es un número de radicado.
- Haki no envía el documento: la persona lo descarga o lo comparte y lo radica.

## Guías de derechos

Las 12 guías están en `RightsRepository.kt` y sus textos en `strings.xml`. Cada una trae un resumen, qué hacer, la base legal y los enlaces a las normas oficiales. Los artículos citados se cotejaron con los textos oficiales el 9 de noviembre de 2026.

El botón de asesoría abre Google Maps con la búsqueda de consultorios jurídicos gratuitos, sin pedir la ubicación.

## Sin conexión

`NetworkMonitor` avisa si hay red. Las guías, las peticiones, las tutelas y el PDF funcionan sin conexión. El chat y las explicaciones la necesitan: el mensaje queda marcado para reenviarlo y la respuesta queda guardada en el caso para explicarla después.

## Diseño y accesibilidad

El sistema de diseño está en `ui/theme/` y `ui/components/`, y sigue el [prototipo de Figma](https://www.figma.com/proto/FteSOQa79HV9oi6t3S2SJP/Haki?node-id=4-17288&t=ewbiVkXhdomnjzMw-0&scaling=min-zoom&content-scaling=fixed&page-id=0%3A1&starting-point-node-id=4%3A17288).

- **Color:** tinta sobre crema, con naranja como acento. Menta es confirmación, mantequilla es plazo y rosa es alerta; cada aviso lleva además icono y título, para no depender del color.
- **Letra:** cuatro tamaños en el perfil, que se multiplican por el del sistema. Las pantallas se revisan con letra al 200 %.
- **Toque y voz:** los botones miden al menos 48 dp, los iconos tienen descripción para TalkBack y los estados de carga y error se anuncian.

## Pruebas

| Tipo | Cantidad | Comando |
| --- | --- | --- |
| Unitarias | 38 | `./gradlew testDebugUnitTest` |
| Captura | 62 | `./gradlew validateDebugScreenshotTest` |
| Instrumentadas | 3 | `./gradlew connectedDebugAndroidTest` |

- Las unitarias cubren la validación de formularios, los casos, el chat simulado, los borradores, la tutela y el filtro de guías.
- Las de captura comparan cada pantalla con `app/src/screenshotTestDebug/reference/`. Las referencias se hicieron en Windows; en otro sistema las letras se dibujan distinto y pueden fallar sin que haya un error.
- Si cambias una pantalla a propósito, corre `./gradlew updateDebugScreenshotTest` y revisa las imágenes antes de confirmarlas.

GitHub Actions compila la app, corre las pruebas unitarias y compila las Cloud Functions en cada push a `main` y en cada pull request.

## Pendientes antes de publicar

- Un abogado debe validar los textos legales: las guías, las plantillas de petición y tutela, y las listas de entidades. En `strings.xml` están marcados con `TODO`.
- Pasar Gemini al plan de pago si se van a tratar casos reales.
- Activar App Check, para que solo la app oficial pueda usar la IA.
- Firmar la versión de publicación; el repositorio no incluye ninguna llave.
