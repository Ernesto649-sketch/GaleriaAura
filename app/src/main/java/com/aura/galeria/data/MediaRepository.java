package com.aura.galeria.data;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.exifinterface.media.ExifInterface;

import com.aura.galeria.R;
import com.aura.galeria.model.AlbumItem;
import com.aura.galeria.model.MediaItem;

import java.io.InputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MediaRepository {

    public static List<MediaItem> loadAllMedia(Context context, int sortMode) {
        List<MediaItem> items = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();

        queryImages(resolver, items);
        queryVideos(resolver, items);
        sortItems(items, sortMode);
        return items;
    }

    private static void queryImages(ContentResolver resolver, List<MediaItem> out) {
        Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] projection = new String[]{
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.BUCKET_ID,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ? MediaStore.Images.Media.RELATIVE_PATH
                        : MediaStore.Images.Media.DATA
        };

        try (Cursor cursor = resolver.query(
                collection,
                projection,
                null,
                null,
                MediaStore.Images.Media.DATE_MODIFIED + " DESC"
        )) {
            if (cursor == null) return;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);
            int mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE);
            int bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID);
            int bucketNameCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME);
            int dateAddedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED);
            int dateModCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED);
            int sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE);
            int widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH);
            int heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT);
            int pathCol = cursor.getColumnIndex(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? MediaStore.Images.Media.RELATIVE_PATH
                    : MediaStore.Images.Media.DATA);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                long size = sizeCol >= 0 ? cursor.getLong(sizeCol) : 0L;
                Uri uri = ContentUris.withAppendedId(collection, id);
                out.add(new MediaItem(
                        id,
                        uri,
                        cursor.getString(nameCol),
                        cursor.getString(mimeCol),
                        bucketIdCol >= 0 ? cursor.getString(bucketIdCol) : "img",
                        bucketNameCol >= 0 ? cursor.getString(bucketNameCol) : "Fotos",
                        pathCol >= 0 ? cursor.getString(pathCol) : "",
                        dateAddedCol >= 0 ? cursor.getLong(dateAddedCol) * 1000L : 0L,
                        dateModCol >= 0 ? cursor.getLong(dateModCol) * 1000L : 0L,
                        size,
                        widthCol >= 0 ? cursor.getInt(widthCol) : 0,
                        heightCol >= 0 ? cursor.getInt(heightCol) : 0,
                        0L,
                        false
                ));
            }
        } catch (Exception ignored) {
        }
    }

    private static void queryVideos(ContentResolver resolver, List<MediaItem> out) {
        Uri collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] projection = new String[]{
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.BUCKET_ID,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.DURATION,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ? MediaStore.Video.Media.RELATIVE_PATH
                        : MediaStore.Video.Media.DATA
        };

        try (Cursor cursor = resolver.query(
                collection,
                projection,
                null,
                null,
                MediaStore.Video.Media.DATE_MODIFIED + " DESC"
        )) {
            if (cursor == null) return;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
            int mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE);
            int bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID);
            int bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME);
            int dateAddedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED);
            int dateModCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED);
            int sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE);
            int widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH);
            int heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT);
            int durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION);
            int pathCol = cursor.getColumnIndex(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? MediaStore.Video.Media.RELATIVE_PATH
                    : MediaStore.Video.Media.DATA);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol);
                long size = sizeCol >= 0 ? cursor.getLong(sizeCol) : 0L;
                Uri uri = ContentUris.withAppendedId(collection, id);
                out.add(new MediaItem(
                        id,
                        uri,
                        cursor.getString(nameCol),
                        cursor.getString(mimeCol),
                        bucketIdCol >= 0 ? cursor.getString(bucketIdCol) : "vid",
                        bucketNameCol >= 0 ? cursor.getString(bucketNameCol) : "Videos",
                        pathCol >= 0 ? cursor.getString(pathCol) : "",
                        dateAddedCol >= 0 ? cursor.getLong(dateAddedCol) * 1000L : 0L,
                        dateModCol >= 0 ? cursor.getLong(dateModCol) * 1000L : 0L,
                        size,
                        widthCol >= 0 ? cursor.getInt(widthCol) : 0,
                        heightCol >= 0 ? cursor.getInt(heightCol) : 0,
                        durCol >= 0 ? cursor.getLong(durCol) : 0L,
                        true
                ));
            }
        } catch (Exception ignored) {
        }
    }

    public static void sortItems(List<MediaItem> items, int sortMode) {
        Comparator<MediaItem> cmp;
        switch (sortMode) {
            case PreferencesManager.SORT_OLDEST:
                cmp = Comparator.comparingLong(MediaItem::getBestDateMs);
                break;
            case PreferencesManager.SORT_NAME:
                cmp = (a, b) -> a.displayName.compareToIgnoreCase(b.displayName);
                break;
            case PreferencesManager.SORT_SIZE:
                cmp = (a, b) -> Long.compare(b.sizeBytes, a.sizeBytes);
                break;
            default:
                cmp = (a, b) -> Long.compare(b.getBestDateMs(), a.getBestDateMs());
                break;
        }
        Collections.sort(items, cmp);
    }

    public static List<AlbumItem> buildAlbums(Context context, List<MediaItem> allItems, Set<String> favorites) {
        List<AlbumItem> albums = new ArrayList<>();
        if (!allItems.isEmpty()) {
            albums.add(new AlbumItem(AlbumItem.ID_ALL, "Todo", allItems.get(0), allItems.size(), true));
        }

        MediaItem firstVideo = null;
        int videoCount = 0;
        MediaItem firstFav = null;
        int favCount = 0;
        Map<String, List<MediaItem>> byBucket = new LinkedHashMap<>();

        for (MediaItem item : allItems) {
            if (item.isVideo) {
                if (firstVideo == null) firstVideo = item;
                videoCount++;
            }
            if (favorites.contains(item.getUriString())) {
                if (firstFav == null) firstFav = item;
                favCount++;
            }
            List<MediaItem> bucket = byBucket.get(item.bucketId);
            if (bucket == null) {
                bucket = new ArrayList<>();
                byBucket.put(item.bucketId, bucket);
            }
            bucket.add(item);
        }

        if (favCount > 0) {
            albums.add(new AlbumItem(AlbumItem.ID_FAVORITES, context.getString(R.string.nav_favorites), firstFav, favCount, true));
        }
        if (videoCount > 0) {
            albums.add(new AlbumItem(AlbumItem.ID_VIDEOS, context.getString(R.string.nav_videos), firstVideo, videoCount, true));
        }

        List<AlbumItem> realAlbums = new ArrayList<>();
        for (Map.Entry<String, List<MediaItem>> entry : byBucket.entrySet()) {
            List<MediaItem> list = entry.getValue();
            if (!list.isEmpty()) {
                MediaItem cover = list.get(0);
                realAlbums.add(new AlbumItem(entry.getKey(), cover.bucketName, cover, list.size(), false));
            }
        }
        realAlbums.sort((a, b) -> Integer.compare(b.count, a.count));
        albums.addAll(realAlbums);
        return albums;
    }

    public static String formatDuration(long durationMs) {
        long totalSec = Math.max(0L, durationMs / 1000L);
        long hours = totalSec / 3600;
        long mins = (totalSec % 3600) / 60;
        long secs = totalSec % 60;
        if (hours > 0) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d", hours, mins, secs);
        }
        return String.format(Locale.getDefault(), "%d:%02d", mins, secs);
    }

    public static String formatSize(long bytes) {
        if (bytes <= 0) return "—";
        if (bytes < 1024) return bytes + " B";
        DecimalFormat df = new DecimalFormat("0.##");
        double kb = bytes / 1024.0;
        if (kb < 1024) return df.format(kb) + " KB";
        double mb = kb / 1024.0;
        if (mb < 1024) return df.format(mb) + " MB";
        return df.format(mb / 1024.0) + " GB";
    }

    public static String formatDateHeader(Context context, long millis) {
        if (millis <= 0) return "Sin fecha";
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(millis);
        Calendar now = Calendar.getInstance();

        if (sameDay(target, now)) {
            return context.getString(R.string.today);
        }
        Calendar yesterday = (Calendar) now.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(target, yesterday)) {
            return context.getString(R.string.yesterday);
        }
        Locale es = new Locale("es", "ES");
        String pattern = target.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                ? "EEEE, d 'de' MMMM"
                : "d 'de' MMMM 'de' yyyy";
        String formatted = new SimpleDateFormat(pattern, es).format(new Date(millis));
        return formatted.substring(0, 1).toUpperCase(es) + formatted.substring(1);
    }

    public static String formatDateTime(long millis) {
        if (millis <= 0) return "—";
        return new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("es", "ES")).format(new Date(millis));
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    public static String buildDetailsText(Context context, MediaItem item) {
        StringBuilder sb = new StringBuilder();
        sb.append("Nombre: ").append(item.displayName).append("\n");
        sb.append("Álbum: ").append(item.bucketName).append("\n");
        if (!item.relativePath.isEmpty()) {
            sb.append("Ubicación: ").append(item.relativePath).append("\n");
        }
        sb.append("Fecha: ").append(formatDateTime(item.getBestDateMs())).append("\n");
        sb.append("Tamaño: ").append(formatSize(item.sizeBytes)).append("\n");
        if (item.width > 0 && item.height > 0) {
            double mp = (item.width * (double) item.height) / 1_000_000.0;
            sb.append("Resolución: ").append(item.width).append(" × ").append(item.height);
            if (mp >= 0.1) {
                sb.append(" (").append(String.format(Locale.US, "%.1f", mp)).append(" MP)");
            }
            sb.append("\n");
        }
        if (item.isVideo && item.durationMs > 0) {
            sb.append("Duración: ").append(formatDuration(item.durationMs)).append("\n");
        }
        sb.append("Tipo: ").append(item.mimeType).append("\n");

        if (!item.isVideo) {
            try (InputStream is = context.getContentResolver().openInputStream(item.uri)) {
                if (is != null) {
                    ExifInterface exif = new ExifInterface(is);
                    String make = exif.getAttribute(ExifInterface.TAG_MAKE);
                    String model = exif.getAttribute(ExifInterface.TAG_MODEL);
                    String fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER);
                    String exposure = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME);
                    String iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY);
                    String focal = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH);

                    StringBuilder exifSb = new StringBuilder();
                    if (make != null || model != null) {
                        exifSb.append("Cámara: ")
                                .append(make != null ? make + " " : "")
                                .append(model != null ? model : "")
                                .append("\n");
                    }
                    if (fNumber != null) exifSb.append("Apertura: f/").append(fNumber).append("\n");
                    if (exposure != null) exifSb.append("Obturación: ").append(formatExposure(exposure)).append("\n");
                    if (iso != null) exifSb.append("ISO: ").append(iso).append("\n");
                    if (focal != null) exifSb.append("Distancia focal: ").append(formatFocal(focal)).append("\n");

                    double[] latLong = exif.getLatLong();
                    if (latLong != null) {
                        exifSb.append(String.format(Locale.US, "GPS: %.5f, %.5f\n", latLong[0], latLong[1]));
                    }

                    if (exifSb.length() > 0) {
                        sb.append("\n— Datos EXIF —\n").append(exifSb);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return sb.toString().trim();
    }

    private static String formatExposure(String raw) {
        try {
            double val = Double.parseDouble(raw);
            if (val > 0 && val < 1) {
                return "1/" + Math.round(1.0 / val) + " s";
            }
            return raw + " s";
        } catch (Exception e) {
            return raw;
        }
    }

    private static String formatFocal(String raw) {
        try {
            if (raw.contains("/")) {
                String[] parts = raw.split("/");
                double num = Double.parseDouble(parts[0]);
                double den = Double.parseDouble(parts[1]);
                if (den != 0) {
                    return String.format(Locale.US, "%.1f mm", num / den);
                }
            }
            return raw + " mm";
        } catch (Exception e) {
            return raw;
        }
    }

    public static void shareSingle(Context context, MediaItem item) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(item.mimeType);
        intent.putExtra(Intent.EXTRA_STREAM, item.uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)));
    }

    public static void shareMultiple(Context context, List<MediaItem> items) {
        if (items.isEmpty()) return;
        if (items.size() == 1) {
            shareSingle(context, items.get(0));
            return;
        }
        ArrayList<Uri> uris = new ArrayList<>();
        boolean hasImage = false;
        boolean hasVideo = false;
        for (MediaItem item : items) {
            uris.add(item.uri);
            if (item.isVideo) hasVideo = true;
            else hasImage = true;
        }
        Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
        intent.setType(hasImage && hasVideo ? "*/*" : (hasVideo ? "video/*" : "image/*"));
        intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)));
    }
}
