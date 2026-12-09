package com.yechen.autoplay;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import java.util.Arrays;
import java.util.List;

public class ProjectionTileService extends TileService {
    private static final List<Class<? extends TileService>> SERVICES = Arrays.asList(
            ProjectionTileService.class, Slot1.class, Slot2.class, Slot3.class,
            Slot4.class, Slot5.class, Slot6.class, Slot7.class);

    static Class<? extends TileService> serviceClass(int slot) {
        if (!TileSlotAllocator.isValid(slot)) throw new IllegalArgumentException("Invalid tile slot");
        return SERVICES.get(slot);
    }

    static int slotForClass(Class<?> service) {
        int slot = SERVICES.indexOf(service);
        if (slot < 0) throw new IllegalArgumentException("Unknown tile service");
        return slot;
    }

    static void setEnabled(android.content.Context context, int slot, boolean enabled) {
        context.getPackageManager().setComponentEnabledSetting(
                new ComponentName(context, serviceClass(slot)),
                enabled ? android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                android.content.pm.PackageManager.DONT_KILL_APP);
    }

    static void refresh(android.content.Context context, int slot) {
        TileService.requestListeningState(context,
                new ComponentName(context, serviceClass(slot)));
    }

    private int slot() { return slotForClass(getClass()); }

    @Override public void onStartListening() {
        super.onStartListening();
        ProjectionTilePreset preset = new ConfigStore(this).getTvTilePreset(slot());
        Tile tile = getQsTile();
        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_projection_tile));
        tile.setLabel(preset == null ? "自定义电视" : preset.name());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.setSubtitle(preset == null ? "点击配置" : "极米 · " + preset.application().label());
        }
        tile.setState(Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        int slot = slot();
        Intent intent = new Intent(this, MainActivity.class)
                .setAction(AutoStartRequest.PROJECTION_ACTION)
                .putExtra(AutoStartRequest.EXTRA_TILE_SLOT, slot)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this, 40 + slot, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            startActivityAndCollapse(pendingIntent);
        } else {
            startActivityAndCollapse(intent);
        }
    }

    @Override public void onTileRemoved() {
        new ConfigStore(this).clearTvTilePreset(slot());
        super.onTileRemoved();
    }

    public static final class Slot1 extends ProjectionTileService {}
    public static final class Slot2 extends ProjectionTileService {}
    public static final class Slot3 extends ProjectionTileService {}
    public static final class Slot4 extends ProjectionTileService {}
    public static final class Slot5 extends ProjectionTileService {}
    public static final class Slot6 extends ProjectionTileService {}
    public static final class Slot7 extends ProjectionTileService {}
}
