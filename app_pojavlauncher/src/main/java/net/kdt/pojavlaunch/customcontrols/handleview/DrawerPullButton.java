package net.kdt.pojavlaunch.customcontrols.handleview;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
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
 * freely draggable, and once released it snaps to the nearest screen edge with only half of the
 * ball peeking in (semi-transparent, no outline). Tap opens the drawer menu.
 * Position changes always invalidate both the old and the new parent regions explicitly so no
 * stale ghost trails remain on custom ROMs.
 */
public class DrawerPullButton extends View {
    private final Paint mCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private VectorDrawableCompat mDrawable;
    private final SharedPreferences mPrefs;
    private final float mDensity;
    private final int mTouchSlop;
    private float mDownRawX, mDownRawY, mStartX, mStartY;
    private boolean mDragging;
    private float mVisibleAlpha = 0.52f;
    private ValueAnimator mAnimator;
    private ViewTreeObserver.OnGlobalLayoutListener mLayoutListener;

    public DrawerPullButton(Context context) { super(context); mPrefs = context.getSharedPreferences("hgs_floating", Context.MODE_PRIVATE); mDensity = context.getResources().getDisplayMetrics().density; mTouchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop(); init(); }
    public DrawerPullButton(Context context, @Nullable AttributeSet attrs) { super(context, attrs); mPrefs = context.getSharedPreferences("hgs_floating", Context.MODE_PRIVATE); mDensity = context.getResources().getDisplayMetrics().density; mTouchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop(); init(); }

    private void init() {
        mDrawable = VectorDrawableCompat.create(getContext().getResources(), R.drawable.ic_sharp_settings_24, null);
        if (mDrawable != null) mDrawable.setTint(0xFFF4F1EB);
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
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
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

    private void invalidateRegion(View parent, float x, float y) {
        if (parent == null) return;
        int pad = Math.round(8f * mDensity) + 8;
        parent.invalidate((int) Math.floor(x) - pad, (int) Math.floor(y) - pad,
                (int) Math.ceil(x + getWidth()) + pad, (int) Math.ceil(y + getHeight()) + pad);
    }

    /** Move the view and explicitly repaint both old and new regions of the parent. */
    private void moveTo(float nx, float ny) {
        ViewParent p = getParent();
        View parent = p instanceof View ? (View) p : null;
        float ox = getX(), oy = getY();
        invalidateRegion(parent, ox, oy);
        setX(nx);
        setY(ny);
        invalidate();
        if (parent != null) {
            invalidateRegion(parent, nx, ny);
            parent.invalidate();
        }
    }

    private void animateTo(final float tx, final float ty, long duration, final Runnable endAction) {
        if (mAnimator != null) mAnimator.cancel();
        final float sx = getX(), sy = getY();
        mAnimator = ValueAnimator.ofFloat(0f, 1f);
        mAnimator.setDuration(duration);
        mAnimator.setInterpolator(new DecelerateInterpolator());
        mAnimator.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            moveTo(sx + (tx - sx) * f, sy + (ty - sy) * f);
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (endAction != null) endAction.run();
            }
        });
        mAnimator.start();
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
            animateTo(targetX, targetY, 180, null);
        } else {
            moveTo(targetX, targetY);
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
        animateTo(targetX, targetY, 200, this::savePosition);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f - 0.5f * mDensity;
        // Resting half-hidden state: icon shifts toward the visible half
        ViewParent p = getParent();
        float pw = p instanceof View ? ((View) p).getWidth() : 0;
        float centerX = getX() + w / 2f;
        int dir = 0;
        if (pw > 0 && !mDragging) {
            if (centerX >= pw - 2f * mDensity) dir = 1;
            else if (centerX <= 2f * mDensity) dir = -1;
        }
        int fillAlpha = Math.round(255f * mVisibleAlpha * 0.88f);
        mCirclePaint.setColor(Color.argb(fillAlpha, 18, 16, 14));
        mCirclePaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, r, mCirclePaint);
        if (mDrawable != null) {
            mDrawable.setAlpha(Math.round(255f * Math.min(1f, mVisibleAlpha + 0.18f)));
            float iconCx = cx - dir * w * 0.18f;
            float half = w * (dir != 0 ? 0.19f : 0.22f);
            mDrawable.setBounds((int) (iconCx - half), (int) (cy - half), (int) (iconCx + half), (int) (cy + half));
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
                if (mAnimator != null) mAnimator.cancel();
                mVisibleAlpha = 0.92f;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - mDownRawX;
                float dy = event.getRawY() - mDownRawY;
                if (!mDragging && (Math.abs(dx) > mTouchSlop || Math.abs(dy) > mTouchSlop)) {
                    mDragging = true;
                    if (mAnimator != null) mAnimator.cancel();
                    invalidate();
                }
                if (mDragging) {
                    ViewParent p = getParent();
                    int pw = p instanceof View ? ((View) p).getWidth() : 0;
                    int ph = p instanceof View ? ((View) p).getHeight() : 0;
                    float nx = Math.max(0f, Math.min(pw - getWidth(), mStartX + dx));
                    float ny = Math.max(0f, Math.min(ph - getHeight(), mStartY + dy));
                    moveTo(nx, ny);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (mDragging) {
                    mDragging = false;
                    mVisibleAlpha = 0.52f;
                    invalidate();
                    snapToEdge();
                } else {
                    mVisibleAlpha = 0.52f;
                    invalidate();
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (mDragging) {
                    mDragging = false;
                    mVisibleAlpha = 0.52f;
                    invalidate();
                    snapToEdge();
                } else {
                    mVisibleAlpha = 0.52f;
                    invalidate();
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
