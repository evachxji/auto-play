package com.yechen.autoplay;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.util.Log;

public final class AccessibilitySettings {
    private AccessibilitySettings() {}

    public static boolean ensureEnabled(Context context) {
        if (QQMusicAccessibilityService.isEnabled(context)) return true;
        boolean granted = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
        Log.i("AutoPlay", "accessibility restore permission=" + granted);
        if (!granted) return false;
        ComponentName component = new ComponentName(context, QQMusicAccessibilityService.class);
        String enabled = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        String updated = AccessibilityServiceList.withComponent(enabled, component.flattenToShortString());
        try {
            boolean accessibilityWritten = Settings.Secure.putInt(
                    context.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
            boolean servicesWritten = Settings.Secure.putString(context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updated);
            Log.i("AutoPlay", "accessibility restore enabled=" + accessibilityWritten
                    + ", services=" + servicesWritten + ", value=" + updated);
            return accessibilityWritten && servicesWritten;
        } catch (SecurityException e) {
            return false;
        }
    }
}
