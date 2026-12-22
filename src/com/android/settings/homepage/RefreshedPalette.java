/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.util.SparseIntArray;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;
import com.android.settingslib.widget.MainSwitchBar;

/** Swaps the system palette for the Refreshed one in every Settings activity. */
public final class RefreshedPalette implements Application.ActivityLifecycleCallbacks {

    private static final int[] NEUTRAL = {
            0xFFFFFFFF, 0xFFF9FAFB, 0xFFEDF1F4, 0xFFE0E4E8, 0xFFC4C9CE, 0xFFA9AFB6, 0xFF8C9199,
            0xFF737A82, 0xFF5A6067, 0xFF43484E, 0xFF2C3035, 0xFF1C1F23, 0xFF000000};
    private static final int[] ACCENT1 = {
            0xFFFFFFFF, 0xFFFFF8F2, 0xFFFFEEDF, 0xFFFFDDBD, 0xFFFFB877, 0xFFFF9A3D, 0xFFF27900,
            0xFFC96300, 0xFFA84E00, 0xFF7F3B00, 0xFF582900, 0xFF341700, 0xFF000000};
    private static final int[] ACCENT2 = {
            0xFFFFFFFF, 0xFFFFF8F2, 0xFFFBEEE3, 0xFFF5DECB, 0xFFDFC2AB, 0xFFC2A78F, 0xFFA68C75,
            0xFF8B735D, 0xFF715B46, 0xFF58442F, 0xFF402E1D, 0xFF291A0C, 0xFF000000};
    private static final int[] ACCENT3 = {
            0xFFFFFFFF, 0xFFF6FBFF, 0xFFE6F3FB, 0xFFCBE6F5, 0xFFA4CDE3, 0xFF82B2CB, 0xFF6397AF,
            0xFF487D95, 0xFF2E647B, 0xFF134C62, 0xFF003547, 0xFF001F2B, 0xFF000000};

    private static final int[] LIGHT = {
            android.R.color.system_primary_light, 0xFFB85600,
            android.R.color.system_on_primary_light, 0xFFFFFFFF,
            android.R.color.system_primary_container_light, 0xFFFFDDBD,
            android.R.color.system_on_primary_container_light, 0xFF4A2300,
            android.R.color.system_secondary_light, 0xFF715B46,
            android.R.color.system_on_secondary_light, 0xFFFFFFFF,
            android.R.color.system_secondary_container_light, 0xFFFFE7CF,
            android.R.color.system_on_secondary_container_light, 0xFF6B3200,
            android.R.color.system_tertiary_light, 0xFF2E647B,
            android.R.color.system_on_tertiary_light, 0xFFFFFFFF,
            android.R.color.system_tertiary_container_light, 0xFFCBE6F5,
            android.R.color.system_on_tertiary_container_light, 0xFF003547,
            android.R.color.system_background_light, 0xFFEDF1F4,
            android.R.color.system_on_background_light, 0xFF15181B,
            android.R.color.system_surface_light, 0xFFEDF1F4,
            android.R.color.system_on_surface_light, 0xFF15181B,
            android.R.color.system_surface_variant_light, 0xFFD9DFE4,
            android.R.color.system_on_surface_variant_light, 0xFF50565D,
            android.R.color.system_surface_container_lowest_light, 0xFFFFFFFF,
            android.R.color.system_surface_container_low_light, 0xFFF4F7F9,
            android.R.color.system_surface_container_light, 0xFFEDF1F4,
            android.R.color.system_surface_container_high_light, 0xFFE3E8EC,
            android.R.color.system_surface_container_highest_light, 0xFFD9DFE4,
            android.R.color.system_surface_bright_light, 0xFFFFFFFF,
            android.R.color.system_surface_dim_light, 0xFFD5DADF,
            android.R.color.system_outline_light, 0xFF737A82,
            android.R.color.system_outline_variant_light, 0xFFC4C9CE,
            android.R.color.system_control_activated_light, 0xFFF27900,
            android.R.color.system_control_normal_light, 0xFF50565D,
    };

