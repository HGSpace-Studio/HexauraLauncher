package net.kdt.pojavlaunch;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

/** Hosts legacy PreferenceFragment screens (Java runtime manager, full advanced settings, etc). */
public class HgsLegacyPrefActivity extends HgsPortraitActivity {
    public static final String EXTRA_FRAGMENT = "fragment";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.tintStatusBar(this);
        String cls = getIntent().getStringExtra(EXTRA_FRAGMENT);
        Fragment fragment = null;
        try {
            Class<?> c = Class.forName(cls);
            fragment = (Fragment) c.getDeclaredConstructor().newInstance();
        } catch (Throwable t) {
            finish();
            return;
        }
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction().replace(android.R.id.content, fragment).commit();
        }
    }
}
