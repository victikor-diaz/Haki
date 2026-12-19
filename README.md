<p align="center">
  <img src="docs/readme/banner.svg" width="100%" alt="Haki: tus derechos, en la calle. App Android de orientación legal clara para quienes venden en las calles del centro de Bogotá.">
</p>

<p align="center">
  <a href="https://kotlinlang.org"><img src="docs/readme/insignias/kotlin.svg" height="20" alt="Kotlin 2.3"></a>
  <a href="https://developer.android.com/compose"><img src="docs/readme/insignias/compose.svg" height="20" alt="Jetpack Compose con Material 3"></a>
  <a href="#instalación-y-uso"><img src="docs/readme/insignias/android.svg" height="20" alt="Android 7.0 o superior"></a>
  <a href="docs/TECNICO.md#firebase"><img src="docs/readme/insignias/firebase.svg" height="20" alt="Firebase, opcional"></a>
  <a href="docs/TECNICO.md#inteligencia-artificial"><img src="docs/readme/insignias/gemini.svg" height="20" alt="Gemini con Firebase AI Logic"></a>
  <a href="https://github.com/victikor-diaz/Haki/actions/workflows/revision.yml"><img src="docs/readme/insignias/revision.svg" height="20" alt="Revisión en GitHub Actions"></a>
  <a href="LICENSE"><img src="docs/readme/insignias/licencia.svg" height="20" alt="Licencia: todos los derechos reservados"></a>
</p>

App Android de acompañamiento legal para vendedores informales del centro de Bogotá. Explica los derechos en palabras sencillas y arma derechos de petición y acciones de tutela en PDF, desde el teléfono y sin crear una cuenta.

Está hecha en Kotlin con Jetpack Compose y Material 3. Las cuentas, los casos y el chat van en Firebase, y la orientación usa Gemini. Haki orienta, no reemplaza a un abogado; sus textos legales están pendientes de la revisión de uno.

## Demo

<img src="docs/readme/demo.gif" width="100%" alt="Recorrido por Haki: se entra sin registrarse, se cuenta en el chat que la policía quitó la mercancía, Haki responde con pasos y la norma, y se arma un derecho de petición en cuatro pasos hasta tener el PDF. Al final, la respuesta de la entidad explicada y la lista de casos.">

<table>
  <tr>
    <td width="25%"><img src="docs/readme/derechos.png" alt="Tus derechos: buscador, filtros por tema, asesoría jurídica gratis cerca de ti y las guías más consultadas."></td>
    <td width="25%"><img src="docs/readme/guia.png" alt="Guía «Si te decomisan mercancía»: qué deben entregarte, qué hacer ahora y la base legal."></td>
    <td width="25%"><img src="docs/readme/tutela.png" alt="Nueva tutela, paso 1 de 4: datos tomados de una petición sin respuesta, la entidad accionada y los derechos vulnerados."></td>
    <td width="25%"><img src="docs/readme/texto-grande.png" alt="Inicio con la letra al 200 %: todo el texto se lee y nada se corta."></td>
  </tr>
  <tr>
    <td align="center">Guías de derechos</td>
    <td align="center">Pasos y base legal</td>
    <td align="center">Acción de tutela</td>
    <td align="center">Letra al 200 %</td>
  </tr>
</table>

Las imágenes salen de las capturas automáticas de la interfaz, con datos de ejemplo.

## Qué hace

<img src="docs/readme/funciones.svg" width="100%" alt="Lo que hace Haki. Habla con Haki: cuentas qué pasó, escrito o dictado, y recibes pasos, urgencia y la norma para verificar. Tus derechos: 12 guías en palabras sencillas, con fuentes oficiales y consultorios jurídicos gratuitos. Derecho de petición: cuatro pasos y el PDF se arma en el teléfono, con fotos como anexos y sin internet. Acción de tutela: se arma desde cero o con los datos de una petición que la entidad no respondió. Respuesta explicada: subes la foto, el PDF o el texto de la carta y Haki la resume y dice qué puedes hacer. Mis casos: borradores, documentos y respuestas en un solo lugar, con búsqueda y filtros. Sin registrarse: como invitado se consulta, se chatea y se genera el PDF; la cuenta es para guardar casos. Fácil de leer: cuatro tamaños de letra, compatible con TalkBack y botones de 48 dp o más.">

## Tecnologías

<p>
  <img src="https://skillicons.dev/icons?i=kotlin,androidstudio,gradle,firebase,ts,nodejs,figma,githubactions" alt="Kotlin, Android Studio, Gradle, Firebase, TypeScript, Node.js, Figma y GitHub Actions">
</p>

