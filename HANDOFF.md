# HANDOFF — MyOnePaceList

_Actualizado: 2026-12-26._

## Objetivo

App Android minimalista, estilo MyAnimeList pero solo para One Pace: guardar en qué episodio vas, reproducirlo dentro de la app con doblaje latino o subtítulos y publicarla en un repo público de GitHub (APK en Releases, sin Google Play).

## Estado: completa y probada en el dispositivo

Todo lo del diseño está implementado (`docs/superpowers/specs/2026-11-03-myonepacelist-design.md`) y verificado en el Pixel 8 Pro del usuario (Android 17):

| Función | Resultado en el teléfono |
|---|---|
| Bienvenida "¿Dónde te quedaste?" | ✅ marca vistos los anteriores (Arlong Park 04 → 26 episodios) |
| Reproducir con doblaje latino | ✅ Pixeldrain transmite dentro de la app |
| Reproducir con subtítulos | ✅ subtítulos en español quemados en el video |
| Retomar en el minuto | ✅ 12:32 → "Reanudar en 12:32" → arranca en 12:32 |
| Fin de episodio | ✅ marca visto y pasa solo al siguiente a los 8 s |
| Progreso persistente | ✅ sobrevive a un cierre forzado |
| Arcos y detalle de arco | ✅ filtros, checks, "Quedaste en 0:31" |
| Estadísticas | ✅ cuadran |
| Tema oscuro y claro | ✅ incluidas las barras del sistema |
| Exportar, borrar e importar | ✅ 29 episodios recuperados; también desde la bienvenida |
| Aviso de episodios nuevos | ✅ con catálogo de prueba local; tocarlo abre el episodio |
| Widget | ✅ fondo con la imagen del arco actual, se actualiza en vivo y abre el reproductor |
| Reproductor externo (VLC) | ✅ selector de Android → VLC arranca en el minuto guardado y al cerrar devuelve la posición (24:14 guardado) |
| No reproducir con datos | ✅ con red medida pregunta antes; "Reproducir igual" abre el reproductor; si la red pasa a medida a media reproducción, pausa y ofrece "Seguir con datos"; al volver el Wi-Fi quita el aviso |

Verificación automática: `testDebugUnitTest` (32 pruebas) y `tools/catalog` (7 pruebas) pasan, `lintDebug` da 0 errores, y debug y release (R8, ~4 MB) compilan.

## Auditoría de seguridad (2026-11-03)

Corregido: el catálogo remoto se sanea (`CatalogGuard`) y se limita a 5 MB; el generador rechaza IDs, slugs o imágenes raros; los respaldos importados se limitan a 2 MB y se sanean; los resultados del reproductor externo se acotan; Media3 ya no sigue redirecciones https→http; las Actions están fijadas por SHA, CI corre con `contents: read`, `persist-credentials: false`, sin `${{ }}` dentro de `run`, y el release se compila sin caché, borra el keystore y publica `SHA256SUMS.txt`.
Sin hallazgos: secretos en el historial, claves en el repo, logs, WebView, componentes exportados de más, cleartext en release, PendingIntent mutables.
Los commits usan el correo noreply de GitHub del usuario (el Gmail se reescribió antes del primer push).

## Publicado (2026-11-03)

