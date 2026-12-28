package com.aura.galeria.ui;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.aura.galeria.R;
import com.aura.galeria.data.MediaRepository;
import com.aura.galeria.data.PreferencesManager;
import com.aura.galeria.data.ViewerSession;
import com.aura.galeria.model.AlbumItem;
import com.aura.galeria.model.MediaItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AlbumActivity extends AppCompatActivity {
    public static final String EXTRA_ALBUM_ID = "extra_album_id";
    public static final String EXTRA_ALBUM_NAME = "extra_album_name";

    private PreferencesManager prefs;
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    private String albumId;
    private TextView albumCount;
    private View normalHeader;
    private View selectionHeader;
    private TextView selCount;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private MediaGridAdapter adapter;
    private List<MediaItem> albumItems = new ArrayList<>();

    private final ActivityResultLauncher<IntentSenderRequest> deleteLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    adapter.clearSelection();
                    loadAlbum();
                    Toast.makeText(this, "Elementos eliminados", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_album);
        prefs = new PreferencesManager(this);

        albumId = getIntent().getStringExtra(EXTRA_ALBUM_ID);
        String name = getIntent().getStringExtra(EXTRA_ALBUM_NAME);

        TextView title = findViewById(R.id.albumTitle);
        title.setText(name != null ? name : "Álbum");
        albumCount = findViewById(R.id.albumCount);
        normalHeader = findViewById(R.id.albumNormalHeader);
        selectionHeader = findViewById(R.id.albumSelectionHeader);
        selCount = findViewById(R.id.albumSelCount);
        swipeRefresh = findViewById(R.id.albumSwipeRefresh);
        recyclerView = findViewById(R.id.albumRecyclerView);

        adapter = new MediaGridAdapter(new MediaGridAdapter.Listener() {
            @Override
            public void onMediaClick(MediaItem item, int mediaIndex) {
                ViewerSession.setItems(adapter.getFlatMedia());
                Intent intent = new Intent(AlbumActivity.this, ViewerActivity.class);
                intent.putExtra(ViewerActivity.EXTRA_START_INDEX, mediaIndex);
                startActivity(intent);
            }

            @Override
            public void onSelectionChanged(int count) {
                if (count > 0) {
                    normalHeader.setVisibility(View.GONE);
                    selectionHeader.setVisibility(View.VISIBLE);
                    selCount.setText(count + (count == 1 ? " seleccionado" : " seleccionados"));
                } else {
                    normalHeader.setVisibility(View.VISIBLE);
                    selectionHeader.setVisibility(View.GONE);
                }
            }
        });

        applyGrid();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAlbumCloseSel).setOnClickListener(v -> adapter.clearSelection());
        swipeRefresh.setOnRefreshListener(this::loadAlbum);

        findViewById(R.id.btnAlbumGrid).setOnClickListener(v -> {
            int next = prefs.getGridSpan() + 1;
            if (next > 4) next = 2;
            prefs.setGridSpan(next);
            applyGrid();
            adapter.submitItems(this, albumItems, false);
        });

        findViewById(R.id.btnAlbumSort).setOnClickListener(anchor -> {
            PopupMenu popup = new PopupMenu(this, anchor);
            popup.getMenu().add(0, PreferencesManager.SORT_NEWEST, 0, R.string.sort_newest);
            popup.getMenu().add(0, PreferencesManager.SORT_OLDEST, 1, R.string.sort_oldest);
            popup.getMenu().add(0, PreferencesManager.SORT_NAME, 2, R.string.sort_name);
            popup.getMenu().add(0, PreferencesManager.SORT_SIZE, 3, R.string.sort_size);
            popup.setOnMenuItemClickListener(item -> {
                prefs.setSortMode(item.getItemId());
                MediaRepository.sortItems(albumItems, item.getItemId());
                adapter.submitItems(this, albumItems, false);
                return true;
            });
            popup.show();
        });

        findViewById(R.id.btnAlbumSelFav).setOnClickListener(v -> {
            List<MediaItem> selected = adapter.getSelectedItems();
            if (selected.isEmpty()) return;
            for (MediaItem m : selected) prefs.toggleFavorite(m.getUriString());
            adapter.setFavorites(prefs.getFavorites());
            adapter.clearSelection();
            ViewerSession.markChanged();
        });

        findViewById(R.id.btnAlbumSelShare).setOnClickListener(v ->
                MediaRepository.shareMultiple(this, adapter.getSelectedItems()));

        findViewById(R.id.btnAlbumSelDelete).setOnClickListener(v -> {
            List<MediaItem> selected = adapter.getSelectedItems();
            if (selected.isEmpty()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                List<Uri> uris = new ArrayList<>();
                for (MediaItem m : selected) uris.add(m.uri);
                PendingIntent pi = MediaStore.createDeleteRequest(getContentResolver(), uris);
                deleteLauncher.launch(new IntentSenderRequest.Builder(pi.getIntentSender()).build());
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.delete_confirm_title)
                        .setMessage(R.string.delete_confirm_msg)
                        .setPositiveButton(R.string.delete, (d, w) -> bgExecutor.execute(() -> {
                            for (MediaItem m : selected) {
                                try {
                                    getContentResolver().delete(m.uri, null, null);
                                } catch (Exception ignored) {
                                }
                            }
                            runOnUiThread(() -> {
                                adapter.clearSelection();
                                loadAlbum();
                            });
                        }))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (adapter.isSelectionMode()) {
                    adapter.clearSelection();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        loadAlbum();
    }

    @Override
    protected void onResume() {
        super.onResume();
        adapter.setFavorites(prefs.getFavorites());
        if (ViewerSession.consumeChanged()) {
            loadAlbum();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bgExecutor.shutdownNow();
    }

    private void applyGrid() {
        int span = prefs.getGridSpan();
        DisplayMetrics dm = getResources().getDisplayMetrics();
        adapter.setThumbSizePx(Math.max(720, dm.widthPixels) / span);
        recyclerView.setLayoutManager(new GridLayoutManager(this, span));
        recyclerView.setAdapter(adapter);
    }

    private void loadAlbum() {
        int sortMode = prefs.getSortMode();
        Set<String> favs = prefs.getFavorites();
        bgExecutor.execute(() -> {
            List<MediaItem> all = MediaRepository.loadAllMedia(getApplicationContext(), sortMode);
            List<MediaItem> filtered = new ArrayList<>();
            for (MediaItem item : all) {
                if (AlbumItem.ID_ALL.equals(albumId)) {
                    filtered.add(item);
                } else if (AlbumItem.ID_VIDEOS.equals(albumId) && item.isVideo) {
                    filtered.add(item);
                } else if (AlbumItem.ID_FAVORITES.equals(albumId) && favs.contains(item.getUriString())) {
                    filtered.add(item);
                } else if (item.bucketId.equals(albumId)) {
                    filtered.add(item);
                }
            }
            runOnUiThread(() -> {
                swipeRefresh.setRefreshing(false);
                albumItems = filtered;
                albumCount.setText(filtered.size() + (filtered.size() == 1 ? " elemento" : " elementos"));
                adapter.setFavorites(favs);
                adapter.submitItems(this, filtered, false);
            });
        });
    }
}
