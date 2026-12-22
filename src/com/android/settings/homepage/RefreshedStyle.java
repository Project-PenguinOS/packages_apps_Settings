/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;

import com.android.settingslib.graph.SignalDrawable;
import com.android.settingslib.safetycenter.SafetySourcePreference;
import com.android.settingslib.widget.MainSwitchBar;

import com.google.android.material.materialswitch.MaterialSwitch;

public final class RefreshedStyle {

    public static final String KEY = "afl_dashboard_style";
    public static final int CLASSIC = 0;
    public static final int LIST = 1;
    public static final int REFRESHED = 2;

    private RefreshedStyle() {}

    public static int get(Context context) {
        return Settings.System.getInt(context.getContentResolver(), KEY, CLASSIC);
    }

    public static boolean isOn(Context context) {
        return get(context) == REFRESHED;
    }

    public static void applyTheme(Activity activity) {
        if (isOn(activity)) {
            activity.getTheme().applyStyle(R.style.Refreshed_Overlay, true);
        }
    }

    @DrawableRes
    public static int map(@DrawableRes int settingsLibRes) {
        if (settingsLibRes == com.android.settingslib.widget.theme.R.drawable.settingslib_round_background_top) {
            return R.drawable.refreshed_round_top;
        } else if (settingsLibRes == com.android.settingslib.widget.theme.R.drawable.settingslib_round_background_center) {
            return R.drawable.refreshed_round_center;
        } else if (settingsLibRes == com.android.settingslib.widget.theme.R.drawable.settingslib_round_background_bottom) {
            return R.drawable.refreshed_round_bottom;
        } else if (settingsLibRes == com.android.settingslib.widget.theme.R.drawable.settingslib_round_background) {
            return R.drawable.refreshed_round_single;
        }
        return 0;
    }

    public static void restyleRow(PreferenceViewHolder holder, @DrawableRes int settingsLibRes,
            Preference preference) {
        final View v = holder.itemView;
        final Context context = v.getContext();

        if (preference instanceof PreferenceCategory) {
            final View title = holder.findViewById(android.R.id.title);
            if (title instanceof TextView) {
                final TextView t = (TextView) title;
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                t.setTypeface(Typeface.create(t.getTypeface(), Typeface.BOLD));
                t.setTextColor(context.getColor(R.color.refreshed_label));
            }
            return;
        }

        final View mainSwitch = holder.findViewById(
                com.android.settingslib.widget.mainswitch.R.id.settingslib_main_switch_bar);
        if (mainSwitch instanceof MainSwitchBar) {
            tintMainSwitch((MainSwitchBar) mainSwitch);
            return;
        }

        final int res = map(settingsLibRes);
        if (res != 0) {
            fillIcon(holder, preference);
        }
        if (!(preference instanceof SafetySourcePreference) || preference.getIcon() == null) {
            tintIcon(holder, context, /* circle= */ res != 0);
        } else {
            clearIcon(holder);
        }
        tintSwitch(holder, context);
        if (res == 0) {
            return;
        }
        final int start = v.getPaddingStart();
        final int top = v.getPaddingTop();
        final int end = v.getPaddingEnd();
        final int bottom = v.getPaddingBottom();
        v.setBackgroundResource(res);
        v.setPaddingRelative(start, top, end, bottom);
        v.setClipToOutline(true);

        final boolean joined = res == R.drawable.refreshed_round_center
                || res == R.drawable.refreshed_round_bottom;
        setTopGap(v, joined ? context.getResources().getDimensionPixelSize(R.dimen.refreshed_gap)
                : 0);
    }

