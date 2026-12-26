# MyOnePaceList

App Android minimalista para llevar tu avance de **[One Pace](https://onepace.net/es-419)**, la re-edición sin relleno de One Piece hecha por fans, y verla con **doblaje latino** o **subtítulos en español**.

Es como una lista estilo MyAnimeList, pero enfocada solo en One Pace: sin cuentas, sin anuncios y sin rastreo. Tu progreso vive en tu teléfono.

**In English:** MyOnePaceList is a free, open-source Android app to track your progress through One Pace and watch it with English subtitles or dub (or in Latin American Spanish). No accounts, ads or tracking; it hosts no video. Download the APK from [Releases](../../releases) and pick English on the first screen. Unofficial fan project, not affiliated with One Pace.

## Capturas

<p align="center">
  <img src="docs/screenshots/home.png" alt="Inicio: continuar donde te quedaste" width="23%">
  <img src="docs/screenshots/arcs.png" alt="Arcos con su avance" width="23%">
  <img src="docs/screenshots/stats.png" alt="Estadísticas" width="23%">
  <img src="docs/screenshots/settings.png" alt="Ajustes de reproducción" width="23%">
</p>
<p align="center">
  <img src="docs/screenshots/player.png" alt="Reproductor integrado" width="80%">
</p>

## Qué hace

- **¿Dónde te quedaste?**: en el primer uso eliges arco y episodio, y la app marca como vistos todos los anteriores.
- **Continuar**: un toque y retomas el episodio en el minuto exacto donde lo dejaste.
- **Español e inglés**: un solo ajuste cambia menús, títulos y videos, con el mismo progreso. Si un episodio falta en tu idioma, la app te ofrece verlo en el otro.
- **Doblaje latino o subtítulos** por episodio, en 480p, 720p o 1080p. Si un episodio aún no tiene doblaje, la app lo indica y usa los subtítulos.
- **Reproductor integrado** (Media3). Guarda tu posición cada 5 segundos, marca el episodio como visto al pasar el 90 % y pasa solo al siguiente. Si Pixeldrain pide verificación, ofrece abrir el episodio en el navegador.
- **Reproductor externo** (opcional): abre los episodios en VLC, MX Player, mpv u otra app de video. Si tu reproductor avisa en qué minuto te quedaste (VLC, MX Player y mpv lo hacen), la app lo guarda.
- **No reproducir con datos móviles** (opcional): con datos te pregunta antes de empezar, y si a media reproducción pasas del Wi-Fi a datos, pausa el video.
- **Arcos y episodios** con el avance de cada arco, filtros (pendientes, con doblaje) y "marcar visto hasta aquí".
- **Estadísticas**: porcentaje completado, horas vistas y por delante, y avance por arco.
- **Widget** de pantalla de inicio con tu siguiente episodio sobre la imagen del arco en curso; se añade desde Ajustes.
- **Avisos** cuando One Pace publica episodios nuevos o doblaje nuevo (opcional).
- **Respaldo**: exporta e importa tu progreso como archivo JSON para cambiar de teléfono.
- Tema oscuro y claro.

## Instalación

Descarga el APK más reciente desde [Releases](../../releases) e instálalo en tu Android (8.0 o superior). Android te pedirá permitir la instalación desde tu navegador o gestor de archivos.

## Cómo se mantiene al día

```
RSS de One Pace ──(GitHub Action diaria)──> catalog.json en este repo ──(la app, 1 vez al día)──> tu teléfono
```

- `tools/catalog/` lee el [RSS oficial de lanzamientos](https://onepace.net/en/releases/rss.xml) de One Pace y añade a `catalog.json` los episodios nuevos o reeditados, indicando si traen subtítulos o doblaje en español latino y en inglés. Los títulos en inglés son de [One Pace](https://github.com/one-pace/one-pace-public-subtitles).
- `.github/workflows/catalog.yml` lo corre una vez al día y hace commit solo si algo cambió. Solo lee el RSS, porque el `robots.txt` de onepace.net pide a los programas no entrar a sus páginas de video.
- En los episodios nuevos, la app abre el enlace oficial de One Pace en el momento en que tocas reproducir; los anteriores usan el archivo de Pixeldrain ya guardado en el catálogo.
- La app trae una copia del catálogo, así que funciona sin internet, y descarga la versión nueva desde este repositorio.

## Seguridad y privacidad

- Sin cuentas, sin anuncios, sin analíticas. La app pide internet, estado de la red (para el ajuste de datos móviles) y notificaciones (opcional). WorkManager, que hace la revisión diaria del catálogo, añade además `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` y `FOREGROUND_SERVICE`: sirven para reprogramar esa revisión tras reiniciar el teléfono, no para otra cosa.
- El catálogo descargado se valida antes de usarse: IDs de Pixeldrain, rutas de imagen y slugs que no tengan el formato que publica One Pace se descartan, tanto en la Action que lo genera como en la app.
- Para reportar una vulnerabilidad, mira [SECURITY.md](SECURITY.md): se hace en privado desde la pestaña Security.
- Los respaldos importados se validan (tamaño, formato y valores) y lo que reporta un reproductor externo se acota a valores razonables.
- La versión release no permite tráfico sin cifrar. Las Actions están fijadas por SHA y el APK de cada Release lleva su `SHA256SUMS.txt`.

## Desarrollo

Requisitos: JDK 17+ (probado con 21), Android SDK y Node 20+ para el script del catálogo.

```bash
# App
./gradlew testDebugUnitTest assembleDebug     # pruebas + APK debug
./gradlew installDebug                        # instalar en un teléfono conectado por USB

# Catálogo
cd tools/catalog
npm test                                      # pruebas del lector
npm run sync                                  # actualizar catalog.json desde el RSS
```

En `gradle.properties`, `githubUser` indica de qué repositorio descarga la app el catálogo. En CI se toma solo del dueño del repo.

### Estructura

```
app/src/main/java/com/myonepacelist/
├─ data/catalog/   modelos del catálogo y repositorio (incluido + remoto)
├─ data/progress/  progreso y ajustes (DataStore, un solo JSON)
├─ domain/         lógica pura: siguiente episodio, estadísticas, respaldo (con pruebas)
├─ ui/             pantallas Compose y tema
├─ player/         reproductor Media3
├─ work/           revisión diaria del catálogo y notificaciones
└─ widget/         widget Glance
```

Stack: Kotlin, Jetpack Compose (Material 3), Navigation, DataStore, kotlinx.serialization, Media3 ExoPlayer, Coil, WorkManager y Glance.

### Publicar una versión

1. Crea una clave de firma una sola vez y guárdala fuera del repo: `keytool -genkeypair -v -keystore release.jks -alias myonepacelist -keyalg RSA -keysize 4096 -validity 10000`
2. En *Settings → Secrets and variables → Actions* agrega `SIGNING_KEYSTORE_BASE64` (el `.jks` en base64), `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` y `SIGNING_KEY_PASSWORD`.
3. Sube `versionCode`/`versionName` en `app/build.gradle.kts`, crea un tag `vX.Y.Z` y súbelo. El workflow `release.yml` adjunta el APK al Release.

> Guarda bien esa clave: sin ella no podrás actualizar la app ya instalada.

## Aviso legal

MyOnePaceList es un proyecto de fans, sin afiliación con One Pace, Toei Animation ni Shueisha. No aloja ni distribuye video: reproduce los archivos que el equipo de One Pace publica en onepace.net y que sirve Pixeldrain. Todo el crédito de las ediciones es del [equipo de One Pace](https://onepace.net/es-419/about). One Piece © Eiichiro Oda / Shueisha, Toei Animation.

## Licencia

Código bajo licencia [MIT](LICENSE). Tipografías Inter y Space Grotesk bajo la [SIL Open Font License](licenses/).
