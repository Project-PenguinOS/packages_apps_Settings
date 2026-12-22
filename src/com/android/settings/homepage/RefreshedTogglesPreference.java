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
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class RefreshedTogglesPreference extends Preference {

    public static final String KEY = "refreshed_toggles";


    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private boolean mListening;

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            notifyChanged();
        }
    };

    public RefreshedTogglesPreference(Context context) {
        super(context);
        setKey(KEY);
        setOrder(-300);
        setLayoutResource(R.layout.refreshed_toggles);
        setSelectable(false);
        setPersistent(false);
    }

    public void refresh() {
        notifyChanged();
    }

    @Override
    public void onAttached() {
        super.onAttached();
        if (mListening) return;
        final IntentFilter filter = new IntentFilter();
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED);
        getContext().registerReceiver(mReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        mListening = true;
    }

    @Override
    public void onDetached() {
        if (mListening) {
            getContext().unregisterReceiver(mReceiver);
            mListening = false;
        }
        super.onDetached();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.itemView.setClickable(false);
        final Context c = getContext();

        final WifiManager wifi = c.getSystemService(WifiManager.class);
        final boolean wifiOn = wifi != null && wifi.isWifiEnabled();
        bindChip(holder.findViewById(R.id.refreshed_chip_1), R.drawable.refreshed_ic_wifi,
                R.string.refreshed_chip_wifi, wifiOn, wifiOn ? wifiState(wifi) : null,
                v -> {
                    if (wifi != null) wifi.setWifiEnabled(!wifi.isWifiEnabled());
                    refreshSoon();
                },
                new Intent(Settings.ACTION_WIFI_SETTINGS));

        final BluetoothManager bm = c.getSystemService(BluetoothManager.class);
        final BluetoothAdapter bt = bm != null ? bm.getAdapter() : null;
        final boolean btOn = bt != null && bt.isEnabled();
        bindChip(holder.findViewById(R.id.refreshed_chip_2), R.drawable.refreshed_ic_bluetooth,
                R.string.refreshed_chip_bluetooth, btOn, null,
                v -> {
                    if (bt != null) {
                        if (bt.isEnabled()) bt.disable(); else bt.enable();
                    }
                    refreshSoon();
                },
                new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));

        final UiModeManager ui = c.getSystemService(UiModeManager.class);
        final boolean darkOn = (c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        bindChip(holder.findViewById(R.id.refreshed_chip_3), R.drawable.refreshed_ic_dark,
                R.string.refreshed_chip_dark, darkOn, null,
                v -> {
                    if (ui != null) ui.setNightModeActivated(!darkOn);
                },
                new Intent("android.settings.DARK_THEME_SETTINGS"));

        final NotificationManager nm = c.getSystemService(NotificationManager.class);
        final boolean dndOn = nm != null && nm.getZenMode() != Settings.Global.ZEN_MODE_OFF;
        bindChip(holder.findViewById(R.id.refreshed_chip_4), R.drawable.refreshed_ic_dnd,
                R.string.refreshed_chip_dnd, dndOn, null,
                v -> {
                    if (nm != null) {
                        nm.setZenMode(nm.getZenMode() != Settings.Global.ZEN_MODE_OFF
                                ? Settings.Global.ZEN_MODE_OFF
                                : Settings.Global.ZEN_MODE_IMPORTANT_INTERRUPTIONS,
                                null, "RefreshedToggles");
                    }
                    refreshSoon();
                },
                new Intent("android.settings.ZEN_MODE_SETTINGS"));
    }

    static void bindChip(View chip, int icon, int name, boolean on, String state,
            View.OnClickListener toggle, Intent open) {
        if (chip == null) return;
        final Context c = chip.getContext();
        final int bg = c.getColor(on ? R.color.refreshed_tile : R.color.refreshed_card);
        final int fg = c.getColor(on ? R.color.refreshed_on_tile : R.color.refreshed_chip_off_fg);
        final String stateText = !TextUtils.isEmpty(state) ? state
                : c.getString(on ? R.string.refreshed_chip_on : R.string.refreshed_chip_off);

        chip.setBackgroundTintList(ColorStateList.valueOf(bg));
        final ImageView iv = chip.findViewById(R.id.refreshed_chip_icon);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(fg));
        final TextView nameView = chip.findViewById(R.id.refreshed_chip_name);
        nameView.setText(name);
        nameView.setTextColor(fg);
        final TextView stateView = chip.findViewById(R.id.refreshed_chip_state);
        stateView.setText(stateText);
        stateView.setTextColor(fg);

        chip.setContentDescription(c.getString(name));
        chip.setStateDescription(stateText);
        chip.setOnClickListener(toggle);
        chip.setOnLongClickListener(open == null ? null : v -> {
            try {
                v.getContext().startActivity(open);
            } catch (Exception ignored) {
                return false;
            }
            return true;
        });
    }

    private static String wifiState(WifiManager wifi) {
        final WifiInfo info = wifi.getConnectionInfo();
        if (info == null) return null;
        String ssid = info.getSSID();
        if (ssid == null || WifiManager.UNKNOWN_SSID.equals(ssid)) return null;
        if (ssid.length() > 1 && ssid.startsWith("\"") && ssid.endsWith("\"")) {
            ssid = ssid.substring(1, ssid.length() - 1);
        }
        return ssid;
    }

    private void refreshSoon() {
        notifyChanged();
        mHandler.postDelayed(this::notifyChanged, 700);
        mHandler.postDelayed(this::notifyChanged, 2000);
    }
}