| Capa | Qué usa |
| --- | --- |
| App | Kotlin 2.3, corrutinas y Flow. Android 7.0 (API 24) o superior. |
| Interfaz | Jetpack Compose, Material 3 y Navigation Compose con rutas tipadas. Sistema de diseño propio, tomado del Figma. |
| Tipografía | Big Shoulders Display en los títulos y Atkinson Hyperlegible, pensada para baja visión, en el texto. |
| Datos | Firebase Auth (correo e invitado) y Cloud Firestore, con reglas que solo dejan ver lo propio. |
| IA | Gemini por medio de Firebase AI Logic, con respuestas en un esquema JSON fijo. |
| PDF | Generado en el teléfono con las clases de Android, sin librerías externas. |
| Alternativa de servidor | Cloud Functions en TypeScript con OpenAI. Está en `functions/` y la app no la usa hoy. |
| Pruebas | 38 unitarias, 62 de captura con Compose Preview Screenshot Testing y 3 instrumentadas. |

## Instalación y uso

Hace falta Android Studio con el SDK 36 y un JDK 17 o superior; sirve el que trae Android Studio.

```bash
git clone https://github.com/victikor-diaz/Haki.git
cd Haki
./gradlew installDebug   # en Windows: gradlew.bat installDebug
```

Con eso la app queda instalada en el teléfono o emulador conectado. También se puede abrir la carpeta en Android Studio y darle a Run.

No hay que configurar nada más para probarla. Sin Firebase, las cuentas, el chat y las explicaciones usan datos simulados que se pierden al cerrar la app; las guías y los PDF funcionan completos. Para usar cuentas reales y Gemini, pon tu `google-services.json` en `app/` y sigue los pasos de [Firebase](docs/TECNICO.md#firebase).

| Comando | Qué hace |
| --- | --- |
| `./gradlew installDebug` | Compila la app y la instala en el dispositivo conectado. |
| `./gradlew assembleDebug` | Genera el APK en `app/build/outputs/apk/debug/`. |
| `./gradlew testDebugUnitTest` | Corre las pruebas unitarias. |
| `./gradlew validateDebugScreenshotTest` | Compara las pantallas con las capturas de referencia. Las referencias se hicieron en Windows. |
| `./gradlew updateDebugScreenshotTest` | Actualiza las referencias después de cambiar una pantalla. |
| `./gradlew connectedDebugAndroidTest` | Corre las pruebas instrumentadas; necesita un dispositivo conectado. |
| `npm --prefix functions ci` | Instala lo necesario para las Cloud Functions, que son opcionales. |
| `npm --prefix functions run build` | Compila las Cloud Functions. |

## Estructura

```
app/src/main/java/com/haki/
  data/              datos, sin interfaz; lo que usa Firebase tiene su versión simulada
    ai/              Gemini, instrucciones de la IA y sus esquemas
    auth/            registro, acceso y recuperación por correo
    cases/           casos guardados, borradores y respuestas
    chat/            conversación con Haki
    petition/        petición y tutela: datos, textos y PDF
    rights/          las 12 guías de derechos
    AppContainer.kt  decide qué repositorios usa la app
  ui/                una carpeta por sección, con su pantalla y su ViewModel
    components/      botones, campos, tarjetas y avisos
    theme/           colores, tipografía, medidas y sombras
    navigation/      rutas y navegación
app/src/test/                  pruebas unitarias
app/src/androidTest/           pruebas en el dispositivo
app/src/screenshotTest/        pantallas que se capturan
app/src/screenshotTestDebug/   capturas de referencia
functions/                     Cloud Functions opcionales, en TypeScript
firestore.rules                reglas de acceso a los datos
docs/                          documentación técnica, licencias e imágenes de este README
.github/workflows/             revisión en GitHub Actions
```

## Documentación técnica

[docs/TECNICO.md](docs/TECNICO.md) explica la arquitectura, qué se guarda en Firestore, cómo funciona la IA, la configuración de Firebase, el PDF, la accesibilidad y las pruebas.

## Autor

Victor Díaz · [victikordiaz.dev](https://victikordiaz.dev) · [github.com/victikor-diaz](https://github.com/victikor-diaz)

Además del código, hice la marca, con la sombrilla y la manilla como elementos gráficos, y el [prototipo en Figma](https://www.figma.com/proto/FteSOQa79HV9oi6t3S2SJP/Haki?node-id=4-17288&t=ewbiVkXhdomnjzMw-0&scaling=min-zoom&content-scaling=fixed&page-id=0%3A1&starting-point-node-id=4%3A17288). El proyecto partió de trabajo de campo con vendedores del centro de Bogotá.

## Licencia

Todos los derechos reservados. El código está publicado para leerlo como muestra de trabajo; copiarlo, modificarlo o usarlo requiere permiso escrito. El nombre Haki, el logo y la identidad visual tampoco están licenciados. Ver [LICENSE](LICENSE).

Créditos de terceros:

- [Atkinson Hyperlegible](https://www.brailleinstitute.org/freefont/), de Braille Institute of America, con licencia SIL OFL 1.1.
- [Big Shoulders Display](https://github.com/xotypeco/big_shoulders), de The Big Shoulders Project Authors, con licencia SIL OFL 1.1.
- Iconos de [Lucide](https://lucide.dev), con licencia ISC; los que vienen de Feather, con licencia MIT.
- Logos de las insignias de [Simple Icons](https://simpleicons.org), con licencia CC0.
