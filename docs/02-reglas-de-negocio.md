# Reglas de Negocio y Restricciones — Mosaico

Todas las constantes de negocio están centralizadas en [AppMediaConfig.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/config/AppMediaConfig.kt) y [MediaPresets.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/config/MediaPresets.kt), evitando valores quemados dispersos en la UI o servicios.

---

## 1. Modos de Creación y Límites de Fotografías

| Modo | Mínimo de fotos | Máximo de fotos | Salida |
| :--- | :---: | :---: | :--- |
| **Collage de Fotos (Estático)** | `1` (`MIN_PHOTOS_COLLAGE`) | `9` (`MAX_PHOTOS_COLLAGE`) | Imagen `.jpg` (calidad `95`) |
| **Collage de Fotos (Animado)** | `1` (`MIN_PHOTOS_COLLAGE`) | `9` (`MAX_PHOTOS_COLLAGE`) | Video `.mp4` (`30 FPS`, H.264) |
| **Coser Fotos (`STITCH`)** | `2` (forzado si el estilo es `STITCH`) | `9` | Tira continua `.jpg` o `.mp4` (si tiene animación) |
| **Video con Música** | `2` (`MIN_PHOTOS_VIDEO`) | `15` (`MAX_PHOTOS_VIDEO`) | Video `.mp4` (`30 FPS`, H.264 + AAC) |

- **Regla de cambio de modo**: Al cambiar de modo (por ejemplo de Video con 12 fotos a Collage), `CreationPipelineOrchestrator.selectMode()` recorta automáticamente la lista al máximo permitido por el nuevo modo y recalcula la plantilla recomendada salvo que el usuario ya haya fijado un estilo manual (`userPinnedCollageStyle`).
- **Regla de duplicados al seleccionar**: En `PhotoSelectionScreen`, el orden de selección se indexa con `putIfAbsent` para preservar la primera posición asignada si existen URIs repetidas.

---

## 2. Separación Estricta de Controles (Collage vs. Video)

- **Modo Collage**: Muestra únicamente 5 pestañas específicas de composición visual (`Estilos`, `Formato`, `Bordes`, `Animar`, `Texto`). **Nunca** muestra controles de música, duración por foto ni filtros de slideshow de video.
- **Modo Video**: Muestra 3 pestañas específicas (`Efectos`, `Texto`, `Música`).
- **Sin ocasiones temáticas forzadas**: Se eliminó el concepto rígido de "ocasiones" en favor de libertad total de estilos, colores personalizados (paleta + selector HSV) y dedicatorias editables.

---

## 3. Proporciones y Dimensiones de Exportación

Definidas en `ExportAspectRatio`:

| Identificador | Etiqueta | Dimensiones Base | Uso Recomendado |
| :--- | :---: | :---: | :--- |
| `SQUARE_1_1` | `1:1` | `1080 × 1080` | Perfil y publicaciones |
| `PORTRAIT_4_5` | `4:5` | `1080 × 1350` | Feed vertical clásico |
| `CLASSIC_3_4` | `3:4` | `1080 × 1440` | Postal impresa |
| `VERTICAL_9_16` | `9:16` | `1080 × 1920` | Estados de WhatsApp e historias |
| `POSTER_2_3` | `2:3` | `1080 × 1620` | Fotografía tradicional |
| `LANDSCAPE_16_9` | `16:9` | `1920 × 1080` | Pantalla completa |

### Reglas especiales para **Coser Fotos (`STITCH`)**
- Cuando un estilo tiene `stitchDirection` igual a `VERTICAL` u `HORIZONTAL`:
  - El número de celdas se genera dinámicamente igual al número de fotos seleccionadas (`2..9`).
  - Cada segmento aporta `640 px` (`STITCH_SEGMENT_PX`) en el eje de costura.
  - **Límite para `.jpg` estático**: Hasta `3840 px` (`MAX_STITCH_JPG_DIMENSION`).
  - **Límite para `.mp4` animado**: Hasta `1920 px` (`MAX_VIDEO_CODEC_DIMENSION`) y **alineado obligatoriamente a múltiplos de `16 px`** (`align16`) para compatibilidad estricta con codificadores hardware H.264.

---

## 4. Reglas del Editor de Bordes, Márgenes y Formas

Configuradas en `CollageBorderSpec`:
- **Grosor del contorno por foto (`cellStrokeWidthDp`)**: `0f .. 14f dp` (por defecto `0f dp`). Al elegir un color o estilo de contorno distinto de `SOFT_SHADOW` cuando el grosor es `< 0.5f`, se activa automáticamente en `3f dp` para feedback visual inmediato.
- **Estilos de contorno (`CellBorderStyle`)**:
  - `SOLID`: Línea continua limpia.
  - `DASHED`: Línea punteada estilo costura (`DashPathEffect`).
  - `DOUBLE`: Doble contorno concéntrico con trazo interno claro.
  - `SOFT_SHADOW`: Sombra suave proyectada bajo cada forma.
