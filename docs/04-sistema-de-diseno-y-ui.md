# Sistema de Diseño y Experiencia de Usuario — Mosaico

Mosaico implementa el sistema de diseño **"Mosaico — Estudio Editorial Cálido"** al **100 % en Jetpack Compose y Material 3** (cero archivos XML de diseño en `res/layout`).

---

## 1. Principios de Experiencia

- **Accesible para cualquier edad**: Tipografía amplia, botones con iconos acompañados siempre de etiquetas explícitas en español neutro y controles táctiles cómodos (`>= 48dp`).
- **Transparencia de privacidad**: Aviso constante de procesamiento 100 % local en el dispositivo y pantalla de progreso dedicada con porcentaje numérico exacto y etapa actual.
- **Modo Claro, Oscuro y Automático**: Respeta por defecto la configuración del sistema (`AppThemeMode.SYSTEM`) con selector directo desde la barra superior y ajustes ([Color.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/ui/theme/Color.kt), [Theme.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/ui/theme/Theme.kt)).

---

## 2. Paleta de Color y Tokens Semánticos

| Rol | Modo Claro | Modo Oscuro | Uso |
| :--- | :---: | :---: | :--- |
| `background` / `surface` | `#FAF8F5` (Marfil suave) | `#181614` (Carbón cálido) | Fondo editorial principal |
| `primary` | `#A43716` (Terracota profundo) | `#FFB5A0` | Botones primarios y selecciones |
| `secondary` | `#835500` (Dorado profundo) | `#FEB956` | Acentos secundarios |
| `terracottaVibrante` | `#D95D39` | `#D95D39` | Barras de progreso e insignias |
| `doradoCalido` | `#E09F3E` | `#E09F3E` | Marcos y acentos decorativos |
| `whatsapp` | `#1B7A43` | `#1B7A43` | Botón principal *Enviar por WhatsApp* |
| `cardSurface` | `#FFFFFF` | `#211E1B` | Tarjetas elevadas |
| `elevatedSheetSurface` | `#FFFFFF` | `#272420` | Hoja inferior de herramientas del Estudio |

---

## 3. Tipografía ([Type.kt](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/java/com/example/mosaico/ui/theme/Type.kt))

Fuentes TTF integradas en `app/src/main/res/font/`:
- **Playfair Display** (`Bold`, `SemiBold`): Títulos editoriales, encabezados y dedicatorias conmemorativas.
- **Poppins** (`Regular`, `Medium`, `SemiBold`, `Bold`): Controles de interfaz, pestañas, botones y descripciones.
- **Spline Sans Mono** (`SemiBold`): Proporciones (`1:1`, `9:16`, `16:9`), porcentajes de progreso y duraciones.

---

## 4. Navegación de 4 Pantallas

```mermaid
flowchart LR
    S1["1. Inicio\n(HomeScreen)\nFormato · Collage · Video · Coser · Mis Creaciones"] --> S2["2. Selección y Orden\n(PhotoSelectionScreen)\nPickMultipleVisualMedia · Reordenar · Reemplazar"]
    S2 --> S3["3. Estudio\n(StudioScreen)\nVista Previa en Vivo + Panel de Pestañas"]
    S3 --> S4["4. Exportación y Resultado\n(ExportResultScreen)\nProgreso Local · Preview · WhatsApp · Galería"]
    S4 -->|Volver a editar| S3
    S4 -->|Inicio| S1
```

### Detalle del Estudio (`StudioScreen`)
- **Mitad superior (`StudioPreviewCanvas`)**:
  - En **Collage estático**: Permite tocar una foto para seleccionarla, hacer *pinch-to-zoom* y arrastrar (*pan*), además de botones rápidos (`Zoom`, `Cambiar foto`, `Centrar`).
  - En **Collage animado**: Reproduce la animación JSON en tiempo real a ~30 FPS con botón `Pausar / Reproducir` e indicador de duración `MP4`.
  - En **Video**: Simula en vivo las transiciones combinadas, duración personalizada y filtro de color seleccionado.
  - En ambos modos, si la dedicatoria está en posición `Libre`, permite arrastrarla directamente sobre el lienzo.
- **Mitad inferior (Pestañas separadas por modo)**:
  - **Modo Collage (5 pestañas)**: `Estilos` (selector JSON con filtros y miniaturas vectoriales), `Formato` (6 proporciones + Coser Vertical/Horizontal), `Bordes` (contorno, estilo de línea, margen exterior, separación, redondeo, fondo, marco y selector HSV), `Animar` (estático vs 9 animaciones JSON + duración + partículas) y `Texto` (dedicatoria).
  - **Modo Video (3 pestañas)**: `Efectos` (duración por foto, duración de transición, efectos combinables, filtros, marco y formato), `Texto` (dedicatoria) y `Música` (En la app / Biblioteca online / Mi teléfono + escucha previa 15 s + volumen + fade-out).
