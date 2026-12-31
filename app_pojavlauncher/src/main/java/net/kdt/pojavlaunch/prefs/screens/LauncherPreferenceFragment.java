package net.kdt.pojavlaunch.prefs.screens;


import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.preference.ListPreference;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.HgsThemeManager;
import net.kdt.pojavlaunch.LauncherActivity;
import net.kdt.pojavlaunch.PojavApplication;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;

/**
 * Preference for the main screen, any sub-screen should inherit this class for consistent behavior,
 * overriding only onCreatePreferences
 */
public class LauncherPreferenceFragment extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final ActivityResultLauncher<String[]> mBackgroundPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importBackground(uri);
            });

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        HgsThemeManager.applySettingsRoot(view, requireContext());
    }

    @Override
    public void onCreatePreferences(Bundle b, String str) {
        addPreferencesFromResource(R.xml.pref_main);
        setupAppearancePreferences();
    }

    private void setupAppearancePreferences() {
        Context context = requireContext();
        SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
        ListPreference theme = findPreference("hgs_theme");
        if (theme != null) {
            String selected = prefs.getString("hgs_theme", "crab");
            theme.setSummary("当前：" + HgsThemeManager.themeName(selected));
            theme.setOnPreferenceChangeListener((preference, newValue) -> {
                String id = String.valueOf(newValue);
                preference.setSummary("当前：" + HgsThemeManager.themeName(id));
                if (LauncherPreferences.DEFAULT_PREF != null) {
                    LauncherPreferences.DEFAULT_PREF.edit().putString("hgs_theme", id).apply();
                }
                if (getView() != null) HgsThemeManager.applySettingsRoot(getView(), requireContext());
                if (getActivity() instanceof LauncherActivity) HgsThemeManager.applyLauncherActivity(getActivity());
                Toast.makeText(context, "主题已切换为：" + HgsThemeManager.themeName(id), Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        ListPreference cursor = findPreference("hgs_mouse_cursor");
        if (cursor != null) {
            String selected = prefs.getString("hgs_mouse_cursor", "transparent");
            cursor.setSummary("当前：" + HgsThemeManager.cursorName(selected));
            cursor.setOnPreferenceChangeListener((preference, newValue) -> {
                String value = String.valueOf(newValue);
                preference.setSummary("当前：" + HgsThemeManager.cursorName(value));
                if (LauncherPreferences.DEFAULT_PREF != null) {
                    LauncherPreferences.DEFAULT_PREF.edit().putString("hgs_mouse_cursor", value).apply();
                }
                return true;
            });
        }
        Preference pick = findPreference("hgs_background_pick");
        if (pick != null) {
            pick.setOnPreferenceClickListener(preference -> {
                try {
                    mBackgroundPicker.launch(new String[]{"image/*"});
                } catch (Exception error) {
                    Toast.makeText(context, "无法打开图片选择器：" + error.getMessage(), Toast.LENGTH_LONG).show();
                }
                return true;
            });
        }
        Preference reset = findPreference("hgs_background_reset");
        if (reset != null) {
            reset.setOnPreferenceClickListener(preference -> {
                HgsThemeManager.clearCustomBackground(requireContext());
                Toast.makeText(requireContext(), "已恢复默认像素星月海岛背景", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        Preference disclaimer = findPreference("hgs_disclaimer");
        if (disclaimer != null) {
            disclaimer.setOnPreferenceClickListener(preference -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.hgs_pref_disclaimer_title)
                        .setMessage(R.string.hgs_disclaimer_text)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                return true;
            });
        }
    }

    private void importBackground(Uri uri) {
        Context appContext = requireContext().getApplicationContext();
        final Context fragmentContext = requireContext();
        PojavApplication.sExecutorService.execute(() -> {
            try (java.io.InputStream input = appContext.getContentResolver().openInputStream(uri)) {
                if (input == null) throw new java.io.IOException("无法读取图片");
                HgsThemeManager.saveCustomBackground(appContext, input);
                Activity activity = getActivity();
                if (activity != null) activity.runOnUiThread(() ->
                        Toast.makeText(fragmentContext, "启动器背景已更新，返回主界面即可看到", Toast.LENGTH_LONG).show());
            } catch (Exception error) {
                Activity activity = getActivity();
                if (activity != null) activity.runOnUiThread(() ->
                        Toast.makeText(fragmentContext, "背景设置失败：" + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void setupNotificationRequestPreference() {
        Preference mRequestNotificationPermissionPreference = requirePreference("notification_permission_request");
        Preference mMicrophonePermissionPreference = requirePreference("microphone_permission_request");
        Activity activity = getActivity();
        if(activity instanceof LauncherActivity) {
            LauncherActivity launcherActivity = (LauncherActivity)activity;
            mRequestNotificationPermissionPreference.setVisible(!launcherActivity.checkForNotificationPermission());
            mRequestNotificationPermissionPreference.setOnPreferenceClickListener(preference -> {
                launcherActivity.askForNotificationPermission(()->mRequestNotificationPermissionPreference.setVisible(false));
                return true;
            });
            mMicrophonePermissionPreference.setVisible(!launcherActivity.checkForMicrophonePermission());
            mMicrophonePermissionPreference.setOnPreferenceClickListener(preference -> {
                launcherActivity.askForMicrophonePermission(()->mMicrophonePermissionPreference.setVisible(false));
                return true;
            });
        }else{
            mRequestNotificationPermissionPreference.setVisible(false);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        SharedPreferences sharedPreferences = getPreferenceManager().getSharedPreferences();
        if(sharedPreferences != null) sharedPreferences.registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        SharedPreferences sharedPreferences = getPreferenceManager().getSharedPreferences();
        if(sharedPreferences != null) sharedPreferences.unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String s) {
        LauncherPreferences.loadPreferences(getContext());
    }

    protected Preference requirePreference(CharSequence key) {
        Preference preference = findPreference(key);
        if(preference != null) return preference;
        throw new IllegalStateException("Preference "+key+" is null");
    }
    @SuppressWarnings("unchecked")
    protected <T extends Preference> T requirePreference(CharSequence key, Class<T> preferenceClass) {
        Preference preference = requirePreference(key);
        if(preferenceClass.isInstance(preference)) return (T)preference;
        throw new IllegalStateException("Preference "+key+" is not an instance of "+preferenceClass.getSimpleName());
    }
}
