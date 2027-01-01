# CLAUDE.md — MyOnePaceList

App Android (Kotlin + Jetpack Compose) para llevar el avance de **One Pace** y verlo con doblaje latino o subtítulos. Sin login: todo vive en el teléfono. El usuario escribe en español, así que la UI y las respuestas van en español. Diseño aprobado: `docs/superpowers/specs/2026-11-03-myonepacelist-design.md`. Estado y siguientes pasos: `HANDOFF.md`.

## Comandos

```bash
./gradlew testDebugUnitTest            # pruebas de dominio, respaldo y catálogo incluido
./gradlew lintDebug                    # CI lo corre: debe quedar en 0 errores
./gradlew assembleDebug assembleRelease
./gradlew installDebug                 # paquete debug: com.myonepacelist.debug
cd tools/catalog && npm test           # pruebas del lector del RSS
cd tools/catalog && npm run sync       # regenera catalog.json (raíz) y app/src/main/assets/catalog.json
```

Toolchain que ya funciona en esta PC: AGP 9.4.1 (Kotlin integrado: no se aplica `kotlin-android`), Kotlin 2.4.21, Gradle 9.8.1, compileSdk/targetSdk 37, minSdk 26, JDK 21. SDK en `%LOCALAPPDATA%\Android\Sdk`.

## Arquitectura

```
app/src/main/java/com/myonepacelist/
  MyOnePaceApp.kt       AppContainer (DI manual), ImageLoader de Coil, observador que refresca el widget
  data/catalog/         Catalog/Arc/Episode (+ OnePaceLinks), CatalogRepository (assets → caché → remoto), VideoResolver (enlace oficial → Pixeldrain)
  data/progress/        AppState (progreso + ajustes) en UN archivo JSON vía DataStore (StateStore)
  domain/               lógica pura con pruebas: nextEpisode, markUpTo, recordPosition, stats, catalogDiff, BackupCodec,
                        playbackRoute/applyExternalResult (Playback.kt), CatalogGuard (sanea el catálogo)
  ui/                   AppViewModel + MainScreen (nav tipada, hoja de episodio) + pantallas + theme/
  player/               PlayLauncherActivity (entrada invisible: datos móviles → integrado o externo),
                        PlayerActivity/PlayerViewModel/PlayerScreen (Media3 sobre Pixeldrain), Network.kt
  work/                 CatalogSyncWorker (diario) + notificación
  widget/               NextEpisodeWidget (Glance)
tools/catalog/          Node sin dependencias: feed.mjs (RSS), validate.mjs y sync.mjs
.github/workflows/      catalog.yml (diario), ci.yml, release.yml (tag v* → APK firmado)
```

Sin Hilt ni Room a propósito: no hay KSP (frágil con Kotlin 2.4), el proyecto es pequeño y el progreso son ~500 entradas.

## Reglas del proyecto

- **Colores:** solo tokens de `ui/theme/Theme.kt` (`Tokens.accent`, etc.), nunca hex en pantallas. Hay dos paletas (oscura "altamar" y clara "pergamino"). Revisa el contraste en ambas.
- **Tipografía:** Space Grotesk para títulos y números, Inter para el cuerpo. Fuentes variables en `res/font`.
- **Dos idiomas:** `Edition` (ES/EN) cambia todo junto. Las pantallas, el reproductor, el widget y los avisos usan `catalog.forEdition(edition)`, nunca el catálogo crudo. Todo texto visible va en `res/values/strings.xml` (español) y `res/values-en/strings.xml`: `tr(R.string.x)` en Compose (no `stringResource`, que en diálogos y hojas vuelve al idioma del teléfono) y `container.text()` / `context.localized(edition)` fuera de Compose.
- **Lógica nueva:** va en `domain/` como función pura y con prueba en `app/src/test`.
- **No subir a GitHub, no crear tags ni releases** sin confirmación explícita del usuario. La clave de firma (`signing/`, `*.jks`) nunca entra al repo.
- **Reproducir** siempre con `Context.playEpisode()` o `PlayLauncherActivity.intent()` (también el widget), nunca abriendo `PlayerActivity` directo: el launcher aplica "no reproducir con datos" y el reproductor externo.
- **Seguridad:** todo valor del catálogo o de un respaldo que termine en una URL o un intent pasa por `CatalogGuard`/`BackupCodec.decode`. Las Actions van fijadas por SHA (con la versión en comentario).
- **Legal:** la app no aloja ni distribuye video; solo reproduce los enlaces públicos que One Pace publica. No agregar fuentes de video de terceros.

