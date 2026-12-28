package com.aura.galeria.ui;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.aura.galeria.R;
import com.aura.galeria.data.MediaRepository;
import com.aura.galeria.data.PreferencesManager;
import com.aura.galeria.data.ViewerSession;
import com.aura.galeria.model.MediaItem;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ViewerActivity extends AppCompatActivity {
    public static final String EXTRA_START_INDEX = "extra_start_index";

    private PreferencesManager prefs;
    private List<MediaItem> items;
    private ViewerPagerAdapter adapter;
    private ViewPager2 pager;
    private View topBar;
    private View bottomBar;
    private TextView titleView;
    private TextView subtitleView;
    private ImageView iconFavorite;
    private View actionEdit;

    private boolean chromeVisible = true;
    private boolean slideshowRunning = false;
    private final Handler slideshowHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    private final Runnable slideshowRunnable = new Runnable() {
        @Override
        public void run() {
            if (!slideshowRunning || items.isEmpty()) return;
            int next = (pager.getCurrentItem() + 1) % items.size();
            pager.setCurrentItem(next, true);
            slideshowHandler.postDelayed(this, 3000);
        }
    };

    private final ActivityResultLauncher<IntentSenderRequest> deleteLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    removeCurrentItem();
                    Toast.makeText(this, "Eliminado", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viewer);
        prefs = new PreferencesManager(this);

        items = ViewerSession.getItems();
        if (items.isEmpty()) {
            finish();
            return;
        }

        pager = findViewById(R.id.viewerPager);
        topBar = findViewById(R.id.viewerTopBar);
        bottomBar = findViewById(R.id.viewerBottomBar);
        titleView = findViewById(R.id.viewerTitle);
        subtitleView = findViewById(R.id.viewerSubtitle);
        iconFavorite = findViewById(R.id.iconFavorite);
        actionEdit = findViewById(R.id.actionEdit);

        adapter = new ViewerPagerAdapter(items, this::toggleChrome);
        pager.setAdapter(adapter);
        pager.setOffscreenPageLimit(1);

        int startIndex = Math.max(0, Math.min(items.size() - 1, getIntent().getIntExtra(EXTRA_START_INDEX, 0)));
        pager.setCurrentItem(startIndex, false);
        updateHeaderFor(startIndex);

        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateHeaderFor(position);
            }
        });

        findViewById(R.id.btnViewerBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnViewerMore).setOnClickListener(this::showMoreMenu);

        findViewById(R.id.actionFavorite).setOnClickListener(v -> {
            MediaItem current = getCurrentItem();
            if (current == null) return;
            boolean fav = prefs.toggleFavorite(current.getUriString());
            ViewerSession.markChanged();
            updateFavoriteIcon(fav);
        });

        findViewById(R.id.actionShare).setOnClickListener(v -> {
            MediaItem current = getCurrentItem();
            if (current != null) MediaRepository.shareSingle(this, current);
        });

        actionEdit.setOnClickListener(v -> {
            MediaItem current = getCurrentItem();
            if (current == null || current.isVideo) return;
            stopSlideshow();
            Intent intent = new Intent(this, EditorActivity.class);
            intent.putExtra(EditorActivity.EXTRA_URI, current.getUriString());
            intent.putExtra(EditorActivity.EXTRA_NAME, current.displayName);
            startActivity(intent);
        });

        findViewById(R.id.actionDetails).setOnClickListener(v -> showDetailsDialog());
        findViewById(R.id.actionDelete).setOnClickListener(v -> confirmDeleteCurrent());
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopSlideshow();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSlideshow();
        bgExecutor.shutdownNow();
    }

    private MediaItem getCurrentItem() {
        int pos = pager.getCurrentItem();
        if (pos < 0 || pos >= items.size()) return null;
        return items.get(pos);
    }

    private void updateHeaderFor(int position) {
        if (position < 0 || position >= items.size()) return;
        MediaItem item = items.get(position);
        titleView.setText(item.displayName);
        subtitleView.setText(MediaRepository.formatDateTime(item.getBestDateMs()) + "  •  " + (position + 1) + "/" + items.size());
        updateFavoriteIcon(prefs.isFavorite(item.getUriString()));
        actionEdit.setVisibility(item.isVideo ? View.GONE : View.VISIBLE);
    }

    private void updateFavoriteIcon(boolean fav) {
        iconFavorite.setImageResource(fav ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
        int tint = fav
                ? ContextCompat.getColor(this, R.color.aura_favorite)
                : ContextCompat.getColor(this, android.R.color.white);
        iconFavorite.setImageTintList(ColorStateList.valueOf(tint));
    }

    private void toggleChrome() {
        chromeVisible = !chromeVisible;
        adapter.setChromeVisible(chromeVisible);
        topBar.animate().alpha(chromeVisible ? 1f : 0f).setDuration(180).withEndAction(() ->
                topBar.setVisibility(chromeVisible ? View.VISIBLE : View.GONE)).start();
        bottomBar.animate().alpha(chromeVisible ? 1f : 0f).setDuration(180).withEndAction(() ->
                bottomBar.setVisibility(chromeVisible ? View.VISIBLE : View.GONE)).start();
        if (chromeVisible) {
            topBar.setVisibility(View.VISIBLE);
            bottomBar.setVisibility(View.VISIBLE);
        }
    }

    private void showMoreMenu(View anchor) {
        MediaItem current = getCurrentItem();
        if (current == null) return;
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, slideshowRunning ? "Detener presentación" : getString(R.string.action_slideshow));
        if (!current.isVideo) {
            popup.getMenu().add(0, 2, 1, R.string.action_wallpaper);
        }
        popup.getMenu().add(0, 3, 2, R.string.action_open_with);
        popup.getMenu().add(0, 4, 3, R.string.action_details);
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) {
                toggleSlideshow();
            } else if (id == 2) {
                Intent wall = new Intent(Intent.ACTION_ATTACH_DATA);
                wall.setDataAndType(current.uri, current.mimeType);
                wall.putExtra("mimeType", current.mimeType);
                wall.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivity(Intent.createChooser(wall, getString(R.string.action_wallpaper)));
                } catch (Exception e) {
                    Toast.makeText(this, "No se encontró selector de fondos", Toast.LENGTH_SHORT).show();
                }
            } else if (id == 3) {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(current.uri, current.mimeType);
                view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivity(Intent.createChooser(view, getString(R.string.action_open_with)));
                } catch (Exception e) {
                    Toast.makeText(this, "No hay aplicación compatible", Toast.LENGTH_SHORT).show();
                }
            } else if (id == 4) {
                showDetailsDialog();
            }
            return true;
        });
        popup.show();
    }

    private void toggleSlideshow() {
        if (slideshowRunning) {
            stopSlideshow();
            Toast.makeText(this, "Presentación detenida", Toast.LENGTH_SHORT).show();
        } else {
            slideshowRunning = true;
            if (chromeVisible) toggleChrome();
            slideshowHandler.postDelayed(slideshowRunnable, 3000);
            Toast.makeText(this, "Presentación iniciada (3 s)", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopSlideshow() {
        slideshowRunning = false;
        slideshowHandler.removeCallbacks(slideshowRunnable);
    }

    private void showDetailsDialog() {
        MediaItem current = getCurrentItem();
        if (current == null) return;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_details, null);
        TextView detailsText = dialogView.findViewById(R.id.detailsText);
        detailsText.setText("Cargando información…");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.action_details)
                .setView(dialogView)
                .setPositiveButton(R.string.ok, null)
                .create();
        dialog.show();

        bgExecutor.execute(() -> {
            String info = MediaRepository.buildDetailsText(getApplicationContext(), current);
            runOnUiThread(() -> detailsText.setText(info));
        });
    }

    private void confirmDeleteCurrent() {
        MediaItem current = getCurrentItem();
        if (current == null) return;
        stopSlideshow();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            PendingIntent pi = MediaStore.createDeleteRequest(
                    getContentResolver(), Collections.singletonList(current.uri));
            deleteLauncher.launch(new IntentSenderRequest.Builder(pi.getIntentSender()).build());
        } else {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_confirm_title)
                    .setMessage(current.displayName)
                    .setPositiveButton(R.string.delete, (d, w) -> bgExecutor.execute(() -> {
                        try {
                            int count = getContentResolver().delete(current.uri, null, null);
                            runOnUiThread(() -> {
                                if (count > 0) {
                                    removeCurrentItem();
                                    Toast.makeText(this, "Eliminado", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(this, "No se pudo eliminar", Toast.LENGTH_SHORT).show();
                                }
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> Toast.makeText(this, "Error al eliminar", Toast.LENGTH_SHORT).show());
                        }
                    }))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }
    }

    private void removeCurrentItem() {
        int pos = pager.getCurrentItem();
        if (pos < 0 || pos >= items.size()) return;
        MediaItem removed = items.remove(pos);
        ViewerSession.removeByUri(removed.getUriString());
        adapter.notifyItemRemoved(pos);
        if (items.isEmpty()) {
            finish();
        } else {
            int nextPos = Math.min(pos, items.size() - 1);
            pager.setCurrentItem(nextPos, false);
            updateHeaderFor(nextPos);
        }
    }
}
