# Arquitectura del Sistema — Mosaico

> **Mosaico** sigue una arquitectura limpia desacoplada basada en los principios **SOLID**, **Inversión de Dependencias (DIP)**, **Responsabilidad Única (SRP)** y el patrón **Orquestador**, diseñada para procesar imágenes y videos 100 % localmente en el dispositivo con **Jetpack Compose**, **Skia Canvas**, **MediaCodec** y **Jetpack Media3**.

---

## 1. Mapa de Paquetes (`com.example.mosaico`)

| Paquete | Responsabilidad | Archivos Clave |
| :--- | :--- | :--- |
| `config` | Cero valores quemados: constantes de medios, límites, paletas, presets y esquemas JSON. | `AppMediaConfig.kt`, `MediaPresets.kt`, `CollageJsonModels.kt` |
| `domain` | Modelos inmutables del dominio e interfaces/puertos puros (DIP). Sin dependencias de UI. | `DomainModels.kt`, `Ports.kt` |
| `services` | Implementaciones especializadas de un solo propósito (SRP) para decodificación, renderizado, exportación, música y almacenamiento. | `SafeBitmapDecoderService.kt`, `JsonCollageCatalogService.kt`, `CollageShapePathBuilder.kt`, `CollageAnimationEvaluator.kt`, `ThematicDecorationRenderer.kt`, `CollageCanvasRendererService.kt`, `AnimatedCollageVideoExporterService.kt`, `VideoSlideshowExporterService.kt`, `VolumeAndFadeOutAudioProcessor.kt`, `MusicCatalogAndCacheService.kt`, `AudioPreviewPlayerService.kt`, `MediaStorePublisherService.kt`, `ThemePreferenceStore.kt` |
| `orchestrator` | Estado reactivo único (`CreationUiState`) y coordinación secuencial/asíncrona de flujos multimedia. | `CreationUiState.kt`, `CreationPipelineOrchestrator.kt` |
| `ui` | Interfaz 100 % Jetpack Compose Material 3, navegación, ViewModel puente, vistas previas y tema editorial. | `MosaicoViewModel.kt`, `MosaicoApp.kt`, `HomeScreen.kt`, `PhotoSelectionScreen.kt`, `StudioScreen.kt`, `CollageStudioTabs.kt`, `StudioTabsContent.kt`, `ExportResultScreen.kt`, `StudioPreviewCanvas.kt`, `CollageStyleThumbnail.kt`, `ColorPickerDialog.kt`, `CommonComponents.kt`, `Theme.kt`, `Color.kt`, `Type.kt` |

---

## 2. Diagrama de Arquitectura y Dependencias (DIP)

```mermaid
flowchart TD
    UI["Capa UI (100 % Jetpack Compose)\nHomeScreen · PhotoSelectionScreen · StudioScreen · ExportResultScreen"]
    VM["MosaicoViewModel\n(Bridge AndroidViewModel)"]
    ORCH["CreationPipelineOrchestrator\n(StateFlow<CreationUiState>)"]

    subgraph PORTS["Capa Domain (Puertos / Interfaces)"]
        P_CAT["CollageCatalogPort"]
        P_DEC["ImageDecoderPort"]
        P_COL["CollageRendererPort"]
        P_ANIM["AnimatedCollageExporterPort"]
        P_VID["VideoExporterPort"]
        P_MUS["MusicCatalogPort"]
        P_AUD["AudioPreviewPort"]
        P_PUB["MediaPublisherPort"]
    end

    subgraph SERVICES["Capa Services (Implementaciones SRP)"]
        S_CAT["JsonCollageCatalogService\n(assets/*.json + Gson)"]
        S_DEC["SafeBitmapDecoderService\n(inSampleSize + EXIF)"]
        S_COL["CollageCanvasRendererService\n(Skia Canvas + Shapes + Borders)"]
        S_ANIM["AnimatedCollageVideoExporterService\n(MediaCodec H.264 + Surface + MediaMuxer)"]
        S_VID["VideoSlideshowExporterService\n(Media3 Transformer + OpenGL ES)"]
        S_MUS["MusicCatalogAndCacheService\n(res/raw + Retrofit + cache)"]
        S_AUD["AudioPreviewPlayerService\n(ExoPlayer 15s)"]
        S_PUB["MediaStorePublisherService\n(MediaStore + FileProvider)"]
    end

    UI --> VM
    VM --> ORCH
    ORCH --> P_CAT
    ORCH --> P_COL
    ORCH --> P_ANIM
    ORCH --> P_VID
    ORCH --> P_MUS
    ORCH --> P_AUD
    ORCH --> P_PUB

    P_CAT -.-> S_CAT
    P_DEC -.-> S_DEC
    P_COL -.-> S_COL
    P_ANIM -.-> S_ANIM
    P_VID -.-> S_VID
    P_MUS -.-> S_MUS
    P_AUD -.-> S_AUD
    P_PUB -.-> S_PUB

    S_COL --> P_DEC
    S_ANIM --> P_DEC
    S_ANIM --> P_COL
    S_VID --> P_DEC
    S_VID --> P_COL
```

