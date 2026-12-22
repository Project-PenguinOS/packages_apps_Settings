/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge.batteryusage;

import android.content.Context;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class RefreshedBatteryHistory {

    public static final int DAYS = 7;

    public static final class App {
        public final String packageName;
        public final String label;
        public final int uid;
        public final double percent;

        App(String packageName, String label, int uid, double percent) {
            this.packageName = packageName;
            this.label = label;
            this.uid = uid;
            this.percent = percent;
        }
    }

    public static final class Result {
        public final int[] dailyUsed = new int[DAYS];
        public final long[] dayStarts = new long[DAYS];
        public int todayByNow;
        public int averageByNow = -1;
        public final List<App> apps = new ArrayList<>();
    }

    private RefreshedBatteryHistory() {}

    public static Result load(Context context) {
        final Result result = new Result();
        final Calendar cal = Calendar.getInstance();
        final long now = cal.getTimeInMillis();
        final long msOfDayNow = now - startOfDay(now);
        final long todayStart = startOfDay(now);
        for (int i = 0; i < DAYS; i++) {
            result.dayStarts[i] = todayStart - (long) (DAYS - 1 - i) * 86_400_000L;
        }

        final Map<Long, Map<String, BatteryHistEntry>> raw =
                DatabaseUtils.getHistoryMapSinceQueryTimestamp(context, result.dayStarts[0]);
        if (raw == null || raw.isEmpty()) return result;
        final TreeMap<Long, Map<String, BatteryHistEntry>> history = new TreeMap<>(raw);

        final int[] byNow = new int[DAYS];
        final boolean[] seen = new boolean[DAYS];
        Long prevTime = null;
        int prevLevel = -1;
        for (Map.Entry<Long, Map<String, BatteryHistEntry>> e : history.entrySet()) {
            final int level = levelOf(e.getValue());
            if (level < 0) continue;
            final long time = e.getKey();
            if (prevTime != null) {
                final int day = dayIndex(result.dayStarts, time);
                if (day >= 0) {
                    seen[day] = true;
                    final int drop = Math.max(0, prevLevel - level);
                    result.dailyUsed[day] += drop;
                    if (time - result.dayStarts[day] <= msOfDayNow) byNow[day] += drop;
                }
            }
            prevTime = time;
            prevLevel = level;
        }
        result.todayByNow = byNow[DAYS - 1];
        int sum = 0;
        int count = 0;
        for (int i = 0; i < DAYS - 1; i++) {
            if (seen[i] && result.dailyUsed[i] > 0) {
                sum += byNow[i];
                count++;
            }
        }
        if (count > 0) result.averageByNow = Math.round(sum / (float) count);

        final Map<String, BatteryHistEntry> latest = history.lastEntry().getValue();
        for (BatteryHistEntry entry : latest.values()) {
            if (entry.mIsHidden || TextUtils.isEmpty(entry.mPackageName)
                    || entry.mPercentOfTotal <= 0) {
                continue;
            }
            result.apps.add(new App(entry.mPackageName, entry.mAppLabel, (int) entry.mUid,
                    entry.mPercentOfTotal));
        }
        result.apps.sort((a, b) -> Double.compare(b.percent, a.percent));
        while (result.apps.size() > 4) result.apps.remove(result.apps.size() - 1);
        return result;
    }

    private static int levelOf(Map<String, BatteryHistEntry> entries) {
        for (BatteryHistEntry entry : entries.values()) {
            return entry.mBatteryLevel;
        }
        return -1;
    }

    private static int dayIndex(long[] dayStarts, long time) {
        for (int i = DAYS - 1; i >= 0; i--) {
            if (time >= dayStarts[i]) return i;
        }
        return -1;
    }

    private static long startOfDay(long time) {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