    private static final java.util.Map<String, Integer> HOME_ICONS = java.util.Map.ofEntries(
            java.util.Map.entry("top_level_connected_devices", R.drawable.refreshed_ic_devices),
            java.util.Map.entry("tether_settings", R.drawable.refreshed_ic_hotspot),
            java.util.Map.entry("internet_settings", R.drawable.refreshed_ic_globe),
            java.util.Map.entry("top_level_communal", R.drawable.refreshed_ic_screen),
            java.util.Map.entry("top_level_apps", R.drawable.refreshed_ic_styles),
            java.util.Map.entry("top_level_notifications", R.drawable.refreshed_ic_bell),
            java.util.Map.entry("top_level_priority_modes", R.drawable.refreshed_ic_dark),
            java.util.Map.entry("top_level_battery", R.drawable.refreshed_ic_battery),
            java.util.Map.entry("top_level_storage", R.drawable.refreshed_ic_storage),
            java.util.Map.entry("top_level_sound", R.drawable.refreshed_ic_sound),
            java.util.Map.entry("top_level_display", R.drawable.refreshed_ic_sun),
            java.util.Map.entry("ftop_level_wallpapers", R.drawable.refreshed_ic_wonderland),
            java.util.Map.entry("top_level_accessibility", R.drawable.refreshed_ic_access),
            java.util.Map.entry("top_level_safety_center", R.drawable.refreshed_ic_shield),
            java.util.Map.entry("top_level_security", R.drawable.refreshed_ic_shield),
            java.util.Map.entry("top_level_privacy", R.drawable.refreshed_ic_eye),
            java.util.Map.entry("top_level_location", R.drawable.refreshed_ic_pin),
            java.util.Map.entry("top_level_emergency", R.drawable.refreshed_ic_sos),
            java.util.Map.entry("top_level_accounts", R.drawable.refreshed_ic_person),
            java.util.Map.entry("top_level_accounts_and_backup", R.drawable.refreshed_ic_cloud),
            java.util.Map.entry("top_level_system", R.drawable.refreshed_ic_sliders),
            java.util.Map.entry("top_level_about_device", R.drawable.refreshed_ic_phone),
            java.util.Map.entry("top_level_support", R.drawable.refreshed_ic_help));

    public static void tintHomeIcon(PreferenceViewHolder holder, Preference preference) {
        final Integer res = preference != null ? HOME_ICONS.get(preference.getKey()) : null;
        final View view = holder.findViewById(android.R.id.icon);
        if (res != null && view instanceof ImageView) {
            final ImageView icon = (ImageView) view;
            icon.setImageResource(res);
            icon.setImageTintList(ColorStateList.valueOf(
                    icon.getContext().getColor(R.color.refreshed_icon)));
            return;
        }
        tintIcon(holder, holder.itemView.getContext(), false);
    }

    private static void clearIcon(PreferenceViewHolder holder) {
        final View view = holder.findViewById(android.R.id.icon);
        if (view instanceof ImageView && view.getTag(R.id.refreshed_icon_size) != null) {
            final int[] orig = (int[]) view.getTag(R.id.refreshed_icon_size);
            final ViewGroup.LayoutParams lp = view.getLayoutParams();
            ((ImageView) view).setImageTintList(null);
            view.setBackground(null);
            view.setPadding(0, 0, 0, 0);
            lp.width = orig[0];
            lp.height = orig[1];
            view.setLayoutParams(lp);
        }
    }

    private static void fillIcon(PreferenceViewHolder holder, Preference preference) {
        final View view = holder.findViewById(android.R.id.icon);
        if (!(view instanceof ImageView) || (view.getVisibility() == View.VISIBLE
                && ((ImageView) view).getDrawable() != null
                && !(((ImageView) view).getDrawable() instanceof ColorDrawable))) {
            return;
        }
        final int icon = view.getVisibility() == View.VISIBLE
                && ((ImageView) view).getDrawable() instanceof ColorDrawable
                ? R.drawable.refreshed_ic_dark : RefreshedPages.iconFor(preference);
        if (icon == 0) {
            return;
        }
        ((ImageView) view).setImageResource(icon);
        view.setVisibility(View.VISIBLE);
        final View frame = holder.findViewById(androidx.preference.R.id.icon_frame);
        if (frame != null) {
            frame.setVisibility(View.VISIBLE);
        }
    }

    private static boolean isPlainLayers(Drawable d) {
        if (!(d instanceof LayerDrawable)) {
            return false;
        }
        final LayerDrawable layers = (LayerDrawable) d;
        for (int i = 0; i < layers.getNumberOfLayers(); i++) {
            if (layers.getDrawable(i) instanceof SignalDrawable) {
                return false;
            }
        }
        return true;
    }

