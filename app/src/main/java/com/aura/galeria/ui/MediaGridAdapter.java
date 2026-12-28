package com.aura.galeria.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.aura.galeria.R;
import com.aura.galeria.data.ImageLoader;
import com.aura.galeria.data.MediaRepository;
import com.aura.galeria.model.MediaItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MediaGridAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public static final int TYPE_HEADER = 0;
    public static final int TYPE_MEDIA = 1;

    public static class Row {
        public final boolean isHeader;
        public final String headerTitle;
        public final MediaItem item;
        public final int mediaIndex;

        private Row(String headerTitle) {
            this.isHeader = true;
            this.headerTitle = headerTitle;
            this.item = null;
            this.mediaIndex = -1;
        }

        private Row(MediaItem item, int mediaIndex) {
            this.isHeader = false;
            this.headerTitle = null;
            this.item = item;
            this.mediaIndex = mediaIndex;
        }
    }

    public interface Listener {
        void onMediaClick(MediaItem item, int mediaIndex);
        void onSelectionChanged(int count);
    }

    private final List<Row> rows = new ArrayList<>();
    private final List<MediaItem> flatMedia = new ArrayList<>();
    private final Set<String> selectedUris = new LinkedHashSet<>();
    private Set<String> favoriteUris = new HashSet<>();
    private boolean selectionMode = false;
    private int thumbSizePx = 300;
    private final Listener listener;

    public MediaGridAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setThumbSizePx(int sizePx) {
        this.thumbSizePx = Math.max(180, sizePx);
    }

    public void setFavorites(Set<String> favorites) {
        this.favoriteUris = new HashSet<>(favorites);
        notifyDataSetChanged();
    }

    public void submitItems(Context context, List<MediaItem> items, boolean groupByDate) {
        rows.clear();
        flatMedia.clear();
        flatMedia.addAll(items);

        String lastHeader = null;
        for (int i = 0; i < items.size(); i++) {
            MediaItem item = items.get(i);
            if (groupByDate) {
                String header = MediaRepository.formatDateHeader(context, item.getBestDateMs());
                if (!header.equals(lastHeader)) {
                    rows.add(new Row(header));
                    lastHeader = header;
                }
            }
            rows.add(new Row(item, i));
        }

        // Remove stale selections
        Set<String> existing = new HashSet<>();
        for (MediaItem m : flatMedia) existing.add(m.getUriString());
        selectedUris.retainAll(existing);
        if (selectedUris.isEmpty() && selectionMode) {
            selectionMode = false;
            listener.onSelectionChanged(0);
        }

        notifyDataSetChanged();
    }

    public List<MediaItem> getFlatMedia() {
        return new ArrayList<>(flatMedia);
    }

    public boolean isHeaderAt(int position) {
        return position >= 0 && position < rows.size() && rows.get(position).isHeader;
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public void clearSelection() {
        selectedUris.clear();
        selectionMode = false;
        notifyDataSetChanged();
        listener.onSelectionChanged(0);
    }

    public void selectAll() {
        selectionMode = true;
        selectedUris.clear();
        for (MediaItem item : flatMedia) {
            selectedUris.add(item.getUriString());
        }
        notifyDataSetChanged();
        listener.onSelectionChanged(selectedUris.size());
    }

    public List<MediaItem> getSelectedItems() {
        List<MediaItem> result = new ArrayList<>();
        for (MediaItem item : flatMedia) {
            if (selectedUris.contains(item.getUriString())) {
                result.add(item);
            }
        }
        return result;
    }

    private void toggleSelection(MediaItem item) {
        String key = item.getUriString();
        if (selectedUris.contains(key)) {
            selectedUris.remove(key);
        } else {
            selectedUris.add(key);
        }
        selectionMode = !selectedUris.isEmpty();
        notifyDataSetChanged();
        listener.onSelectionChanged(selectedUris.size());
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).isHeader ? TYPE_HEADER : TYPE_MEDIA;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            View v = inflater.inflate(R.layout.item_date_header, parent, false);
            return new HeaderHolder(v);
        }
        View v = inflater.inflate(R.layout.item_media, parent, false);
        return new MediaHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).title.setText(row.headerTitle);
        } else if (holder instanceof MediaHolder) {
            MediaHolder mh = (MediaHolder) holder;
            MediaItem item = row.item;
            ImageLoader.get().loadThumbnail(mh.itemView.getContext(), item, mh.thumb, thumbSizePx);

            if (item.isVideo) {
                mh.videoBadge.setVisibility(View.VISIBLE);
                mh.videoDuration.setText(MediaRepository.formatDuration(item.durationMs));
            } else {
                mh.videoBadge.setVisibility(View.GONE);
            }

            mh.favBadge.setVisibility(favoriteUris.contains(item.getUriString()) ? View.VISIBLE : View.GONE);

            boolean selected = selectedUris.contains(item.getUriString());
            mh.selOverlay.setVisibility(selected ? View.VISIBLE : View.GONE);
            mh.selCheck.setVisibility(selected ? View.VISIBLE : View.GONE);

            mh.itemView.setOnClickListener(v -> {
                if (selectionMode) {
                    toggleSelection(item);
                } else {
                    listener.onMediaClick(item, row.mediaIndex);
                }
            });

            mh.itemView.setOnLongClickListener(v -> {
                toggleSelection(item);
                return true;
            });
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView title;

        HeaderHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.dateHeaderTitle);
        }
    }

    static class MediaHolder extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final View videoBadge;
        final TextView videoDuration;
        final ImageView favBadge;
        final View selOverlay;
        final ImageView selCheck;

        MediaHolder(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.thumbImage);
            videoBadge = itemView.findViewById(R.id.videoBadge);
            videoDuration = itemView.findViewById(R.id.videoDuration);
            favBadge = itemView.findViewById(R.id.favBadge);
            selOverlay = itemView.findViewById(R.id.selectionOverlay);
            selCheck = itemView.findViewById(R.id.selectionCheck);
        }
    }
}
