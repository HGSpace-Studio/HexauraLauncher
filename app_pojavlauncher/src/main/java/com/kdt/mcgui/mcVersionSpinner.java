package com.kdt.mcgui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import net.kdt.pojavlaunch.HgsProfilesActivity;
import net.kdt.pojavlaunch.HgsUi;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import fr.spse.extended_view.ExtendedTextView;

/**
 * ZL2Plus-style version selector in the home bottom bar.
 * Tapping it opens the new portrait version management screen instead of the old Pojav dropdown.
 */
public class mcVersionSpinner extends ExtendedTextView {
    public mcVersionSpinner(@NonNull Context context) {
        super(context);
        init();
    }
    public mcVersionSpinner(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    public mcVersionSpinner(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void init() {
        HgsUi.applyTheme(getContext());
        setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimensionPixelSize(R.dimen._12ssp));
        setGravity(Gravity.CENTER_VERTICAL);
        int startPadding = getContext().getResources().getDimensionPixelOffset(R.dimen._17sdp);
        int endPadding = getContext().getResources().getDimensionPixelOffset(R.dimen._5sdp);
        setPaddingRelative(startPadding, 0, endPadding, 0);
        setCompoundDrawablePadding(startPadding);
        setTextColor(HgsUi.TEXT);
        setOnClickListener(v -> getContext().startActivity(new Intent(getContext(), HgsProfilesActivity.class)));
        reloadProfiles();
    }

    /** Reload the current profile display from disk. */
    public void reloadProfiles() {
        try {
            HgsUi.applyTheme(getContext());
            setTextColor(HgsUi.TEXT);
            LauncherProfiles.load();
            String key = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, "");
            MinecraftProfile profile = LauncherProfiles.mainProfileJson.profiles.get(key);
            if (profile == null) {
                setText("未选择配置");
            } else {
                String name = (profile.name == null || profile.name.trim().isEmpty()) ? profile.lastVersionId : profile.name;
                String ver = profile.lastVersionId == null ? "" : profile.lastVersionId;
                if (ver == null || ver.isEmpty() || (profile.name != null && profile.name.equals(ver))) {
                    setText(name == null ? "配置" : name);
                } else {
                    setText((name == null ? "配置" : name) + " - " + ver);
                }
            }
            Drawable icon = ContextCompat.getDrawable(getContext(), R.drawable.ic_zl_launcher);
            if (icon != null) {
                icon = DrawableCompat.wrap(icon).mutate();
                DrawableCompat.setTint(icon, HgsUi.GOLD_BRIGHT);
                int size = getContext().getResources().getDimensionPixelSize(R.dimen._32sdp);
                icon.setBounds(0, 0, size, size);
            }
            Drawable existing = getCompoundDrawablesRelative()[2];
            setCompoundDrawablesRelative(icon, null, existing, null);
        } catch (Throwable ignored) {}
    }
}