    private static void tintIcon(PreferenceViewHolder holder, Context context, boolean circle) {
        final View view = holder.findViewById(android.R.id.icon);
        if (!(view instanceof ImageView) || "refreshed_tile".equals(view.getTag())) {
            return;
        }
        final ImageView icon = (ImageView) view;
        final Drawable d = icon.getDrawable();
        final boolean symbol = d != null && !(d instanceof BitmapDrawable)
                && !(d instanceof AdaptiveIconDrawable) && !isPlainLayers(d);
        icon.setImageTintList(symbol
                ? ColorStateList.valueOf(context.getColor(R.color.refreshed_icon)) : null);
        if (!circle) {
            return;
        }
        final ViewGroup.LayoutParams lp = icon.getLayoutParams();
        if (icon.getTag(R.id.refreshed_icon_size) == null && lp != null) {
            icon.setTag(R.id.refreshed_icon_size, new int[] {lp.width, lp.height});
        }
        final int[] orig = (int[]) icon.getTag(R.id.refreshed_icon_size);
        if (symbol && lp != null) {
            final int size = context.getResources().getDimensionPixelSize(R.dimen.refreshed_icon_circle_inner);
            final int pad = context.getResources().getDimensionPixelSize(R.dimen.refreshed_icon_pad);
            icon.setBackgroundResource(R.drawable.refreshed_icon_circle);
            icon.setPadding(pad, pad, pad, pad);
            lp.width = size;
            lp.height = size;
            icon.setLayoutParams(lp);
        } else if (orig != null && lp != null) {
            icon.setBackground(null);
            icon.setPadding(0, 0, 0, 0);
            lp.width = orig[0];
            lp.height = orig[1];
            icon.setLayoutParams(lp);
        }
    }

    private static void tintSwitch(PreferenceViewHolder holder, Context context) {
        final View view = holder.findViewById(android.R.id.switch_widget);
        if (!(view instanceof MaterialSwitch)) {
            return;
        }
        tintSwitchView((MaterialSwitch) view);
    }

    public static void tintMainSwitch(MainSwitchBar bar) {
        final Context context = bar.getContext();
        final int[][] states = {{android.R.attr.state_activated}, {}};
        final View frame = bar.findViewById(
                com.android.settingslib.widget.mainswitch.R.id.frame);
        if (frame != null) {
            frame.setBackgroundTintList(new ColorStateList(states, new int[] {
                    context.getColor(R.color.refreshed_tile),
                    context.getColor(R.color.refreshed_card)}));
            frame.setBackgroundTintMode(PorterDuff.Mode.SRC);
        }
        final ColorStateList text = new ColorStateList(states, new int[] {
                context.getColor(R.color.refreshed_on_tile),
                context.getColor(R.color.refreshed_chip_off_fg)});
        for (int id : new int[] {com.android.settingslib.widget.mainswitch.R.id.switch_text,
                com.android.settingslib.widget.mainswitch.R.id.switch_summary}) {
            final View view = bar.findViewById(id);
            if (view instanceof TextView) {
                ((TextView) view).setTextColor(text);
            }
        }
        final View sw = bar.findViewById(android.R.id.switch_widget);
        if (sw instanceof MaterialSwitch) {
            final MaterialSwitch s = (MaterialSwitch) sw;
            tintSwitchView(s);
            final int[][] checked = {{android.R.attr.state_checked}, {}};
            s.setTrackTintList(new ColorStateList(checked, new int[] {
                    context.getColor(R.color.refreshed_on_tile),
                    context.getColor(R.color.refreshed_switch_off_track)}));
            s.setThumbTintList(new ColorStateList(checked, new int[] {
                    context.getColor(R.color.refreshed_tile),
                    context.getColor(R.color.refreshed_thumb_off)}));
            s.setThumbIconTintList(new ColorStateList(checked, new int[] {
                    context.getColor(R.color.refreshed_on_tile),
                    context.getColor(R.color.refreshed_switch_off_track)}));
        }
    }

    public static void tintSwitchView(MaterialSwitch sw) {
        final Context context = sw.getContext();
        final int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setTrackTintList(new ColorStateList(states, new int[] {
                context.getColor(R.color.refreshed_accent),
                context.getColor(R.color.refreshed_switch_off_track)}));
        sw.setThumbTintList(new ColorStateList(states, new int[] {
                context.getColor(R.color.refreshed_thumb_on),
                context.getColor(R.color.refreshed_thumb_off)}));
        sw.setThumbIconTintList(new ColorStateList(states, new int[] {
                context.getColor(R.color.refreshed_accent),
                context.getColor(R.color.refreshed_switch_off_track)}));
        sw.setTrackDecorationTintList(new ColorStateList(states, new int[] {
                context.getColor(R.color.refreshed_accent),
                context.getColor(R.color.refreshed_thumb_off)}));
    }

    private static void setTopGap(View v, int gap) {
        if (v.getLayoutParams() instanceof RecyclerView.LayoutParams) {
            final RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) v.getLayoutParams();
            if (lp.topMargin != gap) {
                lp.topMargin = gap;
                v.setLayoutParams(lp);
            }
        }
    }
}
