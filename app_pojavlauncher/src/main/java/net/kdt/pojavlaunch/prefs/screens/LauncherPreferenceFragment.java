package net.kdt.pojavlaunch.prefs.screens;


import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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

import net.kdt.pojavlaunch.HgsCustomAssets;
import net.kdt.pojavlaunch.HgsThemeManager;
import net.kdt.pojavlaunch.HgsUpdateManager;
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

    private final ActivityResultLauncher<String[]> mLogoPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importLogo(uri);
            });

    private final ActivityResultLauncher<String[]> mCursorPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importCursor(uri);
            });

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        HgsThemeManager.applySettingsRoot(view, requireContext());
        setupDownloadSourcePreference();
    }

    private void setupDownloadSourcePreference() {
        Preference pref = findPreference("hgs_download_source");
        if (pref == null) return;
        refreshDownloadSourceSummary(pref);
        pref.setOnPreferenceClickListener(p -> {
            showDownloadSourceDialog();
            return true;
        });
    }

    private void refreshDownloadSourceSummary(Preference pref) {
        SharedPreferences sp = getPreferenceManager().getSharedPreferences();
        String source = sp != null ? sp.getString("downloadSource", "cn") : "cn";
        String label = "cn".equals(source)
                ? getString(R.string.hgs_download_source_cn)
                : getString(R.string.hgs_download_source_intl);
        pref.setSummary("当前：" + label);
    }

    private void showDownloadSourceDialog() {
        Context context = requireContext();
        SharedPreferences sp = getPreferenceManager().getSharedPreferences();
        String current = sp != null ? sp.getString("downloadSource", "cn") : "cn";
        final String[] values = {"default", "cn"};
        final String[] labels = {
                getString(R.string.hgs_download_source_intl) + "\n" + getString(R.string.hgs_download_source_intl_desc),
                getString(R.string.hgs_download_source_cn) + "\n" + getString(R.string.hgs_download_source_cn_desc)
        };
        int checked = "cn".equals(current) ? 1 : 0;
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.hgs_download_source_dialog_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
                    if (prefs != null) {
                        prefs.edit().putString("downloadSource", values[which])
                                .putBoolean("hgs_download_source_v2", true).apply();
                    }
                    LauncherPreferences.loadPreferences(context);
                    Preference pref = findPreference("hgs_download_source");
                    if (pref != null) refreshDownloadSourceSummary(pref);
                    Toast.makeText(context, "下载源已切换为：" + labels[which].split("\n")[0], Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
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
                Toast.makeText(context, "主题已切换为：" + HgsThemeManager.themeName(id), Toast.LENGTH_SHORT).show();
                if (getActivity() != null) {
                    // Recreate so the theme overlay also reaches sub-screens, dialogs and widgets.
                    getActivity().recreate();
                }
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
        Preference logoPick = findPreference("hgs_logo_pick");
        if (logoPick != null) {
            logoPick.setOnPreferenceClickListener(preference -> {
                try {
                    mLogoPicker.launch(new String[]{"image/*"});
                } catch (Exception error) {
                    Toast.makeText(context, "无法打开图片选择器：" + error.getMessage(), Toast.LENGTH_LONG).show();
                }
                return true;
            });
        }
        Preference logoReset = findPreference("hgs_logo_reset");
        if (logoReset != null) {
            logoReset.setOnPreferenceClickListener(preference -> {
                HgsCustomAssets.clearCustomLogo(requireContext());
                Toast.makeText(requireContext(), "已恢复默认像素小蟹 Logo", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        Preference cursorPick = findPreference("hgs_cursor_pick");
        if (cursorPick != null) {
            cursorPick.setOnPreferenceClickListener(preference -> {
                try {
                    mCursorPicker.launch(new String[]{"image/*"});
                } catch (Exception error) {
                    Toast.makeText(context, "无法打开图片选择器：" + error.getMessage(), Toast.LENGTH_LONG).show();
                }
                return true;
            });
        }
        Preference cursorReset = findPreference("hgs_cursor_reset");
        if (cursorReset != null) {
            cursorReset.setOnPreferenceClickListener(preference -> {
                HgsCustomAssets.clearCustomCursor(requireContext());
                if (LauncherPreferences.DEFAULT_PREF != null) {
                    LauncherPreferences.DEFAULT_PREF.edit().putString("hgs_mouse_cursor", "transparent").apply();
                }
                if (cursor != null) {
                    cursor.setValue("transparent");
                    cursor.setSummary("当前：" + HgsThemeManager.cursorName("transparent"));
                }
                Toast.makeText(requireContext(), "已清除自定义指针，恢复透明（基岩触控）", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
        Preference textureEntry = findPreference("hgs_icon_custom_entry");
        if (textureEntry != null) {
            textureEntry.setOnPreferenceClickListener(preference -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("自定义基岩按键贴图")
                        .setMessage("打开「更多功能 → 自定义控制键」，点击任意按键 → 滑到底部「基岩外观」→ 点击「导入图片」，即可从相册选择 PNG/JPG 图片作为按键贴图。\n\n导入的贴图会保存在「我的贴图」中，可以反复使用；启动器内置的按键贴图、Logo、背景、鼠标指针也都可以在设置里替换。")
                        .setPositiveButton("去自定义按键", (dialog, which) -> {
                            startActivity(new Intent(requireContext(), net.kdt.pojavlaunch.CustomControlsActivity.class));
                        })
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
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
        Preference checkUpdate = findPreference("hgs_check_update");
        if (checkUpdate != null) {
            checkUpdate.setSummary("当前版本 " + HgsUpdateManager.currentVersionName(context) + " · 自动检测 GitHub 最新发行版并更新");
            checkUpdate.setOnPreferenceClickListener(preference -> {
                if (getActivity() != null) HgsUpdateManager.checkAndPrompt(getActivity(), false);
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

    private void importLogo(Uri uri) {
        Context appContext = requireContext().getApplicationContext();
        final Context fragmentContext = requireContext();
        PojavApplication.sExecutorService.execute(() -> {
            try {
                HgsCustomAssets.saveLogoFromUri(appContext, uri);
                Activity activity = getActivity();
                if (activity != null) activity.runOnUiThread(() ->
                        Toast.makeText(fragmentContext, "启动器 Logo 已更新，返回主界面即可看到", Toast.LENGTH_LONG).show());
            } catch (Exception error) {
                Activity activity = getActivity();
                if (activity != null) activity.runOnUiThread(() ->
                        Toast.makeText(fragmentContext, "Logo 设置失败：" + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void importCursor(Uri uri) {
        Context appContext = requireContext().getApplicationContext();
        final Context fragmentContext = requireContext();
        PojavApplication.sExecutorService.execute(() -> {
            try {
                HgsCustomAssets.saveCursorFromUri(appContext, uri);
                Activity activity = getActivity();
                if (activity != null) activity.runOnUiThread(() -> {
                    Toast.makeText(fragmentContext, "自定义鼠标指针已应用", Toast.LENGTH_LONG).show();
                    Preference cursor = findPreference("hgs_mouse_cursor");
                    if (cursor instanceof ListPreference) {
                        ((ListPreference) cursor).setValue("custom");
                        cursor.setSummary("当前：" + HgsThemeManager.cursorName("custom"));
                    }
                });
            } catch (Exception error) {
                Activity activity = getActivity();
                if (activity != null) activity.runOnUiThread(() ->
                        Toast.makeText(fragmentContext, "指针设置失败：" + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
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
