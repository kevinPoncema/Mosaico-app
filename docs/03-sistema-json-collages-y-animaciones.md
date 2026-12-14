# Sistema de Configuración JSON — Estilos y Animaciones de Collage

Mosaico carga dinámicamente sus plantillas de collage y animaciones desde `app/src/main/assets/`:
- [collage_styles.json](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/assets/collage_styles.json) (**26 estilos** en 5 categorías)
- [collage_animations.json](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/assets/collage_animations.json) (**9 animaciones** complejas)

El parseo y modelado tipado residen en [CollageJsonModels.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/config/CollageJsonModels.kt) y [JsonCollageCatalogService.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/services/JsonCollageCatalogService.kt).

---

## 1. Esquema de `collage_styles.json`

```json
{
  "version": 1,
  "styles": [
    {
      "id": "flower_5_petals",
      "name": "Flor 5 Pétalos",
      "category": "SHAPES",
      "minPhotos": 2,
      "maxPhotos": 6,
      "stitchDirection": "NONE",
      "slots": [
        {
          "left": 0.36,
          "top": 0.04,
          "right": 0.64,
          "bottom": 0.42,
          "rotationDeg": 0.0,
          "zIndex": 1,
          "polaroidStyle": false,
          "shadowDp": 4.0,
          "shape": { "type": "PETAL" }
        }
      ],
      "decorations": [
        {
          "type": "RING",
          "x": 0.5,
          "y": 0.5,
          "size": 0.28,
          "rotationDeg": 0.0,
          "colorHex": "#E09F3E",
          "alpha": 0.65
        }
      ]
    }
  ]
}
```

### Campos de `CollageStyleConfig`

| Campo | Valores / Tipo | Descripción |
| :--- | :--- | :--- |
| `id` | `String` único | Identificador interno de la plantilla. |
| `name` | `String` | Nombre visible en el selector dinámico y en el subtítulo del Estudio. |
| `category` | `CLASSIC`, `SHAPES`, `EDITORIAL`, `CREATIVE`, `STITCH` | Categoría para los filtros del selector dinámico. |
| `minPhotos` / `maxPhotos` | `Int` | Rango de fotos recomendado (para `STITCH`, mínimo 2). |
| `stitchDirection` | `NONE`, `VERTICAL`, `HORIZONTAL` | Si no es `NONE`, genera `N` celdas contiguas según la cantidad exacta de fotos elegidas. |
| `slots` | `List<CollageSlotConfig>` | Coordenadas normalizadas (`0.0 .. 1.0`) dentro del área útil del lienzo. |
| `decorations` | `List<CollageDecorationConfig>` | Adornos vectoriales opcionales dibujados sobre la composición. |

### Formas Soportadas (`SlotShapeConfig.type`)

Implementadas en [CollageShapePathBuilder.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/services/CollageShapePathBuilder.kt):

- `RECTANGLE`: Rectángulo con esquinas redondeadas según `cornerRadiusDp`.
- `CIRCLE`: Círculo perfecto centrado en el *slot*.
- `OVAL`: Elipse inscrita en el *slot*.
- `HEART`: Corazón simétrico construido con curvas cúbicas de Bézier.
- `STAR`: Estrella parametrizada con `points` (4..12) e `innerRadiusRatio` (0.22..0.75).
- `HEXAGON`: Hexágono regular vertical (ideal para composiciones tipo panal).
- `DIAMOND`: Rombo de 4 vértices.
- `ARCH`: Arco arquitectónico editorial (cúpula superior + base suavizada).
- `PETAL`: Pétalo botánico apuntando hacia arriba; al combinar `rotationDeg` y `zIndex` forma flores de 5, 6 o más pétalos con centro circular.
- `POLYGON`: Polígono arbitrario definido por una lista `vertices: [{"x": ..., "y": ...}]` en coordenadas `0.0..1.0` dentro del *slot* (usado en cortes diagonales).

### Decoraciones Vectoriales (`CollageDecorationConfig.type`)

