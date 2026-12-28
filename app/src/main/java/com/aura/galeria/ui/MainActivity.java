package com.aura.galeria.ui;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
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
import com.aura.galeria.data.ImageLoader;
import com.aura.galeria.data.MediaRepository;
import com.aura.galeria.data.PermissionHelper;
import com.aura.galeria.data.PreferencesManager;
import com.aura.galeria.data.ViewerSession;
import com.aura.galeria.model.AlbumItem;
import com.aura.galeria.model.MediaItem;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int TAB_PHOTOS = 0;
    private static final int TAB_ALBUMS = 1;
    private static final int TAB_VIDEOS = 2;
    private static final int TAB_FAVORITES = 3;

    private PreferencesManager prefs;
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();

    private View normalHeader;
    private View selectionHeader;
    private View searchBarContainer;
    private View partialBanner;
    private View permissionView;
    private View emptyView;
    private TextView headerTitle;
    private TextView emptyTitle;
    private TextView emptyDesc;
    private TextView selectionCount;
    private EditText searchInput;
    private ImageButton btnClearSearch;
    private ImageButton btnGrid;
    private ProgressBar loadingBar;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private BottomNavigationView bottomNav;

    private MediaGridAdapter mediaAdapter;
    private AlbumGridAdapter albumAdapter;

    private List<MediaItem> allMedia = new ArrayList<>();
    private List<AlbumItem> allAlbums = new ArrayList<>();
    private int currentTab = TAB_PHOTOS;
    private String searchQuery = "";
    private List<MediaItem> pendingDeleteLegacy = new ArrayList<>();

    private final ActivityResultLauncher<String[]> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                updatePermissionUi();
                if (PermissionHelper.hasAnyMediaAccess(this)) {
                    loadLibrary(true);
                }
            });

    private final ActivityResultLauncher<IntentSenderRequest> deleteLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    Toast.makeText(this, "Elementos eliminados", Toast.LENGTH_SHORT).show();
                    mediaAdapter.clearSelection();
                    loadLibrary(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new PreferencesManager(this);

        bindViews();
        setupAdapters();
        setupListeners();
        setupBackNavigation();

        updatePermissionUi();
        if (PermissionHelper.hasAnyMediaAccess(this)) {
            loadLibrary(true);
        } else {
            permLauncher.launch(PermissionHelper.requiredPermissions());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (PermissionHelper.hasAnyMediaAccess(this)) {
            updatePermissionUi();
            mediaAdapter.setFavorites(prefs.getFavorites());
            if (ViewerSession.consumeChanged() || allMedia.isEmpty()) {
                loadLibrary(false);
            } else {
                refreshVisibleTab();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bgExecutor.shutdownNow();
    }

    private void bindViews() {
        normalHeader = findViewById(R.id.normalHeader);
        selectionHeader = findViewById(R.id.selectionHeader);
        searchBarContainer = findViewById(R.id.searchBarContainer);
        partialBanner = findViewById(R.id.partialBanner);
        permissionView = findViewById(R.id.permissionView);
        emptyView = findViewById(R.id.emptyView);
        headerTitle = findViewById(R.id.headerTitle);
        emptyTitle = findViewById(R.id.emptyTitle);
        emptyDesc = findViewById(R.id.emptyDesc);
        selectionCount = findViewById(R.id.selectionCount);
        searchInput = findViewById(R.id.searchInput);
        btnClearSearch = findViewById(R.id.btnClearSearch);
        btnGrid = findViewById(R.id.btnGrid);
        loadingBar = findViewById(R.id.loadingBar);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        recyclerView = findViewById(R.id.recyclerView);
        bottomNav = findViewById(R.id.bottomNav);
    }

    private void setupAdapters() {
        int screenWidth = getScreenWidthPx();
        mediaAdapter = new MediaGridAdapter(new MediaGridAdapter.Listener() {
            @Override
            public void onMediaClick(MediaItem item, int mediaIndex) {
                ViewerSession.setItems(mediaAdapter.getFlatMedia());
                Intent intent = new Intent(MainActivity.this, ViewerActivity.class);
                intent.putExtra(ViewerActivity.EXTRA_START_INDEX, mediaIndex);
                startActivity(intent);
            }

            @Override
            public void onSelectionChanged(int count) {
                if (count > 0) {
                    normalHeader.setVisibility(View.GONE);
                    selectionHeader.setVisibility(View.VISIBLE);
                    selectionCount.setText(count + (count == 1 ? " seleccionado" : " seleccionados"));
                } else {
                    normalHeader.setVisibility(View.VISIBLE);
                    selectionHeader.setVisibility(View.GONE);
                }
            }
        });
        mediaAdapter.setThumbSizePx(screenWidth / prefs.getGridSpan());

        albumAdapter = new AlbumGridAdapter(album -> {
            Intent intent = new Intent(MainActivity.this, AlbumActivity.class);
            intent.putExtra(AlbumActivity.EXTRA_ALBUM_ID, album.id);
            intent.putExtra(AlbumActivity.EXTRA_ALBUM_NAME, album.name);
            startActivity(intent);
        });
        albumAdapter.setThumbSizePx(screenWidth / 2);

        applyLayoutManager();
    }

    private void applyLayoutManager() {
        int screenWidth = getScreenWidthPx();
        if (currentTab == TAB_ALBUMS) {
            GridLayoutManager lm = new GridLayoutManager(this, 2);
            recyclerView.setLayoutManager(lm);
            albumAdapter.setThumbSizePx(screenWidth / 2);
            recyclerView.setAdapter(albumAdapter);
            btnGrid.setVisibility(View.GONE);
        } else {
            int span = prefs.getGridSpan();
            GridLayoutManager lm = new GridLayoutManager(this, span);
            lm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override
                public int getSpanSize(int position) {
                    return mediaAdapter.isHeaderAt(position) ? span : 1;
                }
            });
            recyclerView.setLayoutManager(lm);
            mediaAdapter.setThumbSizePx(screenWidth / span);
            recyclerView.setAdapter(mediaAdapter);
            btnGrid.setVisibility(View.VISIBLE);
        }
    }

    private void setupListeners() {
        findViewById(R.id.btnGrantPerm).setOnClickListener(v ->
                permLauncher.launch(PermissionHelper.requiredPermissions()));

        findViewById(R.id.btnOpenSettings).setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", getPackageName(), null));
            startActivity(intent);
        });

        findViewById(R.id.btnManagePartial).setOnClickListener(v ->
                permLauncher.launch(PermissionHelper.requiredPermissions()));

        swipeRefresh.setOnRefreshListener(() -> loadLibrary(false));

        bottomNav.setOnItemSelectedListener(item -> {
            if (mediaAdapter.isSelectionMode()) {
                mediaAdapter.clearSelection();
            }
            int id = item.getItemId();
            if (id == R.id.nav_photos) currentTab = TAB_PHOTOS;
            else if (id == R.id.nav_albums) currentTab = TAB_ALBUMS;
            else if (id == R.id.nav_videos) currentTab = TAB_VIDEOS;
            else if (id == R.id.nav_favorites) currentTab = TAB_FAVORITES;

            applyLayoutManager();
            refreshVisibleTab();
            return true;
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.getDefault()) : "";
                btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                refreshVisibleTab();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> searchInput.setText(""));

        btnGrid.setOnClickListener(v -> {
            int next = prefs.getGridSpan() + 1;
            if (next > 4) next = 2;
            prefs.setGridSpan(next);
            applyLayoutManager();
            refreshVisibleTab();
            Toast.makeText(this, next + " columnas", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnSort).setOnClickListener(this::showSortMenu);
        findViewById(R.id.btnMore).setOnClickListener(this::showMoreMenu);

        // Selection actions
        findViewById(R.id.btnCloseSelection).setOnClickListener(v -> mediaAdapter.clearSelection());
        Button btnSelectAll = findViewById(R.id.btnSelectAll);
        btnSelectAll.setOnClickListener(v -> mediaAdapter.selectAll());

        findViewById(R.id.btnSelFavorite).setOnClickListener(v -> {
            List<MediaItem> selected = mediaAdapter.getSelectedItems();
            if (selected.isEmpty()) return;
            boolean anyNotFav = false;
            for (MediaItem m : selected) {
                if (!prefs.isFavorite(m.getUriString())) {
                    anyNotFav = true;
                    break;
                }
            }
            for (MediaItem m : selected) {
                prefs.setFavorite(m.getUriString(), anyNotFav);
            }
            mediaAdapter.setFavorites(prefs.getFavorites());
            mediaAdapter.clearSelection();
            refreshVisibleTab();
            Toast.makeText(this, anyNotFav ? "Agregado a favoritos" : "Quitado de favoritos", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnSelShare).setOnClickListener(v -> {
            List<MediaItem> selected = mediaAdapter.getSelectedItems();
            if (!selected.isEmpty()) {
                MediaRepository.shareMultiple(this, selected);
            }
        });

        findViewById(R.id.btnSelDelete).setOnClickListener(v -> {
            List<MediaItem> selected = mediaAdapter.getSelectedItems();
            if (!selected.isEmpty()) {
                requestDelete(selected);
            }
        });
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mediaAdapter.isSelectionMode()) {
                    mediaAdapter.clearSelection();
                } else if (!searchQuery.isEmpty()) {
                    searchInput.setText("");
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void updatePermissionUi() {
        boolean hasAccess = PermissionHelper.hasAnyMediaAccess(this);
        permissionView.setVisibility(hasAccess ? View.GONE : View.VISIBLE);
        partialBanner.setVisibility(PermissionHelper.hasPartialAccessOnly(this) ? View.VISIBLE : View.GONE);
    }

    private void loadLibrary(boolean showSpinner) {
        if (showSpinner) {
            loadingBar.setVisibility(View.VISIBLE);
        }
        int sortMode = prefs.getSortMode();
        Set<String> favs = prefs.getFavorites();

        bgExecutor.execute(() -> {
            List<MediaItem> items = MediaRepository.loadAllMedia(getApplicationContext(), sortMode);
            List<AlbumItem> albums = MediaRepository.buildAlbums(getApplicationContext(), items, favs);

            runOnUiThread(() -> {
                loadingBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                allMedia = items;
                allAlbums = albums;
                mediaAdapter.setFavorites(favs);
                refreshVisibleTab();
            });
        });
    }

    private void refreshVisibleTab() {
        if (!PermissionHelper.hasAnyMediaAccess(this)) return;

        Set<String> favs = prefs.getFavorites();
        allAlbums = MediaRepository.buildAlbums(this, allMedia, favs);

        switch (currentTab) {
            case TAB_ALBUMS:
                headerTitle.setText(R.string.nav_albums);
                break;
            case TAB_VIDEOS:
                headerTitle.setText(R.string.nav_videos);
                break;
            case TAB_FAVORITES:
                headerTitle.setText(R.string.nav_favorites);
                break;
            default:
                headerTitle.setText(R.string.app_name);
                break;
        }

        if (currentTab == TAB_ALBUMS) {
            List<AlbumItem> filtered = new ArrayList<>();
            for (AlbumItem a : allAlbums) {
                if (searchQuery.isEmpty() || a.name.toLowerCase(Locale.getDefault()).contains(searchQuery)) {
                    filtered.add(a);
                }
            }
            albumAdapter.submitAlbums(filtered);
            showEmpty(filtered.isEmpty(), R.string.empty_title, R.string.empty_desc);
            return;
        }

        List<MediaItem> filtered = new ArrayList<>();
        for (MediaItem item : allMedia) {
            if (currentTab == TAB_VIDEOS && !item.isVideo) continue;
            if (currentTab == TAB_FAVORITES && !favs.contains(item.getUriString())) continue;
            if (!searchQuery.isEmpty()) {
                boolean matchName = item.displayName.toLowerCase(Locale.getDefault()).contains(searchQuery);
                boolean matchBucket = item.bucketName.toLowerCase(Locale.getDefault()).contains(searchQuery);
                if (!matchName && !matchBucket) continue;
            }
            filtered.add(item);
        }

        boolean groupByDate = prefs.getSortMode() == PreferencesManager.SORT_NEWEST
                || prefs.getSortMode() == PreferencesManager.SORT_OLDEST;
        mediaAdapter.submitItems(this, filtered, groupByDate);

        if (currentTab == TAB_FAVORITES) {
            showEmpty(filtered.isEmpty(), R.string.empty_fav_title, R.string.empty_fav_desc);
        } else {
            showEmpty(filtered.isEmpty(), R.string.empty_title, R.string.empty_desc);
        }
    }

    private void showEmpty(boolean empty, int titleRes, int descRes) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            emptyTitle.setText(titleRes);
            emptyDesc.setText(descRes);
        }
    }

    private void showSortMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, PreferencesManager.SORT_NEWEST, 0, R.string.sort_newest);
        popup.getMenu().add(0, PreferencesManager.SORT_OLDEST, 1, R.string.sort_oldest);
        popup.getMenu().add(0, PreferencesManager.SORT_NAME, 2, R.string.sort_name);
        popup.getMenu().add(0, PreferencesManager.SORT_SIZE, 3, R.string.sort_size);
        popup.setOnMenuItemClickListener(item -> {
            prefs.setSortMode(item.getItemId());
            MediaRepository.sortItems(allMedia, item.getItemId());
            refreshVisibleTab();
            return true;
        });
        popup.show();
    }

    private void showMoreMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, R.string.action_refresh);
        popup.getMenu().add(0, 2, 1, R.string.action_theme);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                ImageLoader.get().clearCache();
                loadLibrary(true);
            } else if (item.getItemId() == 2) {
                showThemeDialog();
            }
            return true;
        });
        popup.show();
    }

    private void showThemeDialog() {
        String[] options = new String[]{
                getString(R.string.theme_system),
                getString(R.string.theme_dark),
                getString(R.string.theme_light)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_theme)
                .setSingleChoiceItems(options, prefs.getThemeMode(), (dialog, which) -> {
                    prefs.setThemeMode(which);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void requestDelete(List<MediaItem> items) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            List<Uri> uris = new ArrayList<>();
            for (MediaItem m : items) uris.add(m.uri);
            PendingIntent pi = MediaStore.createDeleteRequest(getContentResolver(), uris);
            IntentSenderRequest req = new IntentSenderRequest.Builder(pi.getIntentSender()).build();
            deleteLauncher.launch(req);
        } else {
            pendingDeleteLegacy = items;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_confirm_title)
                    .setMessage(getString(R.string.delete_confirm_msg) + " (" + items.size() + ")")
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        bgExecutor.execute(() -> {
                            int deleted = 0;
                            for (MediaItem m : pendingDeleteLegacy) {
                                try {
                                    deleted += getContentResolver().delete(m.uri, null, null);
                                } catch (Exception ignored) {
                                }
                            }
                            int finalDeleted = deleted;
                            runOnUiThread(() -> {
                                Toast.makeText(this, finalDeleted + " eliminados", Toast.LENGTH_SHORT).show();
                                mediaAdapter.clearSelection();
                                loadLibrary(false);
                            });
                        });
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }
    }

    private int getScreenWidthPx() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        return Math.max(720, dm.widthPixels);
    }
}