## Datos de One Pace y Pixeldrain (verificado)

- Los datos salen de `https://onepace.net/es-419/watch`, en el payload `self.__next_f.push` → `data.timeline.segments[].parts[].fileGroups[]`. `sub:"es-419", dub:"ja"` = subtitulado; `dub:"es-419"` = doblaje latino. `cut` puede ser `extended` o `alternate_g8` (este último se ignora).
- `part` puede ser decimal (`loguetown-01.5`): es `Double` y `Episode.number` lo formatea.
- El doblaje latino solo existe en ~36 de 477 episodios, y 69 no tienen ningún archivo en español. Toda la UI debe aguantar `dub == null` y `sub == null`.
- 13 archivos solo existen en 480p: usa siempre `Episode.resolveQuality()` para la calidad mostrada y reproducida.
- Imágenes: `OnePaceLinks.image(src, w)` usa `/_next/image`, que solo acepta `q=75` (otro valor da 400) y anchos 640/750/828/1080/1200/1920.
- Streaming: `https://pixeldrain.net/api/file/{id}` responde 206 `video/mp4` con rangos. Los subtítulos vienen quemados en el video. Plan B si falla: visor `pixeldrain.net/u/{id}` en Custom Tab.

## Gotchas aprendidos

- **Navegador de Claude (Brave):** Reddit está bloqueado ("not allowed due to safety restrictions") y no se rodea con espejos. LinkedIn sí funciona: el cuadro de publicar esconde el botón de foto si el texto tiene una URL (genera tarjeta de vista previa, y con `onepace.net` en el texto salía la tarjeta del sitio de One Pace): quitar la tarjeta con su X, luego "Foto" y `file_upload` al `input type=file` del Editor. Con la ventana chica la barra del cuadro se contrae: `resize_window` a ~1280×900. Después de publicar, LinkedIn ofrece promoción de pago: decir "No, gracias".
- **Catálogo:** `.github/workflows/catalog.yml` lee a diario SOLO el RSS `/en/releases/rss.xml` (GitHub recibía 200; desde el 2027-01-01 recibe 403, aunque desde una PC responde 200). Si no se puede leer, el catálogo queda igual y la corrida solo falla tras unos 3 días (`tools/catalog/src/outage.mjs`, que busca el paso "Publicar si cambió" por nombre). El `robots.txt` de onepace.net prohíbe a programas `/go/`, `/api/` y `/<idioma>/watch`: no recorrerlos ni evadir el 403. El RSS no trae IDs de Pixeldrain: los lanzamientos desde `BASELINE` (2026-11-27) llevan `go: ["sub","dub"]`, y `VideoResolver` abre `/go/…` solo cuando el usuario toca reproducir. `sub`/`dub` conservan el ID viejo como respaldo y para la v0.1.0. En la app usa siempre `ep.available()`/`qualities()`, nunca `sub != null`.
- **Inglés:** `Arc.titleEn` y `Episode.en = {title, go}`; el video siempre va por `/go/…?lang=en`. Los títulos salen a diario de `title.properties` del repo público de subtítulos de One Pace (`tools/catalog/src/titles.mjs`; un arco nuevo necesita su clave ahí). La disponibilidad inicial salió una sola vez de su Google Doc de enlaces en inglés. No hay sinopsis oficiales en inglés.
- **Límites del RSS:** título en inglés (se usa "Arco NN"), sin imagen, sinopsis ni duración (`durationMin = 0`, se oculta). No avisa si el español se añade tiempo después de un lanzamiento; con el doblaje es lo habitual (15 de 21 no aparecían).
- **Rendimiento:** la debug va con tirones en Compose (3.45 % de fotogramas atrasados frente a 0.84 % en release). Para medir: `adb shell dumpsys gfxinfo <paquete> reset`, deslizar las pantallas con `adb shell input swipe`, y leer `Janky frames`/percentiles de `dumpsys gfxinfo <paquete>`. Compara siempre debug contra release con la misma ruta.
- **Protección de `main`:** no admite *force push* ni borrado. Dependabot abre PRs cada lunes (Gradle y Actions); no se fusionan solos y los mayores pueden romper la compilación: revisar que CI esté en verde.
- **Comandos para el usuario:** decir siempre dónde se corren. El prefijo `!` solo vale en el prompt de Claude Code; en una ventana de PowerShell se escribe sin `!` y, como su política de ejecución es la de fábrica, con `powershell -NoProfile -ExecutionPolicy Bypass -File <ruta>`.
- **Capturas del teléfono para el README o posts:** `adb exec-out screencap -p`, recortar 140 px arriba (barra de estado con hora e iconos de otras apps) y reducir a 720 px de ancho. No tomar la pantalla de inicio del usuario (widgets personales).
- **Reproductor externo:** se lanza `ACTION_VIEW` (`video/mp4`) con extras de MX Player (`position` Int en ms, `return_result`, `title`). VLC también acepta `position` y devuelve `extra_position`/`extra_duration`; MX y mpv devuelven `position`/`duration`/`end_by`. Probado con VLC: arranca en el minuto guardado y lo devuelve al cerrar.
- **Red medida:** se usa `NET_CAPABILITY_NOT_METERED` (y `TEMPORARILY_NOT_METERED`), no "es celular", así que un hotspot también cuenta como datos.
- **Glance:** lo que va antes de `provideContent` solo corre al iniciar la sesión del widget. Lee el estado dentro de la composición (`collectAsState`/`produceState`). RemoteViews solo admite ciertas vistas: un `<View>` suelto rompe la vista previa (usa `ImageView`). Los bitmaps deben ser software (`allowHardware(false)`).
- **Persistencia del reproductor:** usa `container.scope` (no `viewModelScope`) para que se guarde la posición en `onCleared`.
- **Botón play/pausa:** refleja `playWhenReady`, no `isPlaying`, para no parpadear mientras carga.
- **Catálogo remoto:** un 4xx devuelve `null` (repo aún no publicado), no reintenta.
- **Edge-to-edge:** las barras del sistema siguen el tema de la app (`SystemBars` en `MainScreen.kt`).