    private static final int[] DARK = {
            android.R.color.system_primary_dark, 0xFFF27900,
            android.R.color.system_on_primary_dark, 0xFF121417,
            android.R.color.system_primary_container_dark, 0xFF4A2C12,
            android.R.color.system_on_primary_container_dark, 0xFFFFD9B8,
            android.R.color.system_secondary_dark, 0xFFE6C0A0,
            android.R.color.system_on_secondary_dark, 0xFF3A2412,
            android.R.color.system_secondary_container_dark, 0xFF3A2412,
            android.R.color.system_on_secondary_container_dark, 0xFFFFB066,
            android.R.color.system_tertiary_dark, 0xFF9CCBE6,
            android.R.color.system_on_tertiary_dark, 0xFF003547,
            android.R.color.system_tertiary_container_dark, 0xFF1E3644,
            android.R.color.system_on_tertiary_container_dark, 0xFFCDE8F7,
            android.R.color.system_background_dark, 0xFF0F1113,
            android.R.color.system_on_background_dark, 0xFFECEEF0,
            android.R.color.system_surface_dark, 0xFF0F1113,
            android.R.color.system_on_surface_dark, 0xFFECEEF0,
            android.R.color.system_surface_variant_dark, 0xFF2E3339,
            android.R.color.system_on_surface_variant_dark, 0xFFA9AFB6,
            android.R.color.system_surface_container_lowest_dark, 0xFF0A0C0D,
            android.R.color.system_surface_container_low_dark, 0xFF16191C,
            android.R.color.system_surface_container_dark, 0xFF0F1113,
            android.R.color.system_surface_container_high_dark, 0xFF262A2F,
            android.R.color.system_surface_container_highest_dark, 0xFF2E3339,
            android.R.color.system_surface_bright_dark, 0xFF1C1F23,
            android.R.color.system_surface_dim_dark, 0xFF0F1113,
            android.R.color.system_outline_dark, 0xFF737A82,
            android.R.color.system_outline_variant_dark, 0xFF33373D,
            android.R.color.system_control_activated_dark, 0xFFF27900,
            android.R.color.system_control_normal_dark, 0xFFA9AFB6,
    };

    private static final int[] FIXED = {
            android.R.color.system_primary_fixed, 0xFFFFDDBD,
            android.R.color.system_primary_fixed_dim, 0xFFFFB877,
            android.R.color.system_on_primary_fixed, 0xFF341700,
            android.R.color.system_on_primary_fixed_variant, 0xFF7F3B00,
            android.R.color.system_secondary_fixed, 0xFFF5DECB,
            android.R.color.system_secondary_fixed_dim, 0xFFDFC2AB,
            android.R.color.system_on_secondary_fixed, 0xFF291A0C,
            android.R.color.system_on_secondary_fixed_variant, 0xFF58442F,
            android.R.color.system_tertiary_fixed, 0xFFCBE6F5,
            android.R.color.system_tertiary_fixed_dim, 0xFFA4CDE3,
            android.R.color.system_on_tertiary_fixed, 0xFF001F2B,
            android.R.color.system_on_tertiary_fixed_variant, 0xFF134C62,
    };

    private static final int[] SWITCH_BARS = {R.id.switch_bar, R.id.main_switch_bar};

    @Nullable
    private static RemoteViews.ColorResources sColors;

    private static void putRamp(SparseIntArray map, int first, int[] ramp) {
        for (int i = 0; i < ramp.length; i++) {
            map.put(first + i, ramp[i]);
        }
    }

    private static void putAll(SparseIntArray map, int[] pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
    }

    @Nullable
    private static RemoteViews.ColorResources colors(Context context) {
        if (sColors == null) {
            final SparseIntArray map = new SparseIntArray();
            putRamp(map, android.R.color.system_neutral1_0, NEUTRAL);
            putRamp(map, android.R.color.system_neutral2_0, NEUTRAL);
            putRamp(map, android.R.color.system_accent1_0, ACCENT1);
            putRamp(map, android.R.color.system_accent2_0, ACCENT2);
            putRamp(map, android.R.color.system_accent3_0, ACCENT3);
            putAll(map, LIGHT);
            putAll(map, DARK);
            putAll(map, FIXED);
            sColors = RemoteViews.ColorResources.create(context.getApplicationContext(), map);
        }
        return sColors;
    }

    @Override
    public void onActivityPreCreated(@NonNull Activity activity, @Nullable Bundle state) {
        if (!RefreshedStyle.isOn(activity)) {
            return;
        }
        final RemoteViews.ColorResources colors = colors(activity);
        if (colors != null) {
            colors.apply(activity);
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {}

    @Override
    public void onActivityPostCreated(@NonNull Activity activity, @Nullable Bundle state) {
        if (!RefreshedStyle.isOn(activity)) {
            return;
        }
        for (int id : SWITCH_BARS) {
            if (activity.findViewById(id) instanceof MainSwitchBar bar) {
                RefreshedStyle.tintMainSwitch(bar);
            }
        }
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {}

    @Override
    public void onActivityResumed(@NonNull Activity activity) {}

    @Override
    public void onActivityPaused(@NonNull Activity activity) {}

    @Override
    public void onActivityStopped(@NonNull Activity activity) {}

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {}

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {}
}
