/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.app.NotificationManager;
import android.app.UiModeManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.database.ContentObserver;
import android.hardware.display.ColorDisplayManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.TetheringManager;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.widget.GroupSectionDividerMixin;

import java.util.Arrays;

/** A block of quick tiles shown at the top of a settings page. */
public class RefreshedTilesPreference extends Preference implements GroupSectionDividerMixin {

    public static final String KEY = "refreshed_tiles";

    private static final int WIFI = 1;
    private static final int MOBILE_DATA = 2;
    private static final int AIRPLANE = 3;
    private static final int HOTSPOT = 4;
    private static final int BLUETOOTH = 5;
    private static final int NFC = 6;
    private static final int DARK = 7;
    private static final int NIGHT_LIGHT = 8;
    private static final int ROTATE = 9;
    private static final int EXTRA_DIM = 10;
    private static final int RING = 11;
    private static final int VIBRATE = 12;
    private static final int SILENT = 13;
    private static final int DND = 14;
    private static final int BADGES = 15;
    private static final int BUBBLES = 16;
    private static final int HISTORY = 17;
    private static final int INVERSION = 18;
    private static final int CAPTIONS = 19;
    private static final int REDUCE_MOTION = 20;

    private static final int[] CHIPS = {R.id.refreshed_chip_1, R.id.refreshed_chip_2,
            R.id.refreshed_chip_3, R.id.refreshed_chip_4};
    private static final String[] ANIMATION_SCALES = {Settings.Global.WINDOW_ANIMATION_SCALE,
            Settings.Global.TRANSITION_ANIMATION_SCALE, Settings.Global.ANIMATOR_DURATION_SCALE};