- **Repo público:** https://github.com/ImFrankMtzz/myonepacelist (`githubUser=ImFrankMtzz`; el nombre va en minúsculas, también en la URL del catálogo). CI en verde.
- **Release v0.1.0:** https://github.com/ImFrankMtzz/myonepacelist/releases/tag/v0.1.0. APK firmado (cert SHA-256 `a4753e76…786f`, `CN=MyOnePaceList`) + `SHA256SUMS.txt`, verificados tras descargarlos. Secrets `SIGNING_*` cargados en el repo.
- **Clave de firma:** solo en `signing/` (fuera de git; verificado que nunca entró al historial ni al remoto). Si se pierde no hay actualizaciones que se instalen encima.
- **LinkedIn:** post publicado con 4 capturas (inicio, ajustes, reproductor, arcos) y el enlace al repo. Se rechazó la promoción de pago.
- **README** con galería de capturas (`docs/screenshots/`).
- **Ajustes del repo:** descripción y 7 *topics*; wiki apagada; escaneo de secretos y su bloqueo activos; alertas de Dependabot y actualizaciones de seguridad activas; reporte privado de vulnerabilidades activo; `main` protegida solo contra *force push* y borrado (sin exigir PR, para que la tarea de la PC suba directo; si alguna vez hay que reescribir historia, hay que relajar esa regla un momento). Archivos: `SECURITY.md`, `.github/dependabot.yml` (semanal, Gradle y Actions, menores/parches agrupados), plantilla de issue y `config.yml`.
- **Dependabot (2026-12-26):** PR #7 (Actions) con CI en verde; PR #9 (Gradle, 9 librerías) **falla** en `checkDebugAarMetadata`: Compose 1.13.1 y Coil 3.7.0 piden herramientas más nuevas. Ninguno fusionado. Sin alertas de seguridad abiertas.

## Catálogo automático: por RSS (v0.2.0)

