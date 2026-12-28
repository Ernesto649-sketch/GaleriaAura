package com.aura.galeria.ui;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.aura.galeria.R;
import com.aura.galeria.data.ImageLoader;
import com.aura.galeria.data.ViewerSession;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditorActivity extends AppCompatActivity {
    public static final String EXTRA_URI = "extra_uri";
    public static final String EXTRA_NAME = "extra_name";

    private static final String[] FILTER_NAMES = {
            "Original", "B&N", "Sepia", "Vívido", "Frío", "Cálido", "Contraste", "Vintage"
    };

    private static final String[] CROP_LABELS = {
            "Original", "1:1", "4:3", "16:9", "3:4", "9:16"
    };

    private static final float[] CROP_RATIOS = {
            0f, 1f, 4f / 3f, 16f / 9f, 3f / 4f, 9f / 16f
    };

    private Uri sourceUri;
    private Bitmap originalBitmap;
    private Bitmap previewTransformed;
    private int lastTransformKey = Integer.MIN_VALUE;
    private ImageView previewImage;
    private ProgressBar progressBar;

    private LinearLayout filtersContainer;
    private LinearLayout cropContainer;
    private View panelFilters;
    private View panelAdjust;
    private View panelCrop;
    private Button tabFilters;
    private Button tabAdjust;
    private Button tabCrop;

    private SeekBar seekBrightness;
    private SeekBar seekContrast;
    private SeekBar seekSaturation;
    private TextView valBrightness;
    private TextView valContrast;
    private TextView valSaturation;

    private int rotationDeg = 0;
    private boolean flipHorizontal = false;
    private int selectedFilter = 0;
    private int selectedCrop = 0;
    private int brightness = 0; // -100..100
    private int contrast = 0;   // -100..100
    private int saturation = 0; // -100..100

    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);

        String uriStr = getIntent().getStringExtra(EXTRA_URI);
        if (uriStr == null) {
            finish();
            return;
        }
        sourceUri = Uri.parse(uriStr);

        bindViews();
        buildFilterChips();
        buildCropChips();
        setupListeners();

        progressBar.setVisibility(View.VISIBLE);
        ImageLoader.get().loadFullImage(this, sourceUri, 1920, bmp -> {
            progressBar.setVisibility(View.GONE);
            if (bmp == null) {
                Toast.makeText(this, "No se pudo cargar la imagen", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            originalBitmap = bmp;
            renderPreview();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bgExecutor.shutdownNow();
        if (previewTransformed != null && previewTransformed != originalBitmap && !previewTransformed.isRecycled()) {
            previewTransformed.recycle();
        }
        if (originalBitmap != null && !originalBitmap.isRecycled()) {
            originalBitmap.recycle();
        }
    }

    private void bindViews() {
        previewImage = findViewById(R.id.editorPreview);
        progressBar = findViewById(R.id.editorProgress);
        filtersContainer = findViewById(R.id.filtersContainer);
        cropContainer = findViewById(R.id.cropContainer);
        panelFilters = findViewById(R.id.panelFilters);
        panelAdjust = findViewById(R.id.panelAdjust);
        panelCrop = findViewById(R.id.panelCrop);
        tabFilters = findViewById(R.id.tabFilters);
        tabAdjust = findViewById(R.id.tabAdjust);
        tabCrop = findViewById(R.id.tabCrop);
        seekBrightness = findViewById(R.id.seekBrightness);
        seekContrast = findViewById(R.id.seekContrast);
        seekSaturation = findViewById(R.id.seekSaturation);
        valBrightness = findViewById(R.id.valBrightness);
        valContrast = findViewById(R.id.valContrast);
        valSaturation = findViewById(R.id.valSaturation);
    }

    private void setupListeners() {
        findViewById(R.id.btnEditorClose).setOnClickListener(v -> finish());
        findViewById(R.id.btnEditorReset).setOnClickListener(v -> resetAll());
        findViewById(R.id.btnEditorSave).setOnClickListener(v -> saveEditedCopy());

        findViewById(R.id.btnRotateLeft).setOnClickListener(v -> {
            rotationDeg = (rotationDeg + 270) % 360;
            renderPreview();
        });
        findViewById(R.id.btnRotateRight).setOnClickListener(v -> {
            rotationDeg = (rotationDeg + 90) % 360;
            renderPreview();
        });
        findViewById(R.id.btnFlipH).setOnClickListener(v -> {
            flipHorizontal = !flipHorizontal;
            renderPreview();
        });

        tabFilters.setOnClickListener(v -> switchToolTab(0));
        tabAdjust.setOnClickListener(v -> switchToolTab(1));
        tabCrop.setOnClickListener(v -> switchToolTab(2));

        SeekBar.OnSeekBarChangeListener sliderListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress - 100;
                if (seekBar == seekBrightness) {
                    brightness = val;
                    valBrightness.setText(String.valueOf(val));
                } else if (seekBar == seekContrast) {
                    contrast = val;
                    valContrast.setText(String.valueOf(val));
                } else if (seekBar == seekSaturation) {
                    saturation = val;
                    valSaturation.setText(String.valueOf(val));
                }
                renderPreview();
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };

        seekBrightness.setOnSeekBarChangeListener(sliderListener);
        seekContrast.setOnSeekBarChangeListener(sliderListener);
        seekSaturation.setOnSeekBarChangeListener(sliderListener);
    }

    private void switchToolTab(int idx) {
        panelFilters.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        panelAdjust.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        panelCrop.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);

        int activeColor = ContextCompat.getColor(this, R.color.aura_primary);
        int inactiveColor = Color.parseColor("#AAAAAA");
        tabFilters.setTextColor(idx == 0 ? activeColor : inactiveColor);
        tabAdjust.setTextColor(idx == 1 ? activeColor : inactiveColor);
        tabCrop.setTextColor(idx == 2 ? activeColor : inactiveColor);
    }

    private void buildFilterChips() {
        filtersContainer.removeAllViews();
        for (int i = 0; i < FILTER_NAMES.length; i++) {
            final int index = i;
            TextView chip = makeChip(FILTER_NAMES[i], i == selectedFilter);
            chip.setOnClickListener(v -> {
                selectedFilter = index;
                buildFilterChips();
                renderPreview();
            });
            filtersContainer.addView(chip);
        }
    }

    private void buildCropChips() {
        cropContainer.removeAllViews();
        for (int i = 0; i < CROP_LABELS.length; i++) {
            final int index = i;
            TextView chip = makeChip(CROP_LABELS[i], i == selectedCrop);
            chip.setOnClickListener(v -> {
                selectedCrop = index;
                buildCropChips();
                renderPreview();
            });
            cropContainer.addView(chip);
        }
    }

    private TextView makeChip(String label, boolean selected) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13f);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(selected ? Color.WHITE : Color.parseColor("#CCCCCC"));

        int padH = dp(16);
        int padV = dp(9);
        tv.setPadding(padH, padV, padH, padV);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(selected ? ContextCompat.getColor(this, R.color.aura_primary) : Color.parseColor("#1E1E2A"));
        tv.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, dp(8), 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void resetAll() {
        rotationDeg = 0;
        flipHorizontal = false;
        selectedFilter = 0;
        selectedCrop = 0;
        brightness = 0;
        contrast = 0;
        saturation = 0;
        seekBrightness.setProgress(100);
        seekContrast.setProgress(100);
        seekSaturation.setProgress(100);
        buildFilterChips();
        buildCropChips();
        renderPreview();
    }

    private ColorMatrix buildColorMatrix() {
        ColorMatrix result = new ColorMatrix();

        // Filter preset
        switch (selectedFilter) {
            case 1: // B&N
                result.setSaturation(0f);
                break;
            case 2: // Sepia
                ColorMatrix sep = new ColorMatrix();
                sep.setSaturation(0f);
                ColorMatrix sepScale = new ColorMatrix();
                sepScale.setScale(1.1f, 0.95f, 0.72f, 1f);
                result.postConcat(sep);
                result.postConcat(sepScale);
                break;
            case 3: // Vívido
                ColorMatrix vivid = new ColorMatrix();
                vivid.setSaturation(1.45f);
                result.postConcat(vivid);
                break;
            case 4: // Frío
                ColorMatrix cool = new ColorMatrix();
                cool.setScale(0.92f, 0.98f, 1.15f, 1f);
                result.postConcat(cool);
                break;
            case 5: // Cálido
                ColorMatrix warm = new ColorMatrix();
                warm.setScale(1.14f, 1.02f, 0.88f, 1f);
                result.postConcat(warm);
                break;
            case 6: // Contraste
                ColorMatrix hiCon = new ColorMatrix(new float[]{
                        1.3f, 0, 0, 0, -32,
                        0, 1.3f, 0, 0, -32,
                        0, 0, 1.3f, 0, -32,
                        0, 0, 0, 1, 0
                });
                result.postConcat(hiCon);
                break;
            case 7: // Vintage
                ColorMatrix vinSat = new ColorMatrix();
                vinSat.setSaturation(0.65f);
                ColorMatrix vinTint = new ColorMatrix(new float[]{
                        1.08f, 0, 0, 0, 10,
                        0, 0.98f, 0, 0, 6,
                        0, 0, 0.84f, 0, 12,
                        0, 0, 0, 1, 0
                });
                result.postConcat(vinSat);
                result.postConcat(vinTint);
                break;
            default:
                break;
        }

        // Saturation adjustment
        if (saturation != 0) {
            ColorMatrix sat = new ColorMatrix();
            float s = Math.max(0f, 1f + saturation / 100f);
            sat.setSaturation(s);
            result.postConcat(sat);
        }

        // Brightness + contrast adjustment
        if (brightness != 0 || contrast != 0) {
            float c = Math.max(0.2f, 1f + contrast / 100f);
            float t = (-0.5f * c + 0.5f) * 255f + brightness * 1.4f;
            ColorMatrix bc = new ColorMatrix(new float[]{
                    c, 0, 0, 0, t,
                    0, c, 0, 0, t,
                    0, 0, c, 0, t,
                    0, 0, 0, 1, 0
            });
            result.postConcat(bc);
        }

        return result;
    }

    private Bitmap renderTransformedBitmap(Bitmap source) {
        Matrix matrix = new Matrix();
        if (flipHorizontal) {
            matrix.postScale(-1f, 1f, source.getWidth() / 2f, source.getHeight() / 2f);
        }
        if (rotationDeg != 0) {
            matrix.postRotate(rotationDeg);
        }

        Bitmap transformed = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);

        // Apply crop ratio if selected
        float ratio = CROP_RATIOS[selectedCrop];
        Bitmap cropped = transformed;
        if (ratio > 0f) {
            int w = transformed.getWidth();
            int h = transformed.getHeight();
            float current = (float) w / h;
            int cw = w;
            int ch = h;
            if (current > ratio) {
                cw = Math.round(h * ratio);
            } else {
                ch = Math.round(w / ratio);
            }
            int x = Math.max(0, (w - cw) / 2);
            int y = Math.max(0, (h - ch) / 2);
            cropped = Bitmap.createBitmap(transformed, x, y, cw, ch);
            if (cropped != transformed && transformed != source) {
                transformed.recycle();
            }
        }

        Bitmap out = Bitmap.createBitmap(cropped.getWidth(), cropped.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(buildColorMatrix()));
        canvas.drawBitmap(cropped, 0f, 0f, paint);

        if (cropped != source) {
            cropped.recycle();
        }
        return out;
    }

    private Bitmap applyGeometry(Bitmap source) {
        Matrix matrix = new Matrix();
        if (flipHorizontal) {
            matrix.postScale(-1f, 1f, source.getWidth() / 2f, source.getHeight() / 2f);
        }
        if (rotationDeg != 0) {
            matrix.postRotate(rotationDeg);
        }

        Bitmap transformed = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);

        float ratio = CROP_RATIOS[selectedCrop];
        if (ratio > 0f) {
            int w = transformed.getWidth();
            int h = transformed.getHeight();
            float current = (float) w / h;
            int cw = w;
            int ch = h;
            if (current > ratio) {
                cw = Math.round(h * ratio);
            } else {
                ch = Math.round(w / ratio);
            }
            int x = Math.max(0, (w - cw) / 2);
            int y = Math.max(0, (h - ch) / 2);
            Bitmap cropped = Bitmap.createBitmap(transformed, x, y, cw, ch);
            if (cropped != transformed && transformed != source) {
                transformed.recycle();
            }
            return cropped;
        }
        return transformed;
    }

    private void renderPreview() {
        if (originalBitmap == null || originalBitmap.isRecycled()) return;
        int key = (rotationDeg * 100) + (flipHorizontal ? 10 : 0) + selectedCrop;
        if (key != lastTransformKey) {
            Bitmap next;
            if (rotationDeg == 0 && !flipHorizontal && selectedCrop == 0) {
                next = originalBitmap;
            } else {
                next = applyGeometry(originalBitmap);
            }
            Bitmap prev = previewTransformed;
            previewTransformed = next;
            previewImage.setImageBitmap(previewTransformed);
            if (prev != null && prev != originalBitmap && prev != previewTransformed && !prev.isRecycled()) {
                prev.recycle();
            }
            lastTransformKey = key;
        }
        previewImage.setColorFilter(new ColorMatrixColorFilter(buildColorMatrix()));
    }

    private void saveEditedCopy() {
        if (originalBitmap == null) return;
        progressBar.setVisibility(View.VISIBLE);
        findViewById(R.id.btnEditorSave).setEnabled(false);

        bgExecutor.execute(() -> {
            boolean success = false;
            try {
                Bitmap full = ImageLoader.decodeSampledBitmap(getContentResolver(), sourceUri, 2560);
                Bitmap base = full != null ? full : originalBitmap;
                Bitmap edited = renderTransformedBitmap(base);
                if (full != null && full != originalBitmap) {
                    full.recycle();
                }

                String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                String fileName = "AURA_" + timeStamp + ".jpg";

                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Aura");
                    values.put(MediaStore.Images.Media.IS_PENDING, 1);
                }

                Uri newUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (newUri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(newUri)) {
                        if (os != null) {
                            success = edited.compress(Bitmap.CompressFormat.JPEG, 95, os);
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentValues done = new ContentValues();
                        done.put(MediaStore.Images.Media.IS_PENDING, 0);
                        getContentResolver().update(newUri, done, null, null);
                    }
                }
                edited.recycle();
            } catch (Throwable ignored) {
                success = false;
            }

            boolean ok = success;
            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                findViewById(R.id.btnEditorSave).setEnabled(true);
                if (ok) {
                    ViewerSession.markChanged();
                    Toast.makeText(this, R.string.editor_saved, Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(this, R.string.editor_save_error, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
