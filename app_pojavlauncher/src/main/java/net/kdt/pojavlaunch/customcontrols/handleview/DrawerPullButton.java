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

/**
 * Tiny ZL2 / Pojav style floating pull handle:
 * freely draggable anywhere, and once released it snaps to the nearest screen edge with only half
 * of the ball peeking in. Tap opens the drawer menu; long idle never blocks the game view.
 */
public class DrawerPullButton extends View {
    private final Paint mBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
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
        if (mDrawable != null) mDrawable.setTint(0xFFF3F0EA);
        mBackgroundPaint.setColor(0xE0161412);
        mRingPaint.setStyle(Paint.Style.STROKE);
        mRingPaint.setStrokeWidth(1.3f * mDensity);
        mRingPaint.setColor(0xCCF0BE62);
        mHaloPaint.setColor(0x22F0BE62);
        setAlpha(0.80f);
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
        int side = mPrefs.getInt("side", mPrefs.getFloat("x", 1f) >= 0.5f ? 1 : 0);
        float yFrac = mPrefs.getFloat("y", 0.24f);
        float cy = Math.max(h / 2f, Math.min(ph - h / 2f, yFrac * ph));
        float targetX = side == 1 ? pw - w / 2f : -w / 2f;
        float targetY = cy - h / 2f;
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
        int side = (getX() + w / 2f) >= pw / 2f ? 1 : 0;
        float yFrac = Math.max(0f, Math.min(1f, (getY() + h / 2f) / ph));
        mPrefs.edit().putInt("side", side).putFloat("x", (float) side).putFloat("y", yFrac).apply();
    }

    private void snapToEdge() {
        ViewParent p = getParent();
        if (!(p instanceof View)) return;
        View parent = (View) p;
        int pw = parent.getWidth(), ph = parent.getHeight();
        int w = getWidth(), h = getHeight();
        if (pw <= 0 || ph <= 0) return;
        int side = (getX() + w / 2f) >= pw / 2f ? 1 : 0;
        float targetX = side == 1 ? pw - w / 2f : -w / 2f;
        float targetY = Math.max(0f, Math.min(ph - h, getY()));
        animate().x(targetX).y(targetY).setDuration(200).setInterpolator(new DecelerateInterpolator())
                .withEndAction(this::savePosition).start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f - 1.5f * mDensity;
        // Detect whether the ball is resting half-hidden against a screen edge
        ViewParent p = getParent();
        float pw = p instanceof View ? ((View) p).getWidth() : 0;
        float centerX = getX() + cxf();
        int dir = 0;
        if (pw > 0 && !mDragging) {
            if (centerX >= pw - 2f * mDensity) dir = 1;
            else if (centerX <= 2f * mDensity) dir = -1;
        }
        // soft halo
        canvas.drawCircle(cx, cy, r + 2.5f * mDensity, mHaloPaint);
        canvas.drawCircle(cx, cy, r, mBackgroundPaint);
        canvas.drawCircle(cx, cy, r, mRingPaint);
        if (mDrawable != null) {
            float iconCx = cx - dir * w * 0.15f;
            float half = w * 0.21f;
            mDrawable.setBounds((int) (iconCx - half), (int) (cy - half), (int) (iconCx + half), (int) (cy + half));
            mDrawable.draw(canvas);
        }
    }

    private float cxf() {
        return getWidth() / 2f;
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
                animate().cancel();
                setAlpha(0.96f);
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - mDownRawX;
                float dy = event.getRawY() - mDownRawY;
                if (!mDragging && (Math.abs(dx) > mTouchSlop || Math.abs(dy) > mTouchSlop)) {
                    mDragging = true;
                    animate().cancel();
                    invalidate();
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
                setAlpha(0.80f);
                if (mDragging) {
                    mDragging = false;
                    snapToEdge();
                } else {
                    performClick();
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                setAlpha(0.80f);
                if (mDragging) {
                    mDragging = false;
                    snapToEdge();
                }
                invalidate();
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