## Probar en el teléfono (Pixel 8 Pro, Android 17)

- adb: `"$ANDROID_HOME/platform-tools/adb.exe"`. En Git Bash usa `export MSYS_NO_PATHCONV=1` antes de rutas como `/sdcard/...`.
- Mantén `adb shell svc power stayon usb` activo (el usuario lo pidió; no lo reviertas).
- Capturas: `adb exec-out screencap -p`, reducidas a 480 px de ancho con PIL. Coordenadas reales = coordenadas en la captura × 2.8.
- Los controles del reproductor se ocultan a los 3 s: el primer toque solo los muestra.
- En la pantalla de inicio del usuario hay widgets personales (calendario): **verifica con una captura en qué página estás antes de tocar**.
- **Probar "no reproducir con datos" sin gastar datos:** `adb shell cmd netpolicy set metered-network '"<SSID>"' true` marca el Wi-Fi como medido; al terminar, regrésalo con `undefined`. No imprimas `cmd netpolicy list wifi-networks`, que muestra todas las redes guardadas del usuario.
- **Probar avisos** (solo debug): sirve un `catalog.json` modificado con `python -I -m http.server 8765 --bind 127.0.0.1`, corre `adb reverse tcp:8765 tcp:8765`, compila con `-PcatalogUrl=http://127.0.0.1:8765/catalog.json` y dispara el worker con `adb shell am start -n com.myonepacelist.debug/com.myonepacelist.MainActivity --ez qa_sync true` (repite si la Activity se recreó). Al terminar: borra `files/catalog.json` con `run-as`, quita el reverse y reinstala sin `catalogUrl`.