---

## 3. Flujos de Procesamiento Multimedia

### 3.1 Collage Estático (`.jpg`) vs. Collage Animado (`.mp4`)

Ambos modos comparten **exactamente el mismo motor de dibujo** ([CollageCanvasRendererService.renderCollageFrame](method://com.example.mosaico.services.CollageCanvasRendererService#renderCollageFrame)) para garantizar paridad pixel a pixel entre la vista previa en Compose y el archivo final:

1. **Vista Previa en Vivo (`StudioPreviewCanvas`)**:
   - Decodifica miniaturas ligeras (`540x540`) en `LaunchedEffect` fuera del hilo principal.
   - Si no hay animación activa (`selectedCollageAnimation == null`), dibuja el estado final (`normalizedTime = 1f`).
   - Si hay animación activa, un reloj de Compose avanza `normalizedTime` (`0f..1f`) cada `33 ms` (~30 FPS) y evalúa [CollageAnimationEvaluator](class://com.example.mosaico.services.CollageAnimationEvaluator) en tiempo real.
2. **Exportación Estática (`.jpg`)**:
   - `CollageCanvasRendererService.renderCollage(...)` decodifica las fotos al tamaño objetivo de cada celda, dibuja un único `Bitmap` (`ARGB_8888`) y comprime en JPEG al `95 %`.
3. **Exportación Animada (`.mp4`)**:
   - [AnimatedCollageVideoExporterService](class://com.example.mosaico.services.AnimatedCollageVideoExporterService) decodifica cada foto una sola vez.
   - Configura `MediaCodec` (`video/avc`, `COLOR_FormatSurface`, `30 FPS`, `8 Mbps`, dimensiones alineadas a múltiplos de `16 px`).
   - Para cada cuadro `0 until totalFrames`, obtiene el `Canvas` acelerado por hardware (`surface.lockHardwareCanvas()`), invoca `renderCollageFrame(..., normalizedTime)` y escribe los paquetes H.264 en `MediaMuxer` con *timestamps* determinísticos.

### 3.2 Video Conmemorativo (`.mp4` con Media3 Transformer)

```mermaid
sequenceDiagram
    participant U as Usuario / StudioScreen
    participant O as CreationPipelineOrchestrator
    participant M as MusicCatalogAndCacheService
    participant V as VideoSlideshowExporterService
    participant T as Media3 Transformer (OpenGL + MediaCodec)
    participant P as MediaStorePublisherService

    U->>O: startActiveCreationExport()
    opt Música seleccionada
        O->>M: resolvePlayableUri(track)
        M-->>O: Uri local (raw / cache / teléfono)
    end
    O->>V: exportVideo(project, musicUri, outFile)
    V->>V: Decodifica fotos (máx 1920px) + genera overlay marco/texto
    V->>T: EditedMediaItemSequence (Video + Audio looping)
    loop Cada 120ms
        T-->>V: ProgressHolder (0.0 .. 1.0)
        V-->>O: onProgress(progress, stage)
    end
    T-->>V: onCompleted (MP4 listo)
    V-->>O: File exportado
    O->>P: getShareUri(file)
    O-->>U: ExportProgressState.Completed
```

- **Efectos de transición combinables**: `SOFT_FADE`, `KEN_BURNS`, `SLIDE`, `ZOOM_IN` y `SUBTLE_TILT` se aplican mediante `MatrixTransformation` + `RgbAdjustment` / `Brightness` / `Contrast` / `OverlayEffect` en OpenGL ES dentro de Media3.
- **Audio personalizado**: [VolumeAndFadeOutAudioProcessor](class://com.example.mosaico.services.VolumeAndFadeOutAudioProcessor) implementa `BaseAudioProcessor` para aplicar volumen de usuario y atenuación progresiva (`fade-out` en los últimos `2000 ms`) directamente sobre muestras PCM de 16 bits.

---

## 4. Decisión Técnica: Aceleración por Hardware vs. NDK C/C++

- **Decisión adoptada**: Se mantiene el proyecto **100 % en Kotlin sobre APIs nativas aceleradas por hardware** (`Jetpack Media3 Transformer` con OpenGL ES + `MediaCodec`, `MediaCodec` con `Surface` + `lockHardwareCanvas()` respaldado por el motor nativo **Skia C++** de Android, y `BitmapFactory.Options.inSampleSize`).
- **Justificación**:
  1. Todas las operaciones críticas por píxel (escalado de video, matrices de color, transiciones suaves, mezcla de frames y codificación H.264/AAC) corren en GPU o en bloques de hardware dedicados del SoC.
  2. La composición de formas complejas (pétalos, corazones, arcos, polígonos) y partículas se ejecuta sobre `Surface` acelerada por Skia sin copias intermedias de arreglos en CPU.
  3. Evitar una capa JNI/CMake adicional reduce la complejidad de mantenimiento y el tamaño del APK sin sacrificar rendimiento.
