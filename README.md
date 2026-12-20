# Gatsu

**Lee. Explora. Organiza.**

Gatsu es una aplicación Android nativa y local para abrir, explorar y organizar documentos. Está construida con Kotlin, Jetpack Compose y Material 3.

## Compatibilidad real

| Formato | Estado |
|---|---|
| PDF | PdfRenderer nativo de Android |
| EPUB | Readium Kotlin Toolkit 3.4.0 |
| CBZ | java.util.zip |
| CBR/RAR/RAR5 | libarchive 3.8.11 mediante JNI/CMake |
| TXT | Lectura local |
| Imágenes/SVG | Coil 3.7.0, coil-svg y Telephoto 0.19.0 |
| DOC, DOCX, XLS, XLSX, PPT, PPTX | OpenDocument.core 7.16.1 |
| ODT, ODS, ODP | OpenDocument.core 7.16.1 |

OpenDocument.core renderiza una vista HTML local en modo solo lectura. La fidelidad depende del formato y del documento.

## Funciones

- Navegación Inicio, Explorar y Configuración.
- Selector de carpetas mediante Storage Access Framework.
- Permisos persistentes únicamente para las ubicaciones autorizadas por el usuario.
- Historial y progreso de lectura guardados con Room.
- Tema claro, oscuro y automático mediante DataStore.
- Preferencias de orientación, dirección, espaciado y reanudación.
- Lectores reales para PDF, EPUB, CBZ, TXT, imágenes y OOXML.
- Navegación entre capítulos EPUB y páginas/vistas renderizadas de Office.
- Hoja inferior de opciones y diálogo para reanudar la lectura.
- Actualizaciones opcionales desde GitHub Releases, con confirmación antes de instalar.
- Estado vacío y mensajes comprensibles para formatos no disponibles.

Gatsu no incluye cuentas, publicidad, pagos, NAS, servidores locales ni conexiones remotas.

## Arquitectura

```text
app/
├── data/           # Room, DataStore y entidades
├── ui/
│   ├── screens/    # Inicio, explorador, ajustes y lector
│   └── theme/      # Identidad visual Material 3
└── util/           # Detección de formatos
```

El proyecto usa MVVM ligero, coroutines, Flow y una capa de datos local. Los documentos se leen desde `ContentResolver` sin crear escrituras sobre los archivos originales.

## Requisitos

- Android Studio Ladybug o posterior.
- JDK 17.
- Android SDK Platform 36, Build Tools 36.0.0, NDK 28.2.13676358 y CMake 3.22.1.
- Dispositivo o emulador con Android 8.0 (API 26) o superior.

## Compilar

```bash
./gradlew assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

Para abrir el proyecto en Android Studio:

1. Selecciona **Open** y elige la raíz del repositorio.
2. Espera a que Gradle sincronice las dependencias.
3. Ejecuta la configuración `app`.

## GitHub Actions
El flujo incluido compila `assembleDebug` y publica el APK como artefacto.

La compilación descarga libarchive 3.8.11 desde su fuente fijada, compila sus
bindings JNI para todas las ABI soportadas y enlaza con páginas de 16 KB.

## Privacidad

- Todo el procesamiento de documentos se realiza en el dispositivo.
- Solo las comprobaciones de actualización usan Internet; pueden desactivarse en Ajustes.
- La app desactiva la copia de seguridad del historial.
- Gatsu no modifica ni sube los documentos.
- No recopila datos personales ni utiliza servicios externos.

## Licencias

El código de Gatsu está bajo la licencia MIT. Consulta [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md) para las dependencias y sus licencias.
