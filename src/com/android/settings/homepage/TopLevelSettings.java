/*
 * Copyright (C) 2018 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.homepage;

import static com.android.settings.search.actionbar.SearchMenuController.NEED_SEARCH_ICON_IN_ACTION_BAR;
import static com.android.settingslib.search.SearchIndexable.MOBILE;

import android.app.ActivityManager;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.SearchIndexableResource;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;
import androidx.window.embedding.ActivityEmbeddingController;
import android.util.Log;

import com.android.settings.R;
import com.android.settings.Utils;
import com.android.settings.activityembedding.ActivityEmbeddingRulesController;
import com.android.settings.activityembedding.ActivityEmbeddingUtils;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.support.SupportPreferenceController;
import com.android.settings.widget.HomepagePreference;
import com.android.settings.widget.HomepagePreferenceLayoutHelper.HomepagePreferenceLayout;
import com.android.settingslib.core.instrumentation.Instrumentable;
import com.android.settingslib.drawer.Tile;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.SettingsThemeHelper;
import com.android.settingslib.widget.LayoutPreference;
import com.android.settings.widget.EntityHeaderController;
import androidx.recyclerview.widget.GridLayoutManager;
import android.provider.Settings;
import androidx.preference.PreferenceGroupAdapter;


import java.util.List;


import java.util.HashMap;
import java.util.Map;

@SearchIndexable(forTarget = MOBILE)
public class TopLevelSettings extends DashboardFragment implements SplitLayoutListener,
        PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

    private static final String TAG = "TopLevelSettings";
    private static final String SAVED_HIGHLIGHT_MIXIN = "highlight_mixin";
    private static final String PREF_KEY_SUPPORT = "top_level_support";

    private boolean mIsEmbeddingActivityEnabled;
    private TopLevelHighlightMixin mHighlightMixin;
    private int mPaddingHorizontal;
    private boolean mScrollNeeded = true;
    private boolean mFirstStarted = true;
    private ActivityEmbeddingController mActivityEmbeddingController;

    private final ContentObserver mStyleObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    if (getActivity() != null) getActivity().recreate();
                }
            };

    private int declanXafterlifeStyle() {
        return Settings.System.getInt(getContentResolver(), "afl_dashboard_style", 0);
    }

    public static final String[] CHANGE_LAYOUT_AND_ORDER_KEYS = {
        "dashboard_tile_pref_com.oneplus.extras.DeviceSettings",
        "dashboard_tile_pref_org.lineageos.settings.device",
        "dashboard_tile_pref_org.lineageos.settings",
        "dashboard_tile_pref_org.omnirom.devices",
        "dashboard_tile_pref_org.omnirom.device",
        "dashboard_tile_pref_com.poco.parts",
        "dashboard_tile_pref_com.xiaomi.parts",
        "dashboard_tile_pref_com.asus.zenparts"
    };

    public static final String[] CHANGE_LAYOUT_KEYS = {
        "top_level_google",
        "dashboard_tile_pref_com.google.android.apps.wellbeing.settings.TopLevelSettingsActivity",
        "top_level_wellbeing",
    };

    public static final int[] LAYOUTS_N = {
        R.layout.pengu_card_google,
        R.layout.pengu_card_wellbeing,
        R.layout.pengu_card_wellbeing
    };

    public TopLevelSettings() {
        final Bundle args = new Bundle();
        // Disable the search icon because this page uses a full search view in actionbar.
        args.putBoolean(NEED_SEARCH_ICON_IN_ACTION_BAR, false);
        setArguments(args);
    }

    /** Dependency injection ctor only for testing. */
    @VisibleForTesting
    public TopLevelSettings(TopLevelHighlightMixin highlightMixin) {
        this();
        mHighlightMixin = highlightMixin;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return getPreferenceLayoutResId(getContext());
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DASHBOARD_SUMMARY;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        HighlightableMenu.fromXml(context, getPreferenceScreenResId());
        use(SupportPreferenceController.class).setActivity(getActivity());
    }

    @Override
    public int getHelpResource() {
        // Disable the help icon because this page uses a full search view in actionbar.
        return 0;
    }

    @Override
    public Fragment getCallbackFragment() {
        return this;
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (isDuplicateClick(preference)) {
            return true;
        }

        // Register SplitPairRule for SubSettings.
        ActivityEmbeddingRulesController.registerSubSettingsPairRule(getContext(),
                true /* clearTop */);

        setHighlightPreferenceKey(preference.getKey());
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, Preference pref) {
        new SubSettingLauncher(getActivity())
                .setDestination(pref.getFragment())
                .setArguments(pref.getExtras())
                .setSourceMetricsCategory(caller instanceof Instrumentable
                        ? ((Instrumentable) caller).getMetricsCategory()
                        : Instrumentable.METRICS_CATEGORY_UNKNOWN)
                .setTitleRes(-1)
                .setIsSecondLayerPage(true)
                .launch();
        return true;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        getContentResolver().registerContentObserver(
                Settings.System.getUriFor(RefreshedStyle.KEY), false, mStyleObserver);
        mIsEmbeddingActivityEnabled =
                ActivityEmbeddingUtils.isEmbeddingActivityEnabled(getContext());
        if (!mIsEmbeddingActivityEnabled) {
            return;
        }

        boolean activityEmbedded = isActivityEmbedded();
        if (icicle != null) {
            mHighlightMixin = icicle.getParcelable(SAVED_HIGHLIGHT_MIXIN);
            if (mHighlightMixin != null) {
                mScrollNeeded = !mHighlightMixin.isActivityEmbedded() && activityEmbedded;
                mHighlightMixin.setActivityEmbedded(activityEmbedded);
            }
        }
        if (mHighlightMixin == null) {
            mHighlightMixin = new TopLevelHighlightMixin(activityEmbedded);
        }
    }

    /** Wrap ActivityEmbeddingController#isActivityEmbedded for testing. */
    @VisibleForTesting
    public boolean isActivityEmbedded() {
        if (mActivityEmbeddingController == null) {
            mActivityEmbeddingController = ActivityEmbeddingController.getInstance(getActivity());
        }
        return mActivityEmbeddingController.isActivityEmbedded(getActivity());
    }

    @Override
    public void onStart() {
        if (mFirstStarted) {
            mFirstStarted = false;
            FeatureFactory.getFeatureFactory().getSearchFeatureProvider().sendPreIndexIntent(
                    getContext());
        } else if (mIsEmbeddingActivityEnabled && isOnlyOneActivityInTask()
                && !isActivityEmbedded()) {
            // Set default highlight menu key for 1-pane homepage since it will show the placeholder
            // page once changing back to 2-pane.
            Log.i(TAG, "Set default menu key");
            setHighlightMenuKey(getString(SettingsHomepageActivity.DEFAULT_HIGHLIGHT_MENU_KEY),
                    /* scrollNeeded= */ false);
        }
        super.onStart();
    }

    private boolean isOnlyOneActivityInTask() {
        final ActivityManager.RunningTaskInfo taskInfo = getSystemService(ActivityManager.class)
                .getRunningTasks(1).get(0);
        return taskInfo.numActivities == 1;
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mHighlightMixin != null) {
            outState.putParcelable(SAVED_HIGHLIGHT_MIXIN, mHighlightMixin);
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        onSetPrefCard();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (declanXafterlifeStyle() == RefreshedStyle.REFRESHED) {
            setDivider(null);
            setDividerHeight(0);
        }
        final Preference toggles = findPreference(RefreshedTogglesPreference.KEY);
        if (toggles instanceof RefreshedTogglesPreference) {
            ((RefreshedTogglesPreference) toggles).refresh();
        }
        final Preference hero = findPreference(RefreshedHeroPreference.KEY);
        if (hero instanceof RefreshedHeroPreference) {
            ((RefreshedHeroPreference) hero).update();
        }
    }

    @Override
    public void onDestroy() {
        getContentResolver().unregisterContentObserver(mStyleObserver);
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        highlightPreferenceIfNeeded();
    }

