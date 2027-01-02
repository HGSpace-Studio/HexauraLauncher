package net.kdt.pojavlaunch;

import android.os.Bundle;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;

/** Portrait launcher screens: fullscreen + notch ignored (ZL2Plus style), theme aware. */
public abstract class HgsPortraitActivity extends BaseActivity {
    @Override
    public boolean setFullscreen() {
        boolean fs = true;
        if (LauncherPreferences.DEFAULT_PREF != null) {
            fs = LauncherPreferences.DEFAULT_PREF.getBoolean("hgs_fullscreen_launcher", true);
        }
        return fs;
    }

    @Override
    protected boolean shouldIgnoreNotch() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.applyTheme(this);
        HgsUi.tintStatusBar(this);
    }

    @Override
    public void setContentView(android.view.View view) {
        super.setContentView(view);
        HgsUi.applySafeArea(this);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        HgsUi.applySafeArea(this);
    }
}
