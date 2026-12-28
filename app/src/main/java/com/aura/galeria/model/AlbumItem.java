package com.aura.galeria.model;

import java.util.List;

public class AlbumItem {
    public static final String ID_ALL = "__virtual_all__";
    public static final String ID_VIDEOS = "__virtual_videos__";
    public static final String ID_FAVORITES = "__virtual_favorites__";

    public final String id;
    public final String name;
    public final MediaItem cover;
    public final int count;
    public final boolean isVirtual;

    public AlbumItem(String id, String name, MediaItem cover, int count, boolean isVirtual) {
        this.id = id;
        this.name = name;
        this.cover = cover;
        this.count = count;
        this.isVirtual = isVirtual;
    }
}
