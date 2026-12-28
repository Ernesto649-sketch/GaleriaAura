package com.aura.galeria.data;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

public class PermissionHelper {

    public static String[] requiredPermissions() {
        if (Build.VERSION.SDK_INT >= 34) {
            return new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            };
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO
            };
        } else {
            return new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE
            };
        }
    }

    public static boolean hasFullAccess(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return granted(context, Manifest.permission.READ_MEDIA_IMAGES)
                    || granted(context, Manifest.permission.READ_MEDIA_VIDEO);
        }
        return granted(context, Manifest.permission.READ_EXTERNAL_STORAGE);
    }

    public static boolean hasPartialAccessOnly(Context context) {
        if (Build.VERSION.SDK_INT >= 34) {
            return !hasFullAccess(context)
                    && granted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
        }
        return false;
    }

    public static boolean hasAnyMediaAccess(Context context) {
        return hasFullAccess(context) || hasPartialAccessOnly(context);
    }

    private static boolean granted(Context context, String perm) {
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED;
    }
}