- `DOT`: Círculo relleno.
- `RING`: Anillo de contorno fino.
- `SPARKLE`: Destello de 4 puntas.
- `STAR`: Estrella de 5 puntas.
- `HEART`: Corazón decorativo.
- `LEAF` / `PETAL`: Hoja o pétalo flotante.
- `FILM_PERFORATIONS`: Perforaciones laterales automáticas estilo carrete fotográfico.

---

## 2. Esquema de `collage_animations.json`

```json
{
  "version": 1,
  "animations": [
    {
      "id": "anim_flower_bloom",
      "name": "Floración",
      "description": "Los pétalos y fotos se abren desde el centro",
      "defaultDurationMs": 6000,
      "slotMotion": {
        "staggerDelayMs": 180,
        "centerFirst": true,
        "radialExpandAmount": 0.45,
        "keyframes": [
          { "timeFraction": 0.0, "scale": 0.25, "alpha": 0.0, "rotationDeg": -18.0 },
          { "timeFraction": 0.38, "scale": 1.04, "alpha": 1.0, "rotationDeg": 0.0, "easing": "OVERSHOOT" },
          { "timeFraction": 1.0, "scale": 1.0, "alpha": 1.0, "rotationDeg": 0.0, "easing": "EASE_IN_OUT" }
        ],
        "wave": {
          "ampX": 0.0,
          "ampY": 0.006,
          "ampScale": 0.015,
          "ampRotationDeg": 2.2,
          "cyclesPerLoop": 1.0,
          "phaseStepRad": 1.05
        }
      },
      "particles": {
        "type": "PETAL",
        "count": 14,
        "colorsHex": ["#FFD9CE", "#E09F3E", "#D95D39"],
        "minSize": 0.018,
        "maxSize": 0.036,
        "driftY": 0.38,
        "swayX": 0.05,
        "spinDegPerLoop": 210.0,
        "alpha": 0.72
      },
      "textMotion": {
        "type": "FADE_UP",
        "delayFraction": 0.24,
        "durationFraction": 0.25
      }
    }
  ]
}
```

### Parámetros Clave de Animación

1. **`staggerDelayMs` y `centerFirst`**: Escalonan la entrada de cada foto. Si `centerFirst = true`, los *slots* cercanos al centro `(0.5, 0.5)` entran primero (ideal para flores y composiciones radiales).
2. **`radialExpandAmount`**: Desplaza temporalmente cada foto hacia el centro al inicio (`t = 0`) y la expande hacia su posición final, creando el efecto de floración.
3. **`keyframes` y `easing`**: Interpola `scale`, `alpha`, `offsetX`, `offsetY` y `rotationDeg` con curvas `LINEAR`, `EASE_OUT_CUBIC`, `EASE_IN_OUT`, `OVERSHOOT` o `BOUNCE_OUT`.
4. **`wave`**: Movimiento senoidal continuo desfasado por *slot* (`phaseStepRad`) para respiración, latido o flotación constante.
5. **`particles`**: Sistema determinístico de partículas (`PETAL`, `SPARKLE`, `HEART`, `CONFETTI`, `BOKEH`) con envoltura suave en bordes para evitar cortes bruscos al reiniciar el ciclo.
6. **`textMotion`**: Entrada de la dedicatoria (`FADE_UP`, `POP_IN`, `SOFT_FADE`).

---

## 3. Cómo Agregar un Nuevo Estilo o Animación

1. Abre `app/src/main/assets/collage_styles.json` o `collage_animations.json`.
2. Añade un nuevo objeto con un `id` único al arreglo `styles` o `animations`.
3. Compila o vuelve a abrir la app: [JsonCollageCatalogService](class://com.example.mosaico.services.JsonCollageCatalogService) lo leerá automáticamente y [CollageStyleVectorThumbnail](method://com.example.mosaico.ui.components.CollageStyleThumbnailKt#CollageStyleVectorThumbnail) dibujará su miniatura vectorial en el selector sin escribir código adicional.
