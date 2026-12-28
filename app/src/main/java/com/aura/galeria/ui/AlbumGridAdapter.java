package com.aura.galeria.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.aura.galeria.R;
import com.aura.galeria.data.ImageLoader;
import com.aura.galeria.model.AlbumItem;

import java.util.ArrayList;
import java.util.List;

public class AlbumGridAdapter extends RecyclerView.Adapter<AlbumGridAdapter.AlbumHolder> {

    public interface Listener {
        void onAlbumClick(AlbumItem album);
    }

    private final List<AlbumItem> albums = new ArrayList<>();
    private final Listener listener;
    private int thumbSizePx = 420;

    public AlbumGridAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setThumbSizePx(int sizePx) {
        this.thumbSizePx = Math.max(240, sizePx);
    }

    public void submitAlbums(List<AlbumItem> list) {
        albums.clear();
        albums.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlbumHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_album, parent, false);
        return new AlbumHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AlbumHolder holder, int position) {
        AlbumItem album = albums.get(position);
        holder.name.setText(album.name);
        holder.count.setText(album.count + (album.count == 1 ? " elemento" : " elementos"));
        if (album.cover != null) {
            ImageLoader.get().loadThumbnail(holder.itemView.getContext(), album.cover, holder.cover, thumbSizePx);
        } else {
            holder.cover.setImageDrawable(null);
        }
        holder.itemView.setOnClickListener(v -> listener.onAlbumClick(album));
    }

    @Override
    public int getItemCount() {
        return albums.size();
    }

    static class AlbumHolder extends RecyclerView.ViewHolder {
        final ImageView cover;
        final TextView name;
        final TextView count;

        AlbumHolder(@NonNull View itemView) {
            super(itemView);
            cover = itemView.findViewById(R.id.albumCover);
            name = itemView.findViewById(R.id.albumName);
            count = itemView.findViewById(R.id.albumItemCount);
        }
    }
}
