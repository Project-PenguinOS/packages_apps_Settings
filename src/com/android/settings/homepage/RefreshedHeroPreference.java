/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.os.UserHandle;
import android.os.UserManager;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RefreshedHeroPreference extends Preference {

    public static final String KEY = "refreshed_hero";

    private static final String PREFS = "refreshed_hero";
    private static final String DISMISSED = "dismissed";
    private static final String SETTINGS = "com.android.settings";
    private static final String LAB = "com.penguin.laboratory";

    private static final class Suggestion {
        final String id;
        final int icon;
        final int title;
        final int summary;
        final Intent intent;

        Suggestion(String id, int icon, int title, int summary, Intent intent) {
            this.id = id;
            this.icon = icon;
            this.title = title;
            this.summary = summary;
            this.intent = intent;
        }
    }

    private static Intent lab(String activity) {
        return new Intent().setClassName(LAB, LAB + activity);
    }

    private static Intent page(String fragment) {
        return new Intent().setClassName(SETTINGS, SETTINGS + ".SubSettings")
                .putExtra(":settings:show_fragment", fragment);
    }

    private static final Suggestion[] ALL = {
        new Suggestion("glass", R.drawable.refreshed_ic_glass, R.string.refreshed_suggest_glass,
                R.string.refreshed_suggest_glass_summary, lab(".glass.LiquidGlassActivity")),
        new Suggestion("edge", R.drawable.refreshed_ic_edge, R.string.refreshed_suggest_edge,
                R.string.refreshed_suggest_edge_summary,
                lab(".edgelighting.EdgeLightingActivity")),
        new Suggestion("wonderland", R.drawable.refreshed_ic_wonderland,
                R.string.refreshed_suggest_wonderland,
                R.string.refreshed_suggest_wonderland_summary,
                lab(".wonderland.WonderlandActivity")),
        new Suggestion("styles", R.drawable.refreshed_ic_styles, R.string.refreshed_suggest_styles,
                R.string.refreshed_suggest_styles_summary, lab(".styles.StylesActivity")),
        new Suggestion("font", R.drawable.refreshed_ic_font, R.string.refreshed_suggest_font,
                R.string.refreshed_suggest_font_summary,
                page("com.android.settings.custom.font.FontSettings")),
        new Suggestion("colour", R.drawable.refreshed_ic_palette,
                R.string.refreshed_suggest_colour, R.string.refreshed_suggest_colour_summary,
                page("com.android.settings.custom.monet.MonetSettings")),
    };

    private List<Suggestion> mItems = new ArrayList<>();
    private HorizontalScrollView mScroll;
    private LinearLayout mRow;
    private int mCardStep;
    private String mName = "";
    private String mAccount = "";

    public RefreshedHeroPreference(Context context) {
        super(context);
        setKey(KEY);
        setOrder(-400);
        setLayoutResource(R.layout.refreshed_hero);
        setSelectable(false);
        setPersistent(false);
        update();
    }

    public void update() {
        final Context c = getContext();
        final UserManager um = c.getSystemService(UserManager.class);
        final String name = um != null ? um.getUserName() : null;
        mName = TextUtils.isEmpty(name) ? c.getString(R.string.refreshed_account_fallback_name)
                : name;
        mAccount = c.getString(R.string.refreshed_account_summary);
        try {
            final Account[] google = AccountManager.get(c).getAccountsByType("com.google");
            if (google.length > 0) mAccount = google[0].name;
        } catch (SecurityException ignored) {
        }
        mItems = visibleSuggestions();
        fill();
    }

    private List<Suggestion> visibleSuggestions() {
        final Set<String> gone = prefs().getStringSet(DISMISSED, new HashSet<>());
        final List<Suggestion> out = new ArrayList<>();
        for (Suggestion s : ALL) {
            if (!gone.contains(s.id) && canOpen(s.intent)) out.add(s);
        }
        return out;
    }

    private boolean canOpen(Intent intent) {
        return getContext().getPackageManager().resolveActivity(intent, 0) != null;
    }

    private SharedPreferences prefs() {
        return getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private void dismiss(Suggestion s) {
        final Set<String> gone = new HashSet<>(prefs().getStringSet(DISMISSED, new HashSet<>()));
        gone.add(s.id);
        prefs().edit().putStringSet(DISMISSED, gone).apply();
        mItems = visibleSuggestions();
        fill();
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.itemView.setClickable(false);
        mScroll = findScroll(holder.itemView);
        if (mScroll == null) return;
        mRow = (LinearLayout) mScroll.getChildAt(0);
        fill();
        mScroll.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP
                    || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.post(this::snap);
            }
            return false;
        });
    }

    private static HorizontalScrollView findScroll(View v) {
        if (v instanceof HorizontalScrollView) return (HorizontalScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            final android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                final HorizontalScrollView found = findScroll(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void fill() {
        if (mRow == null || mScroll == null) return;
        final Context c = getContext();
        mRow.removeAllViews();
        final LayoutInflater inflater = LayoutInflater.from(c);
        final int count = 1 + mItems.size();
        final int screen = c.getResources().getDisplayMetrics().widthPixels;
        final int pad = mScroll.getPaddingStart() + mScroll.getPaddingEnd();
        final int peek = count > 1
                ? c.getResources().getDimensionPixelSize(R.dimen.refreshed_hero_peek) : 0;
        final int gap = c.getResources().getDimensionPixelSize(R.dimen.refreshed_hero_gap);
        final int height = c.getResources().getDimensionPixelSize(R.dimen.refreshed_hero_height);
        mCardStep = screen - pad - peek + gap;
        for (int i = 0; i < count; i++) {
            final View card = inflater.inflate(i == 0 ? R.layout.refreshed_hero_account
                    : R.layout.refreshed_hero_suggestion, mRow, false);
            final LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(screen - pad - peek, height);
            if (i > 0) lp.setMarginStart(gap);
            if (i == 0) bindAccount(card); else bindSuggestion(card, mItems.get(i - 1));
            mRow.addView(card, lp);
        }
    }

    private void snap() {
        if (mScroll == null || mCardStep <= 0) return;
        final int index = Math.round(mScroll.getScrollX() / (float) mCardStep);
        mScroll.smoothScrollTo(index * mCardStep, 0);
    }

    private void bindAccount(View v) {
        final Context c = getContext();
        ((TextView) v.findViewById(R.id.refreshed_account_name)).setText(mName);
        ((TextView) v.findViewById(R.id.refreshed_account_summary)).setText(mAccount);
        final TextView initial = v.findViewById(R.id.refreshed_avatar_initial);
        final ImageView photo = v.findViewById(R.id.refreshed_avatar_photo);
        initial.setText(mName.isEmpty() ? ""
                : String.valueOf(Character.toUpperCase(mName.charAt(0))));
        Bitmap icon = null;
        try {
            final UserManager um = c.getSystemService(UserManager.class);
            if (um != null) icon = um.getUserIcon(UserHandle.myUserId());
        } catch (Exception ignored) {
        }
        if (icon != null) {
            photo.setImageBitmap(icon);
            photo.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            });
            photo.setClipToOutline(true);
            photo.setVisibility(View.VISIBLE);
            initial.setVisibility(View.GONE);
        } else {
            photo.setVisibility(View.GONE);
            initial.setVisibility(View.VISIBLE);
        }
        v.setOnClickListener(x -> open(x, page(
                "com.android.settings.accounts.AccountDashboardFragment")));
    }

    private void bindSuggestion(View v, Suggestion s) {
        ((ImageView) v.findViewById(R.id.refreshed_suggest_icon)).setImageResource(s.icon);
        ((TextView) v.findViewById(R.id.refreshed_suggest_title)).setText(s.title);
        ((TextView) v.findViewById(R.id.refreshed_suggest_summary)).setText(s.summary);
        v.findViewById(R.id.refreshed_suggest_try).setOnClickListener(x -> open(x, s.intent));
        v.findViewById(R.id.refreshed_suggest_dismiss).setOnClickListener(x -> dismiss(s));
    }

    private static void open(View from, Intent intent) {
        try {
            from.getContext().startActivity(new Intent(intent));
        } catch (Exception e) {
            try {
                from.getContext().startActivity(
                        new Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {
            }
        }
    }

}
