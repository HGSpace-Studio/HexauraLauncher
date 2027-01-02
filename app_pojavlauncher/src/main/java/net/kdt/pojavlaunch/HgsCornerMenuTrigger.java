package net.kdt.pojavlaunch;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.Nullable;

/**
 * Invisible full-screen trigger: tapping the bottom-left corner of the screen (in game and during
 * loading) opens the in-game menu. All other touches pass straight through to controls/game.
 */
public class HgsCornerMenuTrigger extends View {
    private final float mDensity;
    private final int mSlop;
    private float mDownX, mDownY;
    private boolean mTracking;

    public HgsCornerMenuTrigger(Context context) { super(context); mDensity = context.getResources().getDisplayMetrics().density; mSlop = ViewConfiguration.get(context).getScaledTouchSlop(); init(); }
    public HgsCornerMenuTrigger(Context context, @Nullable AttributeSet attrs) { super(context, attrs); mDensity = context.getResources().getDisplayMetrics().density; mSlop = ViewConfiguration.get(context).getScaledTouchSlop(); init(); }

    private void init() {
        setClickable(true);
        setFocusable(false);
        setBackground(null);
    }

    private boolean inCorner(float x, float y) {
        float size = 64f * mDensity;
        return x >= 0 && y >= 0 && x <= size && y >= getHeight() - size;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!inCorner(event.getX(), event.getY())) return false;
                mTracking = true;
                mDownX = event.getX();
                mDownY = event.getY();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (mTracking) {
                    float dx = event.getX() - mDownX, dy = event.getY() - mDownY;
                    if (dx * dx + dy * dy > (float) mSlop * mSlop) mTracking = false;
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (mTracking) {
                    mTracking = false;
                    float dx = event.getX() - mDownX, dy = event.getY() - mDownY;
                    if (dx * dx + dy * dy <= (float) mSlop * mSlop) {
                        performClick();
                        return true;
                    }
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                mTracking = false;
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
