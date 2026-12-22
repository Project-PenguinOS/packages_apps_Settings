/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.format.DateFormat;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settings.fuelgauge.batteryusage.RefreshedBatteryHistory;
import com.android.settingslib.widget.GroupSectionDividerMixin;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.time.Duration;
import java.util.Calendar;
import java.util.Locale;

public class RefreshedBatteryPreference extends Preference implements GroupSectionDividerMixin {

    public static final String KEY = "refreshed_battery";

    private static final String ADAPTIVE_KEY = "adaptive_battery_management_enabled";
    private static final int LONG_TIMEOUT_MS = 120_000;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private boolean mListening;
    private RefreshedBatteryHistory.Result mHistory;
    private boolean mLoading;
    private Preference mUsageLink;
    private Preference mChargingLink;

    public void setLinks(Preference usage, Preference charging) {
        mUsageLink = usage;
        mChargingLink = charging;
        notifyChanged();
    }

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            notifyChanged();
        }
    };

    public RefreshedBatteryPreference(Context context) {
        super(context);
        setKey(KEY);
        setOrder(-1000);
        setLayoutResource(R.layout.refreshed_battery);
        setSelectable(false);
        setPersistent(false);
    }

    @Override
    public void onAttached() {
        super.onAttached();
        if (!mListening) {
            final IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            getContext().registerReceiver(mReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            mListening = true;
        }
        loadHistory();
    }

    @Override
    public void onDetached() {
        if (mListening) {
            getContext().unregisterReceiver(mReceiver);
            mListening = false;
        }
        super.onDetached();
    }

    private void loadHistory() {
        if (mLoading) return;
        mLoading = true;
        final Context c = getContext().getApplicationContext();
        new Thread(() -> {
            RefreshedBatteryHistory.Result result = null;
            try {
                result = RefreshedBatteryHistory.load(c);
            } catch (Exception ignored) {
            }
            final RefreshedBatteryHistory.Result loaded = result;
            mHandler.post(() -> {
                mHistory = loaded;
                mLoading = false;
                notifyChanged();
            });
        }, "RefreshedBatteryHistory").start();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.itemView.setClickable(false);
        final Context c = getContext();
        final Intent battery = c.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED), Context.RECEIVER_NOT_EXPORTED);
        final BatteryManager bm = c.getSystemService(BatteryManager.class);
        final PowerManager pm = c.getSystemService(PowerManager.class);

        int level = bm != null ? bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) : -1;
        if (level < 0 && battery != null) {
            final int raw = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
            final int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            level = scale > 0 ? raw * 100 / scale : 0;
        }
        final int status = battery != null
                ? battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1) : -1;
        ((TextView) holder.findViewById(R.id.refreshed_batt_pct)).setText(percent(level, 0.5f));
        ((TextView) holder.findViewById(R.id.refreshed_batt_status)).setText(statusText(c, bm, pm,
                status == BatteryManager.BATTERY_STATUS_CHARGING,
                status == BatteryManager.BATTERY_STATUS_FULL));
        setWeight(holder.findViewById(R.id.refreshed_batt_bar_fill), level);
        setWeight(holder.findViewById(R.id.refreshed_batt_bar_rest), 100 - level);
        holder.findViewById(R.id.refreshed_batt_bar).setClipToOutline(true);

        holder.findViewById(R.id.refreshed_batt_viewall_row).setOnClickListener(v -> {
            if (mUsageLink != null) mUsageLink.performClick();
        });
        holder.findViewById(R.id.refreshed_batt_viewall_row).setVisibility(
                mUsageLink != null ? View.VISIBLE : View.GONE);
        holder.findViewById(R.id.refreshed_batt_charging_group).setVisibility(
                mChargingLink != null ? View.VISIBLE : View.GONE);
        holder.findViewById(R.id.refreshed_batt_charging_row).setOnClickListener(v -> {
            if (mChargingLink != null) mChargingLink.performClick();
        });
        bindTip(holder);
        bindDaily(holder);
        bindApps(holder);

        bindSwitch(holder, R.id.refreshed_batt_saver_row, R.id.refreshed_batt_saver_switch,
                pm != null && pm.isPowerSaveMode(),
                on -> {
                    if (pm != null) pm.setPowerSaveModeEnabled(on);
                },
                new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        bindSwitch(holder, R.id.refreshed_batt_adaptive_row, R.id.refreshed_batt_adaptive_switch,
                Settings.Global.getInt(c.getContentResolver(), ADAPTIVE_KEY, 1) == 1,
                on -> Settings.Global.putInt(c.getContentResolver(), ADAPTIVE_KEY, on ? 1 : 0),
                subSettings(c, "com.android.settings.fuelgauge.SmartBatterySettings"));

        final int condition = battery != null
                ? battery.getIntExtra(BatteryManager.EXTRA_HEALTH, 0) : 0;
        setValue(holder, R.id.refreshed_batt_condition_row, R.id.refreshed_batt_condition, true,
                c.getString(conditionText(condition)));
        int health = -1;
        try {
            if (bm != null) {
                health = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATE_OF_HEALTH);
            }
        } catch (Exception ignored) {
        }
        setValue(holder, R.id.refreshed_batt_health_group, R.id.refreshed_batt_health,
                health > 0 && health <= 100, health + "%");
        final int cycles = battery != null
                ? battery.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) : -1;
        setValue(holder, R.id.refreshed_batt_cycles_group, R.id.refreshed_batt_cycles, cycles >= 0,
                String.valueOf(cycles));
        final int temp = battery != null
                ? battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE)
                : Integer.MIN_VALUE;
        setValue(holder, R.id.refreshed_batt_temp_row, R.id.refreshed_batt_temp,
                temp != Integer.MIN_VALUE, c.getString(R.string.refreshed_batt_temp_value,
                        temp / 10f));
    }

    private void bindTip(PreferenceViewHolder holder) {
        final Context c = getContext();
        final int timeout = Settings.System.getInt(c.getContentResolver(),
                Settings.System.SCREEN_OFF_TIMEOUT, 30_000);
        final boolean show = timeout >= LONG_TIMEOUT_MS || timeout <= 0
                || timeout == Integer.MAX_VALUE;
        holder.findViewById(R.id.refreshed_batt_tip).setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        final String value = timeout <= 0 || timeout == Integer.MAX_VALUE
                ? c.getString(R.string.refreshed_batt_never)
                : c.getString(R.string.refreshed_batt_minutes, timeout / 60_000);
        ((TextView) holder.findViewById(R.id.refreshed_batt_tip_value)).setText(value + "  \u203a");
        holder.findViewById(R.id.refreshed_batt_tip_row).setOnClickListener(v -> open(v,
                subSettings(c, "com.android.settings.display.ScreenTimeoutSettings")));
    }

    private void bindDaily(PreferenceViewHolder holder) {
        final Context c = getContext();
        final RefreshedBatteryHistory.Result h = mHistory;
        final TextView insight = (TextView) holder.findViewById(R.id.refreshed_batt_insight);
        final View compare = holder.findViewById(R.id.refreshed_batt_compare);
        final LinearLayout chart = (LinearLayout) holder.findViewById(R.id.refreshed_batt_chart);
        final LinearLayout days = (LinearLayout) holder.findViewById(R.id.refreshed_batt_days);
        final View avgLine = holder.findViewById(R.id.refreshed_batt_avg_line);
        final String now = DateFormat.getTimeFormat(c).format(Calendar.getInstance().getTime());

        if (h == null || h.averageByNow < 0) {
            insight.setText(R.string.refreshed_batt_insight_none);
        } else if (h.todayByNow > h.averageByNow + 5) {
            insight.setText(c.getString(R.string.refreshed_batt_insight_more, now));
        } else if (h.todayByNow < h.averageByNow - 5) {
            insight.setText(c.getString(R.string.refreshed_batt_insight_less, now));
        } else {
            insight.setText(c.getString(R.string.refreshed_batt_insight_same, now));
        }
        final boolean hasCompare = h != null && h.averageByNow >= 0;
        compare.setVisibility(hasCompare ? View.VISIBLE : View.GONE);
        if (hasCompare) {
            ((TextView) holder.findViewById(R.id.refreshed_batt_average))
                    .setText(percent(h.averageByNow, 0.6f));
            ((TextView) holder.findViewById(R.id.refreshed_batt_today))
                    .setText(percent(h.todayByNow, 0.6f));
        }

        chart.removeAllViews();
        days.removeAllViews();
        final float density = c.getResources().getDisplayMetrics().density;
        final int chartHeight = Math.round(120 * density);
        int max = 1;
        if (h != null) {
            for (int used : h.dailyUsed) max = Math.max(max, used);
            max = Math.max(max, h.averageByNow);
        }
        final int barColor = c.getColor(R.color.refreshed_switch_off_track);
        final int todayColor = c.getColor(R.color.refreshed_accent);
        final int gap = Math.round(10 * density);
        for (int i = 0; i < RefreshedBatteryHistory.DAYS; i++) {
            final boolean today = i == RefreshedBatteryHistory.DAYS - 1;
            final int used = h != null ? h.dailyUsed[i] : 0;
            final View bar = new View(c);
            bar.setBackgroundResource(R.drawable.refreshed_bar);
            bar.setBackgroundTintList(ColorStateList.valueOf(today ? todayColor : barColor));
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    Math.max(Math.round(6 * density), chartHeight * used / max), 1);
            lp.setMarginStart(i == 0 ? 0 : gap);
            chart.addView(bar, lp);

            final TextView day = new TextView(c);
            final Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(h != null ? h.dayStarts[i]
                    : System.currentTimeMillis()
                            - (long) (RefreshedBatteryHistory.DAYS - 1 - i) * 86_400_000L);
            day.setText(cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.NARROW_FORMAT,
                    Locale.getDefault()));
            day.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            day.setTextSize(13);
            day.setTextColor(today ? todayColor : c.getColor(R.color.refreshed_chip_off_fg));
            final LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            dlp.setMarginStart(i == 0 ? 0 : gap);
            days.addView(day, dlp);
        }
        if (hasCompare) {
            avgLine.setVisibility(View.VISIBLE);
            final android.widget.FrameLayout.LayoutParams alp =
                    (android.widget.FrameLayout.LayoutParams) avgLine.getLayoutParams();
            alp.bottomMargin = chartHeight * h.averageByNow / max;
            avgLine.setLayoutParams(alp);
        } else {
            avgLine.setVisibility(View.GONE);
        }
    }

    private void bindApps(PreferenceViewHolder holder) {
        final Context c = getContext();
        final LinearLayout list = (LinearLayout) holder.findViewById(R.id.refreshed_batt_apps);
        final View label = holder.findViewById(R.id.refreshed_batt_apps_label);
        list.removeAllViews();
        final boolean show = mHistory != null && !mHistory.apps.isEmpty();
        list.setVisibility(show ? View.VISIBLE : View.GONE);
        label.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        final PackageManager pm = c.getPackageManager();
        final LayoutInflater inflater = LayoutInflater.from(c);
        for (RefreshedBatteryHistory.App app : mHistory.apps) {
            final View row = inflater.inflate(R.layout.refreshed_battery_app, list, false);
            CharSequence name = app.label;
            try {
                ((ImageView) row.findViewById(R.id.refreshed_app_icon))
                        .setImageDrawable(pm.getApplicationIcon(app.packageName));
                name = pm.getApplicationLabel(pm.getApplicationInfo(app.packageName, 0));
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            ((TextView) row.findViewById(R.id.refreshed_app_name))
                    .setText(name != null ? name : app.packageName);
            ((TextView) row.findViewById(R.id.refreshed_app_pct))
                    .setText(Math.max(1, Math.round(app.percent)) + "%");
            row.setOnClickListener(v -> open(v,
                    new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", app.packageName, null))));
            list.addView(row);
        }
    }

    private interface Toggle {
        void set(boolean on);
    }

    private void bindSwitch(PreferenceViewHolder holder, int rowId, int switchId, boolean on,
            Toggle toggle, Intent open) {
        final MaterialSwitch sw = (MaterialSwitch) holder.findViewById(switchId);
        sw.setOnCheckedChangeListener(null);
        sw.setChecked(on);
        RefreshedStyle.tintSwitchView(sw);
        sw.setOnCheckedChangeListener((b, checked) -> {
            toggle.set(checked);
            notifyChanged();
        });
        holder.findViewById(rowId).setOnClickListener(v -> open(v, open));
    }

    private static void open(View from, Intent intent) {
        try {
            from.getContext().startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private static Intent subSettings(Context c, String fragment) {
        return new Intent().setClassName(c.getPackageName(), "com.android.settings.SubSettings")
                .putExtra(":settings:show_fragment", fragment);
    }

    private static CharSequence percent(int value, float signScale) {
        final SpannableString s = new SpannableString(value + "%");
        s.setSpan(new RelativeSizeSpan(signScale), s.length() - 1, s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    private static void setWeight(View v, int weight) {
        final LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.weight = Math.max(0, weight);
        v.setLayoutParams(lp);
    }

    private static void setValue(PreferenceViewHolder holder, int rowId, int valueId,
            boolean show, String text) {
        holder.findViewById(rowId).setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) ((TextView) holder.findViewById(valueId)).setText(text);
    }

    private static int conditionText(int health) {
        switch (health) {
            case BatteryManager.BATTERY_HEALTH_GOOD:
                return R.string.refreshed_batt_good;
            case BatteryManager.BATTERY_HEALTH_OVERHEAT:
                return R.string.refreshed_batt_overheat;
            case BatteryManager.BATTERY_HEALTH_COLD:
                return R.string.refreshed_batt_cold;
            case BatteryManager.BATTERY_HEALTH_DEAD:
                return R.string.refreshed_batt_dead;
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:
                return R.string.refreshed_batt_over_voltage;
            default:
                return R.string.refreshed_batt_unknown_health;
        }
    }

    private static String statusText(Context c, BatteryManager bm, PowerManager pm,
            boolean charging, boolean full) {
        if (full) return c.getString(R.string.refreshed_batt_full);
        if (charging) {
            final long ms = bm != null ? bm.computeChargeTimeRemaining() : -1;
            return ms > 0
                    ? c.getString(R.string.refreshed_batt_charging_full_in, duration(c, ms))
                    : c.getString(R.string.refreshed_batt_charging);
        }
        Duration left = null;
        try {
            if (pm != null) left = pm.getBatteryDischargePrediction();
        } catch (Exception ignored) {
        }
        return left != null && left.toMillis() > 0
                ? c.getString(R.string.refreshed_batt_left, duration(c, left.toMillis()))
                : c.getString(R.string.refreshed_batt_unknown);
    }

    private static String duration(Context c, long ms) {
        final long minutes = ms / 60000;
        final long days = minutes / 1440;
        final long hours = (minutes % 1440) / 60;
        if (days > 0) return c.getString(R.string.refreshed_batt_days_hours, days, hours);
        if (hours > 0) {
            return c.getString(R.string.refreshed_batt_hours_minutes, hours, minutes % 60);
        }
        return c.getString(R.string.refreshed_batt_minutes, Math.max(1, minutes));
    }
}