- **Margen exterior (`outerMarginDp`)**: `0f .. 40f dp` (por defecto `14f dp`).
- **Separación interior (`innerSpacingDp`)**: `0f .. 28f dp` (por defecto `10f dp`). Para polígonos diagonales (`POLYGON`) se reduce el margen interno (`0.22x`) para mantener los cortes alineados.
- **Redondeo de esquinas (`cornerRadiusDp`)**: `0f .. 36f dp` (por defecto `14f dp`).
- **Tarjetas Polaroid (`polaroidStyle = true`)**: Dibujan papel blanco editorial (`#FFFFFEFC`) con sombra inferior y reserva de pie de foto (`20 %` inferior), omitiendo el contorno de celda estándar.
- **Marco exterior (`FrameStylePreset`)**: `NONE`, `THIN_BORDER`, `DOUBLE_LINE`, `FESTIVE_DOTS` con color personalizable.
- **Pie editorial en Collage**: Si la dedicatoria está en posición `BOTTOM`, `ThematicDecorationRenderer` reserva automáticamente el `20 %` inferior (`EDITORIAL_FOOTER_RATIO`) debajo de la cuadrícula de fotos para que el texto nunca tape las caras ni se recorte.

---

## 5. Reglas de Collages Animados

- Si `selectedCollageAnimation == null`, el collage se exporta como **imagen `.jpg` estática**.
- Si se selecciona cualquier animación del catálogo JSON, la exportación cambia automáticamente a **video `.mp4` animado** (sin audio) y `ExportResultScreen` lo reproduce con `ExoPlayer`, lo guarda en `Movies/Recuerdos` y lo comparte con MIME `video/mp4`.
- **Duración configurable**: `3.0 s .. 10.0 s` (`MIN_ANIM_COLLAGE_DURATION_MS = 3000L`, `MAX_ANIM_COLLAGE_DURATION_MS = 10000L`, pasos de `0.5 s`).
- **Partículas decorativas**: Activadas por defecto (`showCollageParticles = true`) y con interruptor individual cuando la animación define `particles`.

---

## 6. Reglas de Video, Transiciones y Música

- **Duración por foto**: `1.5 s .. 8.0 s` (rápidos: `2s, 3s, 4s, 6s`; por defecto `3.0 s`).
- **Duración de transición**: `0.2 s .. 2.0 s` (por defecto `0.6 s`), **siempre acotada a un máximo de la mitad de la duración por foto** (`videoPhotoDurationMs / 2L`) para evitar superposiciones inválidas.
- **Efectos combinables**: `SOFT_FADE`, `KEN_BURNS`, `SLIDE`, `ZOOM_IN`, `SUBTLE_TILT` (pueden activarse varios a la vez; por defecto `SOFT_FADE` + `KEN_BURNS`).
- **Filtros de color**: `ORIGINAL`, `WARM`, `LUMINOUS`, `VINTAGE`, `BLACK_AND_WHITE`, calculados mediante matrices RGBA consistentes entre vista previa y Media3.
- **Música (3 fuentes)**:
  1. `BUNDLED_OFFLINE`: Pistas en `res/raw/` descubiertas de forma segura por reflexión.
  2. `ONLINE_CATALOG`: Consulta bajo demanda a `https://api.freetouse.com/v3/music/tracks` con filtros de ambiente y buscador. Solo descarga el archivo a `cacheDir/music_cache` si el usuario escucha o elige una canción.
  3. `DEVICE_STORAGE`: Selector del sistema (`audio/*`) para MP3/M4A locales.
- **Escucha previa**: Limitada automáticamente a `15 s` (`PREVIEW_AUDIO_LIMIT_MS`) mediante `ExoPlayer` y detenida al salir del Estudio o iniciar exportación.
- **Volumen y Fade-Out**: Rango `10 % .. 100 %` (por defecto `85 %`), bucle automático si el video dura más que la canción y fundido de salida en los últimos `2000 ms`.

---

## 7. Privacidad, Almacenamiento y Tema

- **Privacidad 100 % local**: Ninguna foto, texto ni video compilado sale del dispositivo. La única conexión opcional a internet es la pestaña *Biblioteca* dentro de Música en modo Video.
- **Guardado público (`MediaStore`)**:
  - Imágenes `.jpg` → `Pictures/Recuerdos`
  - Videos `.mp4` (de Video o Collage Animado) → `Movies/Recuerdos`
  - Usa `IS_PENDING = 1` durante la escritura para evitar archivos corruptos visibles en la galería.
- **Compartir (`FileProvider`)**: Autoridad `${applicationId}.fileprovider` configurada en `res/xml/file_paths.xml` para envío directo por WhatsApp u otras apps.
- **Tema de la app (`AppThemeMode`)**: `SYSTEM` (*Automático*, por defecto), `LIGHT` (*Claro*) y `DARK` (*Oscuro*), persistido en `SharedPreferences` (`ThemePreferenceStore`).
