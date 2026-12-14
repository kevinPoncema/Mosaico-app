# Mosaico — Estudio Editorial Cálido

Aplicación nativa Android en **Kotlin + 100 % Jetpack Compose (Material 3)** para crear **collages de fotos** (estáticos y animados en MP4), **tiras cosidas (Stitch)** y **videos conmemorativos con música**, diseñada para ser clara, accesible, sin anuncios, sin suscripciones y con **procesamiento 100 % local en el dispositivo**.

---

## Características Principales

- **Collages Dinámicos Configurados por JSON (`26` estilos)**:
  - Categorías *Clásicos*, *Formas y Flor* (pétalos de 5/6/loto, corazones, estrellas, panal), *Editorial* (arcos, Polaroids, tira de película), *Creativos* (cortes diagonales poligonales, diamante) y *Coser*.
  - Vista previa interactiva con *pinch-to-zoom*, arrastre por celda y reemplazo directo de foto.
- **Coser Fotos (`Stitch Vertical y Horizontal`)**: Une de 2 a 9 fotos en tiras continuas con ajuste automático de proporción.
- **Collages Animados (`9` animaciones JSON → MP4)**: *Floración*, *Caída Polaroid*, *Cascada Dinámica*, *Flotación Suave*, *Latido y Corazones*, *Confeti Festivo*, entre otros, con partículas y duración configurable (`3 s – 10 s`) exportados por hardware con `MediaCodec` H.264 + `Surface` + `MediaMuxer`.
- **Editor Avanzado de Bordes y Proporciones**:
  - 6 proporciones (`1:1`, `4:5`, `3:4`, `9:16`, `2:3`, `16:9`).
  - Contorno por foto (grosor, estilo *Sólido / Punteado / Doble / Sombra*, color personalizado HSV), margen exterior, separación, redondeo, fondo y marco exterior.
- **Videos Conmemorativos con Música (`Jetpack Media3 Transformer`)**:
  - De 2 a 15 fotos, duración por foto y tiempo de transición personalizables, 5 efectos de transición combinables, 5 filtros de color, dedicatorias con 4 tipografías y música desde **pistas offline (`res/raw/`)**, **biblioteca gratuita online (Retrofit)** o **almacenamiento del teléfono**, con escucha previa de 15 s (`ExoPlayer`) y *fade-out* automático.
- **Estética Editorial Cálida + Modo Claro/Oscuro**:
  - Paleta marfil y terracota con fuentes *Playfair Display*, *Poppins* y *Spline Sans Mono*, siguiendo el tema del sistema por defecto con selector rápido en la app.
- **Privacidad y Exportación Directa**:
  - Guardado en `Galería / Recuerdos` (`MediaStore`) y envío directo por **WhatsApp** (`FileProvider`).

---

## Documentación Detallada (`docs/`)

1. [Arquitectura del Sistema](docs/01-arquitectura.md) — SOLID, puertos DIP, patrón Orquestador, pipelines Skia/MediaCodec/Media3 y decisiones técnicas.
2. [Reglas de Negocio](docs/02-reglas-de-negocio.md) — Límites, validaciones, dimensiones Stitch, alineación H.264, bordes, transiciones, audio y almacenamiento.
3. [Sistema JSON de Collages y Animaciones](docs/03-sistema-json-collages-y-animaciones.md) — Esquema completo de `collage_styles.json` y `collage_animations.json` y guía para agregar nuevas plantillas.
4. [Sistema de Diseño y UI](docs/04-sistema-de-diseno-y-ui.md) — Tokens de color Claro/Oscuro, tipografía, espaciado y flujo de 4 pantallas.
5. [Configuración, Permisos y Compilación](docs/05-configuracion-permisos-y-compilacion.md) — SDK, dependencias, `AndroidManifest.xml`, `FileProvider` y comandos Gradle.

---

## Stack Tecnológico

- **Lenguaje y UI**: Kotlin `2.2.10`, Jetpack Compose BOM `2026.02.01`, Material 3, Navigation Compose `2.10.2`
- **Multimedia**: Jetpack Media3 `1.11.1` (`media3-transformer`, `media3-effect`, `media3-exoplayer`, `media3-ui`), Android `MediaCodec` + `MediaMuxer`, Skia `Canvas`
- **Imágenes y Red**: Coil Compose `2.7.0`, ExifInterface `1.4.2`, Retrofit `3.0.0` + Gson, OkHttp `5.5.1`
- **SDK**: `minSdk = 29` (Android 10), `compileSdk = 37`, `targetSdk = 37`

---

## Compilación Rápida

```bash
./gradlew :app:assembleDebug
```
