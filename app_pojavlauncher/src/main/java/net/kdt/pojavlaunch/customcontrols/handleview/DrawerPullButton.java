package net.kdt.pojavlaunch.customcontrols.handleview;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.vectordrawable.graphics.drawable.VectorDrawableCompat;

import net.kdt.pojavlaunch.R;

/** Small draggable floating ball that snaps to the screen edge; tap opens the in-game drawer menu. */
public class DrawerPullButton extends View {
    private final Paint mBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private VectorDrawableCompat mDrawable;
    private final SharedPreferences mPrefs;
    private final float mDensity;
    private final int mTouchSlop;
    private float mDownRawX, mDownRawY, mStartX, mStartY;
    private boolean mDragging;
    private ViewTreeObserver.OnGlobalLayoutListener mLayoutListener;

    public DrawerPullButton(Context context) { super(context); mPrefs = context.getSharedPreferences("hgs_floating", Context.MODE_PRIVATE); mDensity = context.getResources().getDisplayMetrics().density; mTouchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop(); init(); }
    public DrawerPullButton(Context context, @Nullable AttributeSet attrs) { super(context, attrs); mPrefs = context.getSharedPreferences("hgs_floating", Context.MODE_PRIVATE); mDensity = context.getResources().getDisplayMetrics().density; mTouchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop(); init(); }

    private void init() {
        mDrawable = VectorDrawableCompat.create(getContext().getResources(), R.drawable.ic_sharp_settings_24, null);
        if (mDrawable != null) mDrawable.setTint(Color.WHITE);
        mBackgroundPaint.setColor(0xB8121212);
        mRingPaint.setStyle(Paint.Style.STROKE);
        mRingPaint.setStrokeWidth(1.6f * mDensity);
        mRingPaint.setColor(0xB3F0BE62);
        setAlpha(0.62f);
        setClickable(true);
        setFocusable(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (mLayoutListener == null) {
            mLayoutListener = () -> applySavedPosition(false);
            getViewTreeObserver().addOnGlobalLayoutListener(mLayoutListener);
        }
        post(() -> applySavedPosition(false));
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mLayoutListener != null && getViewTreeObserver().isAlive()) {
            getViewTreeObserver().removeOnGlobalLayoutListener(mLayoutListener);
        }
        mLayoutListener = null;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        post(() -> applySavedPosition(false));
    }

    private void applySavedPosition(boolean animate) {
        ViewParent p = getParent();
        if (!(p instanceof View)) return;
        View parent = (View) p;
        int pw = parent.getWidth(), ph = parent.getHeight();
        int w = getWidth(), h = getHeight();
        if (pw <= 0 || ph <= 0 || w <= 0 || h <= 0) return;
        float margin = 4f * mDensity;
        float xFrac = mPrefs.getFloat("x", 1f);
        float yFrac = mPrefs.getFloat("y", 0.24f);
        float targetX = xFrac >= 0.5f ? pw - w - margin : margin;
        float targetY = Math.max(margin, Math.min(ph - h - margin, yFrac * (ph - h)));
        if (animate) {
            animate().x(targetX).y(targetY).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
        } else {
            setX(targetX);
            setY(targetY);
        }
    }

    private void savePosition() {
        ViewParent p = getParent();
        if (!(p instanceof View)) return;
        View parent = (View) p;
        int pw = parent.getWidth(), ph = parent.getHeight();
        int w = getWidth(), h = getHeight();
        if (pw <= 0 || ph <= 0) return;
        float xFrac = getX() + w / 2f >= pw / 2f ? 1f : 0f;
        float yFrac = ph - h <= 0 ? 0f : Math.max(0f, Math.min(1f, getY() / (ph - h)));
        mPrefs.edit().putFloat("x", xFrac).putFloat("y", yFrac).apply();
    }

    private void snapToEdge() {
        ViewParent p = getParent();
        if (!(p instanceof View)) return;
        View parent = (View) p;
        int pw = parent.getWidth(), ph = parent.getHeight();
        int w = getWidth(), h = getHeight();
        if (pw <= 0 || ph <= 0) return;
        float margin = 4f * mDensity;
        float targetX = (getX() + w / 2f) >= pw / 2f ? pw - w - margin : margin;
        float targetY = Math.max(margin, Math.min(ph - h - margin, getY()));
        animate().x(targetX).y(targetY).setDuration(200).setInterpolator(new DecelerateInterpolator())
                .withEndAction(this::savePosition).start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f - 2f * mDensity;
        canvas.drawCircle(cx, cy, r, mBackgroundPaint);
        canvas.drawCircle(cx, cy, r, mRingPaint);
        if (mDrawable != null) {
            float pad = w * 0.26f;
            mDrawable.setBounds((int) pad, (int) pad, (int) (w - pad), (int) (h - pad));
            mDrawable.draw(canvas);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDragging = false;
                mDownRawX = event.getRawX();
                mDownRawY = event.getRawY();
                mStartX = getX();
                mStartY = getY();
                setAlpha(0.9f);
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - mDownRawX;
                float dy = event.getRawY() - mDownRawY;
                if (!mDragging && (Math.abs(dx) > mTouchSlop || Math.abs(dy) > mTouchSlop)) {
                    mDragging = true;
                    animate().cancel();
                }
                if (mDragging) {
                    ViewParent p = getParent();
                    int pw = p instanceof View ? ((View) p).getWidth() : 0;
                    int ph = p instanceof View ? ((View) p).getHeight() : 0;
                    float nx = Math.max(0f, Math.min(pw - getWidth(), mStartX + dx));
                    float ny = Math.max(0f, Math.min(ph - getHeight(), mStartY + dy));
                    setX(nx);
                    setY(ny);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                setAlpha(0.62f);
                if (mDragging) {
                    mDragging = false;
                    snapToEdge();
                } else {
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                setAlpha(0.62f);
                if (mDragging) {
                    mDragging = false;
                    snapToEdge();
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
