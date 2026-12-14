# Configuración del Proyecto, Permisos y Compilación — Mosaico

---

## 1. Configuración Gradle y SDK

- **Namespace / Application ID**: `com.example.mosaico`
- **Compile SDK / Target SDK**: `37`
- **Min SDK**: `29` (Android 10 — compatibilidad nativa con Scoped Storage `MediaStore.RELATIVE_PATH` y `MediaFormat.KEY_MAX_B_FRAMES`)
- **Java Compatibility**: `JavaVersion.VERSION_11`
- **AGP**: `9.5.3`
- **Kotlin**: `2.2.10`

### Dependencias Clave ([libs.versions.toml](file:///home/kevin/AndroidStudioProjects/Mosaico/gradle/libs.versions.toml))

| Categoría | Librería | Versión |
| :--- | :--- | :--- |
| UI / Compose | `androidx.compose:compose-bom` (`material3`, `material-icons-extended`, `ui`) | `2026.02.01` |
| Navegación y Lifecycle | `navigation-compose` (`2.10.2`), `lifecycle-*` (`2.11.1`), `activity-compose` (`1.13.0`) | Estables |
| Multimedia / Video | `androidx.media3` (`media3-transformer`, `media3-effect`, `media3-exoplayer`, `media3-common`, `media3-ui`) | `1.11.1` |
| Imágenes y EXIF | `io.coil-kt:coil-compose` (`2.7.0`), `androidx.exifinterface` (`1.4.2`) | Estables |
| Red (Catálogo Música) | `retrofit` + `converter-gson` (`3.0.0`), `okhttp` (`5.5.1`) | Estables |

---

## 2. Permisos y Proveedor de Archivos ([AndroidManifest.xml](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/AndroidManifest.xml))

- `android.permission.INTERNET`: Exclusivo para consultar y descargar pistas gratuitas opcionales en la pestaña *Biblioteca* de Música.
- `android.permission.READ_MEDIA_IMAGES`: Lectura de fotografías seleccionadas en Android 13+.
- `android.permission.READ_MEDIA_AUDIO`: Lectura de pistas de audio locales en Android 13+.
- `android.permission.READ_EXTERNAL_STORAGE` (`android:maxSdkVersion="32"`): Retrocompatibilidad para Android 10–12.
- **`FileProvider`**: Declarado con autoridad `${applicationId}.fileprovider` y rutas en [file_paths.xml](file:///home/kevin/AndroidStudioProjects/Mosaico/app/src/main/res/xml/file_paths.xml) (`cache-path`, `files-path`, `external-path`) para compartir `.jpg` y `.mp4` hacia WhatsApp y otras apps sin exponer rutas `file://`.

---

## 3. Comandos de Compilación y Verificación

```bash
# Compilar APK de depuración completo
./gradlew :app:assembleDebug

# Ejecutar pruebas unitarias locales
./gradlew :app:testDebugUnitTest

# Instalar en dispositivo o emulador conectado
./gradlew :app:installDebug
```

---

## 4. Recursos Integrados

- **Audio offline (`res/raw/`)**: `alegria_cumpleanos.wav`, `recuerdo_piano.wav`.
- **Fuentes (`res/font/`)**: `playfair_display_*.ttf`, `poppins_*.ttf`, `spline_sans_mono_semibold.ttf`.
- **Imágenes editoriales de muestra (`res/drawable-nodpi/`)**: `sample_birthday.jpg`, `sample_anniversary.jpg`, `sample_family.jpg`, `sample_gifts.jpg`.
- **Plantillas JSON (`assets/`)**: `collage_styles.json`, `collage_animations.json`.