private void onSetPrefCard() {
        final PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) return;

        Map<String, Integer> layoutMapStyle0 = new HashMap<>();
        layoutMapStyle0.put("internet_settingso", R.layout.pengu_cardview_single_left);
        layoutMapStyle0.put("internet_settings", R.layout.pengu_cardview_single_right);
        layoutMapStyle0.put("tether_settings", R.layout.pengu_cardview_single_left);
        layoutMapStyle0.put("top_level_connected_devices", R.layout.pengu_cardview_single_right);
        layoutMapStyle0.put("top_level_communal", R.layout.pengu_card_top);
        layoutMapStyle0.put("top_level_apps", R.layout.pengu_card_top);
        layoutMapStyle0.put("top_level_notifications", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_priority_modes", R.layout.pengu_card_bot);
        layoutMapStyle0.put("top_level_battery", R.layout.pengu_card_top);
        layoutMapStyle0.put("top_level_storage", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_sound", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_display", R.layout.pengu_card_bot);
        layoutMapStyle0.put("ftop_level_wallpapers", R.layout.pengu_card_top);
        layoutMapStyle0.put("top_level_accessibility", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_security", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_location", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_emergency", R.layout.pengu_card_bot);
        layoutMapStyle0.put("top_level_accounts", R.layout.pengu_card_top);
        layoutMapStyle0.put("top_level_system", R.layout.pengu_card_mid);
        layoutMapStyle0.put("top_level_about_device", R.layout.pengu_card_bot);
        layoutMapStyle0.put("top_level_support", R.layout.pengu_card_bot);
        int defaultLayoutStyle0 = R.layout.pengu_card_mid;

        if (declanXafterlifeStyle() == RefreshedStyle.REFRESHED) {
            onSetRefreshedCards(screen);
            return;
        }
        applyLayoutsToPreferences(screen, layoutMapStyle0, defaultLayoutStyle0);

        for (int i = 0; i < CHANGE_LAYOUT_KEYS.length; i++) {
            Preference preference = findPreference(CHANGE_LAYOUT_KEYS[i]);
            if (preference != null) {
                if (i < LAYOUTS_N.length) {
                    preference.setLayoutResource(LAYOUTS_N[i]);
                }
            }
        }
    }

    private void onSetRefreshedCards(PreferenceScreen screen) {
        Map<String, Integer> map = new HashMap<>();
        if (screen.findPreference(RefreshedTogglesPreference.KEY) == null) {
            screen.addPreference(new RefreshedTogglesPreference(getPrefContext()));
        }
        final Preference wifiTile = screen.findPreference("internet_settingso");
        if (wifiTile != null) wifiTile.setVisible(false);
        if (screen.findPreference(RefreshedHeroPreference.KEY) == null) {
            screen.addPreference(new RefreshedHeroPreference(getPrefContext()));
        }
        map.put(RefreshedHeroPreference.KEY, R.layout.refreshed_hero);
        map.put(RefreshedTogglesPreference.KEY, R.layout.refreshed_toggles);
        map.put("top_level_connected_devices", R.layout.refreshed_card_top_connections);
        map.put("tether_settings", R.layout.refreshed_card_mid);
        map.put("internet_settings", R.layout.refreshed_card_bot);
        map.put("top_level_communal", R.layout.refreshed_card_single);
        map.put("top_level_apps", R.layout.refreshed_card_top_apps);
        map.put("top_level_priority_modes", R.layout.refreshed_card_bot);
        map.put("top_level_battery", R.layout.refreshed_card_top_device);
        map.put("top_level_display", R.layout.refreshed_card_bot);
        map.put("ftop_level_wallpapers", R.layout.refreshed_card_top_personal);
        map.put("top_level_emergency", R.layout.refreshed_card_bot);
        map.put("top_level_accounts", R.layout.refreshed_card_top_accounts);
        map.put("top_level_about_device", R.layout.refreshed_card_bot);
        map.put("top_level_support", R.layout.refreshed_card_bot);
        map.put("top_level_google", R.layout.refreshed_card_mid);
        applyLayoutsToPreferences(screen, map, R.layout.refreshed_card_mid);
    }

    private void applyLayoutsToPreferences(PreferenceGroup group, Map<String, Integer> layoutMap, int defaultLayout) {
        if (group == null) return;
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference preference = group.getPreference(i);

            if (preference instanceof PreferenceGroup) {
                applyLayoutsToPreferences((PreferenceGroup) preference, layoutMap, defaultLayout);
            } else {
                String key = preference.getKey();
                if (declanXafterlifeStyle() != RefreshedStyle.LIST) {
                    int layout = layoutMap.getOrDefault(key, defaultLayout);
                    preference.setLayoutResource(layout);
                } else {
                    preference.setLayoutResource(defaultLayout);
                }
            }
        }
    }

    @Override
    public void onSplitLayoutChanged(boolean isRegularLayout) {
        iteratePreferences(preference -> {
            if (preference instanceof HomepagePreferenceLayout) {
                ((HomepagePreferenceLayout) preference).getHelper().setIconVisible(isRegularLayout);
            }
        });
    }

    @Override
    public void highlightPreferenceIfNeeded() {
        if (mHighlightMixin != null) {
            mHighlightMixin.highlightPreferenceIfNeeded();
        }
    }

    @Override
    public RecyclerView onCreateRecyclerView(LayoutInflater inflater, ViewGroup parent,
            Bundle savedInstanceState) {
        RecyclerView recyclerView = super.onCreateRecyclerView(inflater, parent,
                savedInstanceState);
        recyclerView.setVerticalScrollBarEnabled(false);
        recyclerView.setHorizontalScrollBarEnabled(false);
        recyclerView.setPadding(mPaddingHorizontal, 0, mPaddingHorizontal, 0);
        if (declanXafterlifeStyle() == RefreshedStyle.CLASSIC) {
            GridLayoutManager layoutManager = new GridLayoutManager(getActivity(), 2);

            layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override
                public int getSpanSize(int position) {
                    RecyclerView.Adapter adapter = getListView().getAdapter();
                    if (adapter == null) {
                        return 2;
                    }

                    final Preference preference = ((PreferenceGroupAdapter) adapter).getItem(position);

                    if (preference instanceof PreferenceCategory) {
                        return 2;
                    }

                    String key = preference.getKey();
                    if (key == null) {
                        return 2;
                    }

                    switch (key) {
                        case "internet_settingso":
                        case "internet_settings":
                        case "tether_settings":
                        case "top_level_connected_devices":
                            return 1;

                        default:
                            return 2;
                    }
                }
            });
            recyclerView.setLayoutManager(layoutManager);
        }
        return recyclerView;
    }

    /** Sets the horizontal padding */
    public void setPaddingHorizontal(int padding) {
        mPaddingHorizontal = padding;
        RecyclerView recyclerView = getListView();
        if (recyclerView != null) {
            recyclerView.setPadding(padding, 0, padding, 0);
        }
    }

    public void updatePreferencePadding(boolean isTwoPane) {
        iteratePreferences(new PreferenceJob() {
            private int mIconPaddingStart;
            private int mTextPaddingStart;

            @Override
            public void init() {
                mIconPaddingStart = getResources().getDimensionPixelSize(isTwoPane
                        ? R.dimen.homepage_preference_icon_padding_start_two_pane
                        : R.dimen.homepage_preference_icon_padding_start);
                mTextPaddingStart = getResources().getDimensionPixelSize(isTwoPane
                        ? R.dimen.homepage_preference_text_padding_start_two_pane
                        : R.dimen.homepage_preference_text_padding_start);
            }

            @Override
            public void doForEach(Preference preference) {
                if (preference instanceof HomepagePreferenceLayout) {
                    ((HomepagePreferenceLayout) preference).getHelper()
                            .setIconPaddingStart(mIconPaddingStart);
                    ((HomepagePreferenceLayout) preference).getHelper()
                            .setTextPaddingStart(mTextPaddingStart);
                }
            }
        });
    }

    /** Returns a {@link TopLevelHighlightMixin} that performs highlighting */
    public TopLevelHighlightMixin getHighlightMixin() {
        return mHighlightMixin;
    }

    /** Highlight a preference with specified preference key */
    public void setHighlightPreferenceKey(String prefKey) {
        // Skip Tips & support since it's full screen
        if (mHighlightMixin != null && !TextUtils.equals(prefKey, PREF_KEY_SUPPORT)) {
            mHighlightMixin.setHighlightPreferenceKey(prefKey);
        }
    }

    /** Returns whether clicking the specified preference is considered as a duplicate click. */
    public boolean isDuplicateClick(Preference pref) {
        /* Return true if
         * 1. the device supports activity embedding, and
         * 2. the target preference is highlighted, and
         * 3. the current activity is embedded */
        return mHighlightMixin != null
                && TextUtils.equals(pref.getKey(), mHighlightMixin.getHighlightPreferenceKey())
                && isActivityEmbedded();
    }

    /** Show/hide the highlight on the menu entry for the search page presence */
    public void setMenuHighlightShowed(boolean show) {
        if (mHighlightMixin != null) {
            mHighlightMixin.setMenuHighlightShowed(show);
        }
    }

    /** Highlight and scroll to a preference with specified menu key */
    public void setHighlightMenuKey(String menuKey, boolean scrollNeeded) {
        if (mHighlightMixin != null) {
            mHighlightMixin.setHighlightMenuKey(menuKey, scrollNeeded);
        }
    }

    @Override
    protected boolean shouldForceRoundedIcon() {
        return getContext().getResources()
                .getBoolean(R.bool.config_force_rounded_icon_TopLevelSettings);
    }

    @Override
    protected RecyclerView.Adapter onCreateAdapter(PreferenceScreen preferenceScreen) {
        if (mIsEmbeddingActivityEnabled && (getActivity() instanceof SettingsHomepageActivity)) {
            return mHighlightMixin.onCreateAdapter(this, preferenceScreen, mScrollNeeded);
        }

        return super.onCreateAdapter(preferenceScreen);
    }

    @Override
    protected Preference createPreference(Tile tile) {
        return new HomepagePreference(getPrefContext());
    }

    void reloadHighlightMenuKey() {
        if (mHighlightMixin != null) {
            mHighlightMixin.reloadHighlightMenuKey(getArguments());
        }
    }

    private void iteratePreferences(PreferenceJob job) {
        if (job == null || getPreferenceManager() == null) {
            return;
        }
        PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }

        job.init();
        iteratePreferences(screen, job);
    }

    private void iteratePreferences(PreferenceGroup group, PreferenceJob job) {
        int count = group.getPreferenceCount();
        for (int i = 0; i < count; i++) {
            Preference preference = group.getPreference(i);
            job.doForEach(preference);
            if (preference instanceof PreferenceCategory) {
                iteratePreferences((PreferenceCategory) preference, job);
            }
        }
    }

    private interface PreferenceJob {
        default void init() {
        }

        void doForEach(Preference preference);
    }

    private static int getPreferenceLayoutResId(Context context) {
        return R.xml.top_level_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {

                @Override
                @NonNull
                public List<SearchIndexableResource> getXmlResourcesToIndex(
                        @NonNull Context context, boolean enabled) {
                    SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = getPreferenceLayoutResId(context);
                    return List.of(sir);
                }

                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    // Never searchable, all entries in this page are already indexed elsewhere.
                    return false;
                }
            };
}
