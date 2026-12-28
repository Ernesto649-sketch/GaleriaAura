package com.aura.galeria.data;

import com.aura.galeria.model.MediaItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds the active media list for ViewerActivity in memory to avoid Binder size limits.
 */
public class ViewerSession {
    private static List<MediaItem> currentItems = new ArrayList<>();
    private static boolean changed = false;

    public static synchronized void setItems(List<MediaItem> items) {
        currentItems = new ArrayList<>(items);
        changed = false;
    }

    public static synchronized List<MediaItem> getItems() {
        return new ArrayList<>(currentItems);
    }

    public static synchronized void removeByUri(String uriString) {
        currentItems.removeIf(item -> item.getUriString().equals(uriString));
        changed = true;
    }

    public static synchronized void markChanged() {
        changed = true;
    }

    public static synchronized boolean consumeChanged() {
        boolean was = changed;
        changed = false;
        return was;
    }
}