- **Por qué:** el 2026-12-06 One Pace quitó los IDs de Pixeldrain de su página y puso enlaces `/go/…`. Además su `robots.txt` prohíbe a programas `/watch` y `/go/`. El lector viejo, `local-sync.ps1` y la tarea de Windows se eliminaron; **la PC ya no interviene**. Queda sin uso el clon `%USERPROFILE%\myonepacelist-catalog-sync` (se puede borrar).
- **Ahora:** `catalog.yml` lee el RSS a diario y publica lo nuevo; la app abre el enlace oficial al tocar reproducir. Comprobado: GitHub lee el RSS (HTTP 200). El RSS coincidió con la página en 92 de 93 lanzamientos con subtítulos latinos y 6 de 6 con doblaje.
- **Compatible con la v0.1.0:** ignora `go` y sigue usando el ID anterior; un episodio totalmente nuevo le aparecerá "sin español" hasta actualizar.
- **Verificado:** 37 pruebas de la app, 10 del lector, lint 0 errores, debug y release compilan.
- **Hecho:** (1) ✅ probado en el Pixel el 2026-12-26: Fishman Island 04 abre por el enlace oficial en 1080p (32:32, la reedición) y el reproductor externo recibe el video; (2) ✅ fusionado (PR #10) y **Catálogo** corrió completo en GitHub; (3) ✅ v0.2.0 publicada, con checksum y firma verificados (mismo certificado que la v0.1.0). Queda por ver el primer commit automático con un cambio real.
- **Límite conocido:** el RSS no avisa cuando se añade español (sobre todo doblaje) a un lanzamiento ya publicado. Solución de fondo: una fuente oficial, pidiéndola a One Pace.

## Español e inglés (v0.3.0, publicada el 2026-12-26)

- Un ajuste (bienvenida y Ajustes) cambia menús, títulos y videos; mismo progreso. Quien ya usaba la app sigue en español; los nuevos empiezan con el idioma del teléfono. Si un episodio falta en el idioma elegido, botón para verlo en el otro.
- Cobertura: inglés 478 de 479 episodios (falta Post-Enies Lobby 06); español 409.
- El lector ahora crea arcos nuevos (One Pace ya prepara **Elbaph**).
- Verificado: enlaces `lang=en` (sub y dub) llegan a archivos `[En Sub]`/`[En Dub]`; 45 pruebas de la app, 13 del lector, lint 0 errores, debug y release compilan.
- Probado en el Pixel (2026-12-26): español igual que antes; cambio a inglés inmediato y con el mismo avance; doblaje y subtítulos en inglés a 1080p; Egghead 23 desde español con "Ver en inglés"; tema oscuro. Se corrigió la etiqueta del reproductor, que decía "Doblaje latino" en un video en inglés. Sin ver a simple vista: widget y notificación en inglés.
- Publicada con checksum y firma verificados (mismo certificado). La bienvenida con selector de idioma se probó en el Pixel. README, SECURITY y plantilla de issues están en inglés y español (`docs/screenshots/en/`).

## Pendiente (lo hace el usuario)

1. **Copiar `signing/` a un lugar seguro** (USB / gestor de contraseñas). Lo único irrecuperable.
2. Comprobar que su cuenta de GitHub tiene **2FA**.
3. **Escribir al equipo de One Pace** para pedir permiso a GitHub Actions o una fuente oficial: Discord `discord.com/invite/pacing`, X `@OnePaceProject` o modmail de r/onepace (no hay correo publicado). El borrador del mensaje (en inglés) quedó solo en la conversación.
4. Decidir qué app usa en el teléfono (ver abajo), el PR #1 de Dependabot y la *deploy key*.
5. Opcional: imagen social del repo (solo se sube desde la web de GitHub); *attestation* de procedencia en `release.yml` (`actions/attest-build-provenance`) y un `v0.1.1`.

## Difusión (aplazada por el usuario)

- Reddit está **bloqueado** para el navegador de Claude (ni `navigate` ni `WebFetch`): el usuario publica a mano y Claude prepara el texto con las reglas que pegue.
- r/onepace (en inglés) permite apps alternativas solo si son de código abierto y sus releases las compila un pipeline público: **la app cumple**. No enlazar sitios no oficiales (rentry, buymeacoffee…); título sin spoilers; las capturas de inicio y reproductor muestran Isla de Drum y a Vivi (mejor usar ajustes y arcos). El texto de reglas que pegó el usuario salía **cortado a mitad de la regla 7**: puede faltar el final y más reglas.
- Desde la v0.3.0 la app está en inglés, así que publicar en r/onepace ya tiene sentido. No se encontró una comunidad en español verificable. Cuentas nuevas: empezar comentando y no repetir el mismo post en varias a la vez.

## Estado del teléfono

- Instalada solo la debug (`com.myonepacelist.debug`, URL de catálogo correcta). El usuario desinstaló todo y restauró su progreso: 49 episodios, ya en la pantalla principal. Se perdieron el widget y los permisos de notificaciones: hay que volver a añadir el widget y activar los avisos.
- Respaldo en el formato de la app (18:05, 50 episodios, Isla de Drum 02 en 23:58): `/sdcard/Download/myonepacelist-respaldo-2026-11-03.json`.
- **Rendimiento (medido con `dumpsys gfxinfo`, pantalla de 120 Hz):** la debug va con tirones; la release es unas 4 veces mejor. Misma ruta de deslizamientos: debug 3.45 % de fotogramas atrasados (74/2144, p99 34 ms, 73 "hilo de UI lento") frente a release 0.84 % (15/1783, p99 23 ms, 10). Es el costo normal de Compose en debug, no un fallo de la app. Recomendado: usar la release en el día a día. Para pasarse: exportar en la debug (o usar el respaldo de Descargas), instalar el APK del Release, "Restaurar un respaldo", y luego quitar la debug. La release es una app aparte (otra firma): no comparte datos.
- Una desinstalación borra el progreso: antes de desinstalar la debug, exportarlo (Ajustes → Exportar).
- `stay_on_while_plugged_in = 2` (pedido por el usuario; se queda así).

## Ideas para después (no comprometidas)

- Picture-in-picture en el reproductor.
- Mostrar en el detalle del arco las versiones extendidas (`extended`, ya están en el catálogo).
- Usar en la UI la duración real del archivo cuando se conozca (el catálogo redondea; el 06 dice 25 min y dura 26:57).
- ✅ Capturas en `docs/screenshots/` y en el README (se tomaron en el Pixel con `adb screencap`, recortando la barra de estado).
