package com.aura.galeria.model;

import android.net.Uri;

public class MediaItem {
    public final long id;
    public final Uri uri;
    public final String displayName;
    public final String mimeType;
    public final String bucketId;
    public final String bucketName;
    public final String relativePath;
    public final long dateAddedMs;
    public final long dateModifiedMs;
    public final long sizeBytes;
    public final int width;
    public final int height;
    public final long durationMs;
    public final boolean isVideo;

    public MediaItem(
            long id,
            Uri uri,
            String displayName,
            String mimeType,
            String bucketId,
            String bucketName,
            String relativePath,
            long dateAddedMs,
            long dateModifiedMs,
            long sizeBytes,
            int width,
            int height,
            long durationMs,
            boolean isVideo
    ) {
        this.id = id;
        this.uri = uri;
        this.displayName = displayName != null ? displayName : "";
        this.mimeType = mimeType != null ? mimeType : (isVideo ? "video/*" : "image/*");
        this.bucketId = bucketId != null ? bucketId : "unknown";
        this.bucketName = bucketName != null && !bucketName.isEmpty() ? bucketName : "Otros";
        this.relativePath = relativePath != null ? relativePath : "";
        this.dateAddedMs = dateAddedMs;
        this.dateModifiedMs = dateModifiedMs;
        this.sizeBytes = sizeBytes;
        this.width = width;
        this.height = height;
        this.durationMs = durationMs;
        this.isVideo = isVideo;
    }

    public String getUriString() {
        return uri.toString();
    }

    public long getBestDateMs() {
        return dateModifiedMs > 0 ? dateModifiedMs : dateAddedMs;
    }
}
