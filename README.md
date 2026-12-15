<!--
GATSU README
Reemplaza los textos entre corchetes y las rutas de ejemplo cuando tengas
el banner, las capturas y las primeras versiones publicadas.
-->

<div align="center">

<!-- BANNER PRINCIPAL: coloca tu imagen en assets/banner.png y descomenta la línea siguiente -->
<!-- <img src="assets/banner.png" alt="Gatsu banner" width="100%"> -->

# Gatsu

**Un espacio de lectura para Android.**

Lee y organiza documentos, libros, manga y cómics desde tu dispositivo o desde tus propios servidores.

<!-- BADGES -->
![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-blue.svg)
![Status](https://img.shields.io/badge/status-En%20desarrollo-orange)

<!-- BOTÓN DE DESCARGA: sustituye USUARIO por tu nombre de usuario de GitHub cuando publiques una versión -->
<a href="https://github.com/USUARIO/gatsu-android/releases/latest">
  <img src="https://img.shields.io/badge/Descargar-Gatsu-8B78D6?style=for-the-badge&logo=android&logoColor=white" alt="Descargar Gatsu">
</a>

<sub>Aplicación exclusiva para Android · Proyecto en desarrollo</sub>

</div>

---

## Acerca de Gatsu

Gatsu es una aplicación de lectura para Android que reúne documentos, libros, manga y cómics en una sola interfaz. Permite acceder a archivos locales y, como objetivo del proyecto, conectarse también a almacenamientos remotos y servidores personales.

El proyecto prioriza una experiencia de lectura cómoda, una interfaz cuidada, el seguimiento del progreso y el acceso a los archivos sin modificar los originales.

> **Estado del proyecto:** Gatsu está en desarrollo. Las funciones y formatos descritos en este README representan los objetivos del proyecto; la compatibilidad real se irá indicando conforme cada función sea implementada y probada.

## Características

### Biblioteca y archivos locales

- Explorar archivos y carpetas del almacenamiento interno y de tarjetas SD.
- Abrir archivos desde el explorador del dispositivo.
- Acceder rápidamente a los documentos abiertos recientemente.
- Mostrar portadas o miniaturas, formato y progreso de lectura cuando estén disponibles.
- Mantener los archivos originales en modo de solo lectura: Gatsu no debe modificarlos, renombrarlos ni eliminarlos.

### Lectura de documentos y libros

Formatos previstos:

| Categoría | Formatos |
|---|---|
| Documentos | PDF, DOC, DOCX, ODT, RTF |
| Texto y web | TXT, Markdown, HTML |
| Libros electrónicos | EPUB, FB2, MOBI |
| Hojas de cálculo | XLS, XLSX, ODS, CSV |
| Presentaciones | PPT, PPTX, ODP |
| Imágenes | Formatos de imagen habituales |

La compatibilidad se incorporará y verificará por formato. La fidelidad de documentos complejos puede variar según el formato y el motor de lectura utilizado.

### Lector de manga y cómics

- Compatibilidad prevista con archivos CBZ, CBR, CBT y CB7.
- Lectura de página individual, desplazamiento vertical y modo continuo tipo webtoon.
- Lectura horizontal y doble página cuando corresponda.
- Dirección de lectura de izquierda a derecha (LTR) o de derecha a izquierda (RTL).
- Zoom mediante gestos, ampliación con doble toque y desplazamiento de la página.
- Controles táctiles para avanzar, retroceder y mostrar las opciones de lectura.
- Información del cómic cuando los metadatos estén disponibles.

### Almacenamiento remoto y servidores personales

Gatsu busca permitir el acceso a bibliotecas alojadas en servidores propios, además del almacenamiento local.

Protocolos contemplados:

- **WebDAV:** para servicios como Nextcloud.
- **SMB 2/3:** para carpetas compartidas en NAS y redes locales.
- **SFTP:** para servidores que ofrezcan transferencia segura de archivos.
- **FTP/FTPS:** previsto para servidores compatibles.
- **S3 compatible:** previsto para servicios de almacenamiento de objetos.
- **HTTP/HTTPS:** para recursos accesibles mediante enlaces directos compatibles.

Esto puede permitir la conexión con plataformas como Nextcloud, CasaOS, ZimaOS, Synology, TrueNAS, OpenMediaVault y Unraid, siempre que el servidor tenga habilitado uno de los protocolos compatibles. Gatsu se conecta mediante el protocolo disponible; no depende de una integración exclusiva con cada plataforma.

Las funciones remotas previstas incluyen guardar varias conexiones, explorar carpetas, abrir archivos, gestionar descargas y mantener una caché temporal para facilitar la lectura. La disponibilidad sin conexión dependerá del archivo y de si se ha guardado una copia local.

### Progreso e historial

- Recordar la última posición de lectura de cada archivo.
- Guardar el progreso y la fecha de última apertura.
- Permitir continuar donde se dejó o empezar desde el principio.
- Mostrar documentos recientes para volver a ellos rápidamente.
- Conservar las preferencias de lectura por documento cuando sea posible.

### Personalización

- Temas claro, oscuro y AMOLED.
- Ajustes de desplazamiento, orientación, ajuste de página y zoom según el lector.
- Interfaz adaptable a distintos tamaños de pantalla.
- Animaciones discretas, con opción para desactivarlas.
- Idiomas previstos: español, inglés, portugués y japonés.

## Capturas de pantalla

<!-- Añade las capturas en assets/screenshots/ y reemplaza los espacios siguientes. -->

<div align="center">

| Inicio | Explorador de archivos |
|:---:|:---:|
| <!-- <img src="assets/screenshots/home.png" width="280" alt="Pantalla de inicio"> --> **[Captura pendiente]** | <!-- <img src="assets/screenshots/files.png" width="280" alt="Explorador de archivos"> --> **[Captura pendiente]** |

| Lector de documentos | Lector de manga |
|:---:|:---:|
| <!-- <img src="assets/screenshots/document-reader.png" width="280" alt="Lector de documentos"> --> **[Captura pendiente]** | <!-- <img src="assets/screenshots/comic-reader.png" width="280" alt="Lector de manga"> --> **[Captura pendiente]** |

</div>

## Requisitos

> Los requisitos mínimos todavía están por determinarse. Se actualizarán después de las pruebas en dispositivos reales.

| Requisito | Información |
|---|---|
| Sistema operativo | Android **[versión mínima por definir]** |
| Arquitectura | **[por definir]** |
| Memoria RAM | **[por definir]** |
| Almacenamiento | Espacio para la aplicación y la caché de lectura |
| Conexión a Internet | No necesaria para archivos locales; necesaria para acceder a servidores remotos fuera de la red local |

## Descargas

<!--
Cuando publiques una versión:
1. Crea un GitHub Release.
2. Adjunta el APK correspondiente.
3. Actualiza el enlace del botón superior si cambia la ubicación de las descargas.
-->

**Todavía no hay una versión estable disponible.**

Las versiones publicadas estarán disponibles en la sección de [Releases](https://github.com/USUARIO/gatsu-android/releases).

## Privacidad y permisos

Gatsu está pensado para trabajar primero en el dispositivo:

- Los archivos locales se procesan en el dispositivo.
- El acceso a archivos debe solicitarse mediante el selector del sistema Android cuando sea posible.
- Los documentos originales deben permanecer intactos.
- Las credenciales de servidores deben almacenarse mediante mecanismos seguros de Android.
- Las conexiones remotas deben utilizar protocolos cifrados cuando estén disponibles.
- No se deben enviar documentos a servicios externos para poder leerlos.

Estas son directrices del proyecto; los permisos y el comportamiento de cada versión se documentarán conforme se implementen.

## Desarrollo

Gatsu está diseñado para Android. La aplicación no tiene versiones para Windows, Linux, macOS, iOS ni plataformas web.

El desarrollo busca mantener los motores de lectura separados para facilitar la incorporación y el mantenimiento de formatos. La compatibilidad de cada formato y protocolo se confirmará mediante pruebas.

## Licencia

Este proyecto se distribuye bajo la licencia **MIT**. Consulta el archivo [`LICENSE`](LICENSE) para conocer sus condiciones.

Las bibliotecas y dependencias de terceros conservan sus respectivas licencias, que deberán revisarse y documentarse por separado.

---

<div align="center">

**Gatsu · 月**

Hecho para leer, organizar y continuar.

</div>
