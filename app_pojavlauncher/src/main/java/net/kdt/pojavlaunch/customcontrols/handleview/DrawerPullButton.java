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
 * Tiny ZL2 / Pojav style floating pull handle, drawn by a transparent full-screen overlay so that
 * no View translation / render-node movement is involved (fixes ghost trails on custom ROMs).
 * It only intercepts touches that land on the ball; every other touch passes straight through.
 * Resting state: half hidden on the nearest left/right edge, semi-transparent, no outline.
 */
public class DrawerPullButton extends View {
    private final Paint mCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private VectorDrawableCompat mDrawable;
    private final SharedPreferences mPrefs;
    private final float mDensity;
    private final int mTouchSlop;
    private float mBallX, mBallY;
    private float mRadius;
    private boolean mPositioned;
    private boolean mDragging;
    private float mVisibleAlpha = 0.52f;
    private int mActivePointerId = -1;
    private float mGrabDx, mGrabDy, mDownX, mDownY;
    private ValueAnimator mAnimator;
    private ViewTreeObserver.OnGlobalLayoutListener mLayoutListener;

    public DrawerPullButton(Context context) { super(context); mPrefs = context.getSharedPreferences("hgs_floating", Context.MODE_PRIVATE); mDensity = context.getResources().getDisplayMetrics().density; mTouchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop(); init(); }
    public DrawerPullButton(Context context, @Nullable AttributeSet attrs) { super(context, attrs); mPrefs = context.getSharedPreferences("hgs_floating", Context.MODE_PRIVATE); mDensity = context.getResources().getDisplayMetrics().density; mTouchSlop = android.view.ViewConfiguration.get(context).getScaledTouchSlop(); init(); }

    private void init() {
        mDrawable = VectorDrawableCompat.create(getContext().getResources(), R.drawable.ic_sharp_settings_24, null);
        if (mDrawable != null) mDrawable.setTint(0xFFF4F1EB);
        setClickable(true);
        setFocusable(false);
        setBackground(null);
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
        cancelAnimator();
        if (mLayoutListener != null && getViewTreeObserver().isAlive()) {
            getViewTreeObserver().removeOnGlobalLayoutListener(mLayoutListener);
        }
        mLayoutListener = null;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mRadius = 15f * mDensity;
        mPositioned = false;
        post(() -> applySavedPosition(false));
    }

    private void cancelAnimator() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
    }

    private int padForInvalidate() {
        return Math.round(mRadius + 8f * mDensity) + 6;
    }

    private void setBallPosition(float nx, float ny) {
        float ox = mBallX, oy = mBallY;
        boolean had = mPositioned;
        mBallX = nx;
        mBallY = ny;
        mPositioned = true;
        invalidate();
        if (had) {
            int pad = padForInvalidate();
            invalidate((int) Math.floor(ox - pad), (int) Math.floor(oy - pad),
                    (int) Math.ceil(ox + pad), (int) Math.ceil(oy + pad));
        }
        int pad = padForInvalidate();
        invalidate((int) Math.floor(nx - pad), (int) Math.floor(ny - pad),
                (int) Math.ceil(nx + pad), (int) Math.ceil(ny + pad));
    }

    private void animateTo(final float tx, final float ty, long duration, final Runnable endAction) {
        cancelAnimator();
        final float sx = mBallX, sy = mBallY;
        mAnimator = ValueAnimator.ofFloat(0f, 1f);
        mAnimator.setDuration(duration);
        mAnimator.setInterpolator(new DecelerateInterpolator());
        mAnimator.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            setBallPosition(sx + (tx - sx) * f, sy + (ty - sy) * f);
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (endAction != null) endAction.run();
            }
        });
        mAnimator.start();
    }

    private float clampY(float cy) {
        float minY = mRadius + 2f * mDensity;
        float maxY = getHeight() - mRadius - 2f * mDensity;
        if (maxY < minY) return getHeight() / 2f;
        return Math.max(minY, Math.min(maxY, cy));
    }

    private void applySavedPosition(boolean animate) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (mRadius <= 0) mRadius = 15f * mDensity;
        int side = mPrefs.getInt("side", mPrefs.getFloat("x", 1f) >= 0.5f ? 1 : 0);
        float yFrac = mPrefs.getFloat("y", 0.24f);
        float targetX = side == 1 ? w : 0f;
        float targetY = clampY(yFrac * h);
        if (animate && mPositioned) {
            animateTo(targetX, targetY, 180, null);
        } else {
            setBallPosition(targetX, targetY);
        }
    }

    private void savePosition() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        int side = mBallX >= w / 2f ? 1 : 0;
        float yFrac = Math.max(0f, Math.min(1f, mBallY / h));
        mPrefs.edit().putInt("side", side).putFloat("x", (float) side).putFloat("y", yFrac).apply();
    }

    private void snapToEdge() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        int side = mBallX >= w / 2f ? 1 : 0;
        float targetX = side == 1 ? w : 0f;
        float targetY = clampY(mBallY);
        animateTo(targetX, targetY, 200, this::savePosition);
    }

    private boolean hitBall(float x, float y) {
        if (!mPositioned) return false;
        float dx = x - mBallX, dy = y - mBallY;
        float hitR = mRadius + 10f * mDensity;
        return dx * dx + dy * dy <= hitR * hitR;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!mPositioned || getWidth() <= 0 || getHeight() <= 0) return;
        float w = getWidth();
        float r = mRadius;
        int dir = 0;
        if (!mDragging) {
            if (mBallX <= 2f * mDensity) dir = -1;
            else if (mBallX >= w - 2f * mDensity) dir = 1;
        }
        int fillAlpha = Math.round(255f * mVisibleAlpha * 0.88f);
        mCirclePaint.setColor(Color.argb(fillAlpha, 18, 16, 14));
        mCirclePaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(mBallX, mBallY, r, mCirclePaint);
        if (mDrawable != null) {
            mDrawable.setAlpha(Math.round(255f * Math.min(1f, mVisibleAlpha + 0.18f)));
            float iconCx = mBallX - dir * r * 0.42f;
            float half = r * (dir != 0 ? 0.56f : 0.66f);
            mDrawable.setBounds((int) (iconCx - half), (int) (mBallY - half),
                    (int) (iconCx + half), (int) (mBallY + half));
            mDrawable.draw(canvas);
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) post(() -> applySavedPosition(false));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!hitBall(event.getX(), event.getY())) return false;
                mDragging = false;
                mActivePointerId = event.getPointerId(0);
                mDownX = event.getX();
                mDownY = event.getY();
                mGrabDx = event.getX() - mBallX;
                mGrabDy = event.getY() - mBallY;
                cancelAnimator();
                mVisibleAlpha = 0.92f;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                int idx = event.findPointerIndex(mActivePointerId);
                if (idx < 0) return true;
                float x = event.getX(idx), y = event.getY(idx);
                if (!mDragging) {
                    float dx = x - mDownX, dy = y - mDownY;
                    if (dx * dx + dy * dy > (float) mTouchSlop * mTouchSlop) {
                        mDragging = true;
                        cancelAnimator();
                    }
                }
                if (mDragging) {
                    float nx = Math.max(mRadius, Math.min(getWidth() - mRadius, x - mGrabDx));
                    float ny = clampY(y - mGrabDy);
                    setBallPosition(nx, ny);
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) == mActivePointerId) {
                    mActivePointerId = event.getPointerId(event.getActionIndex() == 0 ? 1 : 0);
                }
                return true;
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
                mActivePointerId = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                mActivePointerId = -1;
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
