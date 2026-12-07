# LoL SkinScope

App Android (Kotlin + Jetpack Compose) para consultar skins de League of Legends: catálogo,
skins que posees, audios de campeones, estadísticas locales de la colección y sincronización de
marcas entre dispositivos.

## Estado

**Fase 1 completada** — catálogo local de campeones y skins con:

- Listado y búsqueda de campeones (filtros por nombre y alias, ignorando mayúsculas).
- Detalle de campeón: splash, título, tags localizados, lore completo y licencia de skins.
- Skins con precios (RP / Esencia Mítica), rareza, sinergias (skin lines) y marca de legado.
- **Reproductor embebido de SkinSpotlights**: cada skin abre un video de YouTube dentro de la app
  (resolución automática del videoId vía búsqueda en el canal + embed con referer propio).
  El modal persiste al rotar, va a pantalla completa en horizontal con barras inmersivas y
  soporta el botón de fullscreen del reproductor.
- **Idioma conmutable** (Español MX / English NA) desde la barra superior: re-sincroniza el
  catálogo y todo el contenido (nombres, títulos, lore, skin lines, precios) y la interfaz.
- Lore completo precargado en segundo plano tras cada sincronización (Data Dragon por campeón).
- Catálogo sincronizado en Room (esquema v5) con versionado por parche, esquema e idioma.

**Fase 2 completada** — colección personal y filtros:

- **Skin favorita por campeón**: icono de corazón en cada card de skin (dorada si es favorita).
- **Skins en posesión**: texto "En posesión" (verde) / "No obtenido" (gris) junto al botón de
  reproducir video; tocar alterna la marca.
- Las marcas viven en la tabla Room `skin_flags` (DB v5), separadas del catálogo para no perderse
  al re-sincronizar.
- **Vista de skins favoritas** y **vista de skins en posesión** (íconos corazón/inventario en la
  barra de Campeones), reutilizando el formato de cards y el reproductor de video.
- **Búsqueda y filtros de skins** en ambas vistas: texto (skin o campeón), chips de rareza
  (épica, legendaria, mítica, etc.), legado y limpiar filtros.
- Card de skin unificada en `ui/skins/SkinCard.kt`, compartida por detalle y colecciones. El título
  muestra solo el nombre de la skin (p. ej. `Aatrox Justiciero`); el nombre del campeón ya no se
  repite debajo, aunque sigue disponible para búsqueda y orden en las vistas de colección.
- **Estado actual:** build y tests unitarios en verde (`assembleDebug testDebugUnitTest`).

**Fase 3 completada** — cuentas y sincronización:

- **Auth**: sesión anónima automática y opción de vincular Google con Credential Manager conservando
  el mismo `uid`; cerrar sesión no borra la caché local.
- **Marcas por cuenta**: `skin_flags` usa PK `(uid, skinId)`; cada cuenta tiene su propia colección
  y la UI reacciona al cambiar de sesión. Las marcas previas se reclaman para la primera cuenta
  (`uid = "legacy"`).
- **Sincronización con Firestore** (`users/{uid}/skinFlags/{skinId}`) con persistencia offline: el
  merge usa un reloj lógico (Lamport `revision` + `updatedBy`), sin depender del reloj del equipo.
- **Pantalla «Cuenta y sincronización»** (hoy pestaña Perfil de la barra inferior): estado de sesión,
  vincular Google, cerrar sesión, sincronizar ahora y último sync.
- Estado: `assembleDebug testDebugUnitTest` en verde y verificado en dispositivo físico
  (sesión anónima, vinculación con Google y sincronización).

**Fase 4 completada** — audios de campeones y skins:

- Botón de audio en cada SkinCard y acción de voz base en la cabecera del detalle.
- VO por skin/base desde [lolsound.com](https://lolsound.com/) (tercero no oficial), en inglés o español latino según idioma de la app.
- Si una skin no tiene voces propias, se muestra estado vacío; los audios que fallen al reproducir se omiten automáticamente.
- Reproductor en bottom sheet (MediaPlayer streaming) con play/pausa, anterior/siguiente, seek, secciones y atribución.
- **Etiquetas localizadas**: en español latino se traducen los eventos (`Death` → `Muerte`,
  `Move First` → `Primer movimiento`, etc.) y se resuelven las referencias a campeón/skin de
  `First Encounter`, `Kill` y `Move First Ally/Enemy` usando el nombre completo de la skin
  (`First Encounter Jinx Skin38` → `Primer encuentro Jinx Michi Guerrera`). En inglés se conserva
  el texto original, pero también se reemplaza la referencia por el nombre completo de la skin.
  Las etiquetas de habilidades (`Q/W/E/R`, `Spell`, `cast`, `hit/miss`) se dejan intactas.

**Fase 6 completada** — estadísticas locales de la colección:

- **Barra inferior fija** en la pantalla principal: Estadísticas | Inicio | Perfil, con el estado de
  cada pestaña conservado al cambiar y el botón atrás del sistema volviendo a Inicio.
- **Perfil** reutiliza la pantalla de cuenta (sesión, Google, sync) ahora como pestaña, sin botón
  de volver; el icono de cuenta se retiró de la barra superior de Campeones.
- **Resumen**: skins poseídas, campeones con al menos una skin poseída, completitud global y valor
  estimado en RP / Esencia Mítica (solo skins no base).
- **Gráficas**: barras por rareza y top 5 campeones por skins poseídas con iconos en el eje
  inferior, además de la dona de cobertura de campeones con filtros por rol.
  - La distribución por rareza usa las gemas locales `gem_*.png` (épica, legendaria, mítica,
    trascendente, definitiva y exaltada). `Rara` y las categorías sin icono no se grafican, pero
    siguen contando en los totales de la colección.
  - Los campeones se muestran con su retrato circular (`Champion.imageUrl`), con inicial como
    respaldo; el número de skins aparece sobre cada barra.
  - Las columnas, barras e iconos se adaptan al ancho disponible, eliminando los recortes de
    nombres largos. [Vico](https://github.com/patrykandpatrick/vico) 3.3.1 se conserva para la dona.
- Agregación pura y testeada en `ui/stats/CollectionStats.kt` (`CollectionStatsTest`) más
  `StatsViewModelTest`; build, tests y `lintDebug` en verde.

## Fuentes de datos

- [lolsound.com](https://lolsound.com/): voces de campeones/skins (tercero no oficial). Audio © Riot Games.

- La API oficial de Riot **no expone** las skins que posee un jugador: se marcan manualmente
  (Fase 2) y se guardan localmente en Room (`skin_flags`).
- Cloud Firestore: marcas por usuario en `users/{uid}/skinFlags`, con reglas en `firestore.rules`
  y caché offline por defecto. La fusión usa reloj lógico (Lamport), no la hora del dispositivo.
- El historial de disponibilidad en tienda y las predicciones por temática se descartaron (Fase 5
  cancelada): no hay API oficial ni fuente comunitaria estable; las estadísticas son locales.

## Detalle técnico del idioma

Los datos guardados en Room vienen con el idioma elegido; como Data Dragon/CommunityDragon
entregan tags (`Mage`) y rarezas (`kEpic`) solo en inglés, estos se almacenan crudos y la UI los
traduce por recursos (`tag_mage`, `skin_rarity_*`), cambiando al instante con el idioma. La
interfaz de la app usa `values/` (español MX) y `values-en/`; el idioma se aplica en
`attachBaseContext` y se recrea la Activity al cambiarlo.

## Roadmap

1. ✅ Fase 0: entorno, proyecto, build y conexión a Data Dragon
2. ✅ Fase 1: catálogo local (Room) + listado y detalle de campeones/skins + video in-app + idioma
3. ✅ Fase 2: colección personal (favoritas/en posesión) + filtros y búsqueda de skins
4. ✅ Fase 3: Firebase (auth anónima/Google, Firestore), marcas por cuenta y sincronización
5. ✅ Fase 4: audios de campeones y skins (lolsound) y etiquetas localizadas
6. ❌ Fase 5: historial de tienda y predicciones por temática — cancelada (sin fuente fiable)
7. ✅ Fase 6: estadísticas locales de la colección, gráficas con iconos y Vico
8. Fase 7: pulido de interfaz y aplicación, accesibilidad, corrección de errores y tests
