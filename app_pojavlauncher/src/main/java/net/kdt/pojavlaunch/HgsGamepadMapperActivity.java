package net.kdt.pojavlaunch;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import net.kdt.pojavlaunch.fragments.GamepadMapperFragment;

/** New-UI shell hosting the gamepad button mapper fragment. */
public class HgsGamepadMapperActivity extends HgsPortraitActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.tintStatusBar(this);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "手柄按键映射", true, true, false));
        FrameLayout container = new FrameLayout(this);
        container.setId(R.id.gamepad_mapper_container);
        root.addView(container, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.gamepad_mapper_container, new GamepadMapperFragment())
                    .commit();
        }
    }
}
