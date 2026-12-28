# Galería Aura

Galería multimedia nativa para Android (API 24–35), 100% local y en español.

## Descarga e instalación
Descarga directamente **[GaleriaAura.apk](https://github.com/Ernesto649-sketch/GaleriaAura/raw/main/releases/GaleriaAura.apk)** (5.8 MB), ábrelo en tu celular Android y habilita *"Instalar apps desconocidas"* si el sistema lo solicita.

- **SHA-256:** `4798c955e046af15de6377c77b0277dc0751dd5be2581b6232a25347deab5eef`
- **Compatibilidad:** Android 7.0 (API 24) a Android 15+ (API 35)

## Características
- **Permisos modernos:** Android 13/14+ (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, selección parcial `READ_MEDIA_VISUAL_USER_SELECTED`) y compatibilidad con Android 7–12.
- **Fotos:** línea de tiempo agrupada por fecha, cuadrícula ajustable (2, 3 o 4 columnas), deslizar para refrescar y caché LRU de miniaturas.
- **Álbumes:** carpetas reales del dispositivo + accesos rápidos (*Todo*, *Favoritos*, *Videos*).
- **Videos:** pestaña dedicada con duración y reproductor integrado con controles y barra de progreso.
- **Favoritos:** persistentes en el dispositivo.
- **Búsqueda y ordenamiento:** por nombre o álbum, y orden por recientes, antiguos, nombre o tamaño.
- **Selección múltiple:** favoritos, compartir (`ACTION_SEND_MULTIPLE`) y eliminar (`MediaStore.createDeleteRequest` en Android 11+).
- **Visor a pantalla completa:** deslizamiento `ViewPager2`, zoom con pellizco y doble toque (`ZoomableImageView`), presentación automática, usar como fondo, abrir con y detalles/EXIF reales.
- **Editor de fotos integrado:** rotar, voltear, recorte por proporción (`1:1`, `4:3`, `16:9`, `3:4`, `9:16`), 8 filtros (`Original`, `B&N`, `Sepia`, `Vívido`, `Frío`, `Cálido`, `Contraste`, `Vintage`), brillo/contraste/saturación y guardado de copia en `Pictures/Aura`.
- **Tema claro / oscuro / automático**.

## Compilación
```bash
gradle assembleDebug
```
El APK generado queda en `app/build/outputs/apk/debug/app-debug.apk`.