    private final int[] mTiles;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private boolean mListening;

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            notifyChanged();
        }
    };

    private final ContentObserver mObserver = new ContentObserver(mHandler) {
        @Override
        public void onChange(boolean selfChange) {
            notifyChanged();
        }
    };

    @Nullable
    public static int[] tilesFor(Context context, @Nullable String screenKey) {
        if (screenKey == null) {
            return null;
        }
        final int[] tiles = switch (screenKey) {
            case "network_provider_and_internet_screen" ->
                    new int[] {WIFI, MOBILE_DATA, AIRPLANE, HOTSPOT};
            case "connected_devices_screen", "top_level_connected_devices" ->
                    new int[] {BLUETOOTH, NFC};
            case "display_settings_screen" ->
                    new int[] {DARK, NIGHT_LIGHT, ROTATE, EXTRA_DIM};
            case "sound_settings", "sound_screen" ->
                    new int[] {RING, VIBRATE, SILENT, DND};
            case "configure_notification_settings" ->
                    new int[] {DND, HISTORY, BADGES, BUBBLES};
            case "accessibility_settings_screen", "top_level_accessibility" ->
                    new int[] {INVERSION, CAPTIONS, EXTRA_DIM, REDUCE_MOTION};
            default -> null;
        };
        return tiles == null ? null
                : Arrays.stream(tiles).filter(tile -> isAvailable(context, tile)).toArray();
    }

    private static boolean isAvailable(Context c, int tile) {
        return switch (tile) {
            case NFC -> NfcAdapter.getDefaultAdapter(c) != null;
            case NIGHT_LIGHT -> ColorDisplayManager.isNightDisplayAvailable(c);
            case EXTRA_DIM -> ColorDisplayManager.isReduceBrightColorsAvailable(c);
            default -> true;
        };
    }

    public RefreshedTilesPreference(Context context, int[] tiles) {
        super(context);
        mTiles = tiles;
        setKey(KEY);
        setLayoutResource(R.layout.refreshed_toggles);
        setSelectable(false);
        setPersistent(false);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        if (mListening) return;
        final IntentFilter filter = new IntentFilter();
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.WIFI_AP_STATE_CHANGED_ACTION);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED);
        filter.addAction(AudioManager.INTERNAL_RINGER_MODE_CHANGED_ACTION);
        filter.addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED);
        getContext().registerReceiver(mReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        final ContentResolver resolver = getContext().getContentResolver();
        resolver.registerContentObserver(Settings.Secure.CONTENT_URI, true, mObserver);
        resolver.registerContentObserver(Settings.Global.CONTENT_URI, true, mObserver);
        resolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false,
                mObserver);
        mListening = true;
    }

    @Override
    public void onDetached() {
        if (mListening) {
            getContext().unregisterReceiver(mReceiver);
            getContext().getContentResolver().unregisterContentObserver(mObserver);
            mHandler.removeCallbacksAndMessages(null);
            mListening = false;
        }
        super.onDetached();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.itemView.setClickable(false);
        if (holder.itemView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams lp) {
            lp.setMarginStart(0);
            lp.setMarginEnd(0);
            lp.bottomMargin = getContext().getResources().getDimensionPixelSize(
                    R.dimen.refreshed_tiles_bottom);
            holder.itemView.setLayoutParams(lp);
        }
        for (int i = 0; i < CHIPS.length; i++) {
            final View chip = holder.findViewById(CHIPS[i]);
            if (i >= mTiles.length) {
                chip.setVisibility(View.INVISIBLE);
                if (i % 2 == 0) {
                    ((View) chip.getParent()).setVisibility(View.GONE);
                }
                continue;
            }
            bindTile(chip, mTiles[i]);
        }
    }

    private void bindTile(View chip, int tile) {
        final Context c = getContext();
        switch (tile) {
            case WIFI -> {
                final WifiManager wifi = c.getSystemService(WifiManager.class);
                final boolean on = wifi.isWifiEnabled();
                bind(chip, R.drawable.refreshed_ic_wifi, R.string.refreshed_chip_wifi, on,
                        () -> wifi.setWifiEnabled(!on), Settings.ACTION_WIFI_SETTINGS);
            }
            case MOBILE_DATA -> {
                final TelephonyManager tm = c.getSystemService(TelephonyManager.class)
                        .createForSubscriptionId(
                                SubscriptionManager.getDefaultDataSubscriptionId());
                final boolean on = tm.isDataEnabled();
                bind(chip, R.drawable.ic_network_cell, R.string.refreshed_tile_mobile_data, on,
                        () -> tm.setDataEnabled(!on), Settings.ACTION_DATA_USAGE_SETTINGS);
            }
            case AIRPLANE -> {
                final boolean on = global(Settings.Global.AIRPLANE_MODE_ON);
                bind(chip, R.drawable.ic_airplanemode_active, R.string.refreshed_tile_airplane, on,
                        () -> c.getSystemService(ConnectivityManager.class)
                                .setAirplaneMode(!on), null);
            }
            case HOTSPOT -> {
                final boolean on = c.getSystemService(WifiManager.class).isWifiApEnabled();
                bind(chip, R.drawable.refreshed_ic_hotspot, R.string.refreshed_tile_hotspot, on,
                        () -> setHotspot(!on), Settings.ACTION_TETHER_SETTINGS);
            }
            case BLUETOOTH -> {
                final BluetoothManager bm = c.getSystemService(BluetoothManager.class);
                final BluetoothAdapter bt = bm != null ? bm.getAdapter() : null;
                final boolean on = bt != null && bt.isEnabled();
                bind(chip, R.drawable.refreshed_ic_bluetooth, R.string.refreshed_chip_bluetooth,
                        on, () -> {
                            if (bt == null) return;
                            if (on) bt.disable(); else bt.enable();
                        }, null);
            }
            case NFC -> {
                final NfcAdapter nfc = NfcAdapter.getDefaultAdapter(c);
                final boolean on = nfc != null && nfc.isEnabled();
                bind(chip, R.drawable.ic_nfc, R.string.refreshed_tile_nfc, on, () -> {
                    if (nfc == null) return;
                    if (on) nfc.disable(); else nfc.enable();
                }, Settings.ACTION_NFC_SETTINGS);
            }
            case DARK -> {
                final boolean on = (c.getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                bind(chip, R.drawable.refreshed_ic_dark, R.string.refreshed_chip_dark, on,
                        () -> c.getSystemService(UiModeManager.class).setNightModeActivated(!on),
                        Settings.ACTION_DARK_THEME_SETTINGS);
            }
            case NIGHT_LIGHT -> {
                final ColorDisplayManager cdm = c.getSystemService(ColorDisplayManager.class);
                final boolean on = cdm.isNightDisplayActivated();
                bind(chip, R.drawable.ic_settings_night_display,
                        R.string.refreshed_tile_night_light, on,
                        () -> cdm.setNightDisplayActivated(!on),
                        Settings.ACTION_NIGHT_DISPLAY_SETTINGS);
            }
            case ROTATE -> {
                final boolean on = Settings.System.getInt(c.getContentResolver(),
                        Settings.System.ACCELEROMETER_ROTATION, 0) != 0;
                bind(chip, R.drawable.refreshed_ic_rotate, R.string.refreshed_tile_rotate, on,
                        () -> Settings.System.putInt(c.getContentResolver(),
                                Settings.System.ACCELEROMETER_ROTATION, on ? 0 : 1),
                        Settings.ACTION_AUTO_ROTATE_SETTINGS);
            }
            case EXTRA_DIM -> {
                final ColorDisplayManager cdm = c.getSystemService(ColorDisplayManager.class);
                final boolean on = cdm.isReduceBrightColorsActivated();
                bind(chip, R.drawable.refreshed_ic_dim, R.string.refreshed_tile_extra_dim,
                        on, () -> cdm.setReduceBrightColorsActivated(!on),
                        Settings.ACTION_REDUCE_BRIGHT_COLORS_SETTINGS);
            }
            case RING -> bindRinger(chip, R.drawable.ic_volume_up_24dp,
                    R.string.refreshed_tile_ring, AudioManager.RINGER_MODE_NORMAL);
            case VIBRATE -> bindRinger(chip, R.drawable.refreshed_ic_vibrate,
                    R.string.refreshed_tile_vibrate, AudioManager.RINGER_MODE_VIBRATE);
            case SILENT -> bindRinger(chip, R.drawable.ic_ring_volume_off,
                    R.string.refreshed_tile_silent, AudioManager.RINGER_MODE_SILENT);
            case DND -> {
                final NotificationManager nm = c.getSystemService(NotificationManager.class);
                final boolean on = nm.getZenMode() != Settings.Global.ZEN_MODE_OFF;
                bind(chip, R.drawable.refreshed_ic_dnd, R.string.refreshed_chip_dnd, on,
                        () -> nm.setZenMode(on ? Settings.Global.ZEN_MODE_OFF
                                : Settings.Global.ZEN_MODE_IMPORTANT_INTERRUPTIONS,
                                null, "RefreshedTiles"),
                        Settings.ACTION_ZEN_MODE_SETTINGS);
            }
            case BADGES -> bindSecure(chip, R.drawable.refreshed_ic_bell,
                    R.string.refreshed_tile_badges, Settings.Secure.NOTIFICATION_BADGING, true,
                    null);
            case BUBBLES -> bindSecure(chip, R.drawable.ic_create_bubble,
                    R.string.refreshed_tile_bubbles, Settings.Secure.NOTIFICATION_BUBBLES, true,
                    "android.settings.NOTIFICATION_BUBBLE_SETTINGS");
            case HISTORY -> bindSecure(chip, R.drawable.ic_history,
                    R.string.refreshed_tile_history, Settings.Secure.NOTIFICATION_HISTORY_ENABLED,
                    false, Settings.ACTION_NOTIFICATION_HISTORY);
            case INVERSION -> bindSecure(chip, R.drawable.refreshed_ic_invert,
                    R.string.refreshed_tile_inversion,
                    Settings.Secure.ACCESSIBILITY_DISPLAY_INVERSION_ENABLED, false,
                    Settings.ACTION_COLOR_INVERSION_SETTINGS);
            case CAPTIONS -> bindSecure(chip, R.drawable.refreshed_ic_captions,
                    R.string.refreshed_tile_captions,
                    Settings.Secure.ACCESSIBILITY_CAPTIONING_ENABLED, false,
                    Settings.ACTION_CAPTIONING_SETTINGS);
            case REDUCE_MOTION -> {
                final ContentResolver resolver = c.getContentResolver();
                final boolean on = Arrays.stream(ANIMATION_SCALES).allMatch(
                        scale -> Settings.Global.getFloat(resolver, scale, 1f) == 0f);
                bind(chip, R.drawable.refreshed_ic_motion,
                        R.string.refreshed_tile_reduce_motion, on, () -> {
                            for (String scale : ANIMATION_SCALES) {
                                Settings.Global.putFloat(resolver, scale, on ? 1f : 0f);
                            }
                        }, null);
            }
            default -> chip.setVisibility(View.INVISIBLE);
        }
    }

    private void bindRinger(View chip, int icon, int name, int mode) {
        final AudioManager audio = getContext().getSystemService(AudioManager.class);
        bind(chip, icon, name, audio.getRingerModeInternal() == mode,
                () -> audio.setRingerModeInternal(mode), null);
    }

    private void bindSecure(View chip, int icon, int name, String key, boolean def, String open) {
        final ContentResolver resolver = getContext().getContentResolver();
        final boolean on = Settings.Secure.getInt(resolver, key, def ? 1 : 0) != 0;
        bind(chip, icon, name, on, () -> Settings.Secure.putInt(resolver, key, on ? 0 : 1), open);
    }

    private void bind(View chip, int icon, int name, boolean on, Runnable toggle,
            @Nullable String openAction) {
        chip.setVisibility(View.VISIBLE);
        RefreshedTogglesPreference.bindChip(chip, icon, name, on, null, v -> {
            toggle.run();
            refreshSoon();
        }, openAction != null ? new Intent(openAction) : null);
    }

    private boolean global(String key) {
        return Settings.Global.getInt(getContext().getContentResolver(), key, 0) != 0;
    }

    private void setHotspot(boolean on) {
        final TetheringManager tm = getContext().getSystemService(TetheringManager.class);
        if (tm == null) return;
        if (on) {
            tm.startTethering(TetheringManager.TETHERING_WIFI, getContext().getMainExecutor(),
                    new TetheringManager.StartTetheringCallback() {});
        } else {
            tm.stopTethering(TetheringManager.TETHERING_WIFI);
        }
    }

    private void refreshSoon() {
        mHandler.postDelayed(this::notifyChanged, 300);
        mHandler.postDelayed(this::notifyChanged, 1500);
    }
}
