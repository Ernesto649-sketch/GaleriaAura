package com.aura.galeria.data;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;
import android.widget.ImageView;

import androidx.exifinterface.media.ExifInterface;

import com.aura.galeria.model.MediaItem;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageLoader {
    private static ImageLoader instance;
    private final LruCache<String, Bitmap> thumbCache;
    private final ExecutorService thumbExecutor;
    private final ExecutorService fullExecutor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ImageLoader() {
        int maxMemKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSizeKb = Math.max(8 * 1024, maxMemKb / 6);
        thumbCache = new LruCache<String, Bitmap>(cacheSizeKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
        int threads = Math.max(3, Math.min(6, Runtime.getRuntime().availableProcessors()));
        thumbExecutor = Executors.newFixedThreadPool(threads);
        fullExecutor = Executors.newFixedThreadPool(2);
    }

    public static synchronized ImageLoader get() {
        if (instance == null) {
            instance = new ImageLoader();
        }
        return instance;
    }

    public void loadThumbnail(Context context, MediaItem item, ImageView target, int sizePx) {
        String key = item.getUriString() + "@" + sizePx;
        target.setTag(key);

        Bitmap cached = thumbCache.get(key);
        if (cached != null && !cached.isRecycled()) {
            target.setImageBitmap(cached);
            return;
        }

        target.setImageDrawable(null);
        Context appCtx = context.getApplicationContext();

        thumbExecutor.execute(() -> {
            if (!key.equals(target.getTag())) return;
            Bitmap bmp = decodeThumbnail(appCtx, item, sizePx);
            if (bmp != null) {
                thumbCache.put(key, bmp);
                mainHandler.post(() -> {
                    if (key.equals(target.getTag())) {
                        target.setImageBitmap(bmp);
                    }
                });
            }
        });
    }

    public interface BitmapCallback {
        void onLoaded(Bitmap bitmap);
    }

    public void loadFullImage(Context context, Uri uri, int maxDimPx, BitmapCallback callback) {
        Context appCtx = context.getApplicationContext();
        fullExecutor.execute(() -> {
            Bitmap bmp = decodeSampledBitmap(appCtx.getContentResolver(), uri, maxDimPx);
            mainHandler.post(() -> callback.onLoaded(bmp));
        });
    }

    @SuppressWarnings("deprecation")
    private Bitmap decodeThumbnail(Context context, MediaItem item, int sizePx) {
        ContentResolver resolver = context.getContentResolver();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                return resolver.loadThumbnail(item.uri, new Size(sizePx, sizePx), null);
            } else {
                if (item.isVideo) {
                    return MediaStore.Video.Thumbnails.getThumbnail(
                            resolver, item.id, MediaStore.Video.Thumbnails.MINI_KIND, null);
                } else {
                    return MediaStore.Images.Thumbnails.getThumbnail(
                            resolver, item.id, MediaStore.Images.Thumbnails.MINI_KIND, null);
                }
            }
        } catch (Exception e) {
            if (!item.isVideo) {
                return decodeSampledBitmap(resolver, item.uri, sizePx);
            }
            return null;
        }
    }

    public static Bitmap decodeSampledBitmap(ContentResolver resolver, Uri uri, int maxDimPx) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = resolver.openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int inSampleSize = 1;
            int longest = Math.max(bounds.outWidth, bounds.outHeight);
            while (longest / inSampleSize > maxDimPx * 1.4f) {
                inSampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = inSampleSize;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap decoded;
            try (InputStream is = resolver.openInputStream(uri)) {
                if (is == null) return null;
                decoded = BitmapFactory.decodeStream(is, null, opts);
            }
            if (decoded == null) return null;

            int orientation = ExifInterface.ORIENTATION_NORMAL;
            try (InputStream is = resolver.openInputStream(uri)) {
                if (is != null) {
                    ExifInterface exif = new ExifInterface(is);
                    orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                }
            } catch (Exception ignored) {
            }

            return applyExifOrientation(decoded, orientation);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap applyExifOrientation(Bitmap src, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postScale(1, -1);
                break;
            default:
                return src;
        }
        try {
            Bitmap rotated = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), matrix, true);
            if (rotated != src) {
                src.recycle();
            }
            return rotated;
        } catch (Throwable t) {
            return src;
        }
    }

    public void clearCache() {
        thumbCache.evictAll();
    }
}
