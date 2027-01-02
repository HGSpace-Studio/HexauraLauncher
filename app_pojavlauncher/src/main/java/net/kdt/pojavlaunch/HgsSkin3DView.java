package net.kdt.pojavlaunch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lightweight software-rendered Minecraft player skin 3D preview.
 * Drag horizontally to rotate, vertically to tilt. Renders classic/slim skins with outer layers.
 */
public class HgsSkin3DView extends View {
    private static final float CAM_DIST = 72f;
    private static final float LIGHT_X = -0.35f, LIGHT_Y = 0.75f, LIGHT_Z = 0.55f;

    private static final class Quad {
        final float[] x = new float[4];
        final float[] y = new float[4];
        final float[] z = new float[4];
        final float[] u = new float[4];
        final float[] v = new float[4];
        float nx, ny, nz;
    }

    private final Paint mBitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Paint mShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShadowCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Bitmap mSkinBitmap;
    private boolean mSlim = false;
    private boolean mUsingDefault = true;
    private int[] mSkinPixels;
    private int mSkinW, mSkinH;
    private List<Quad> mQuads;

    private Bitmap mOutput;
    private int[] mPixels;
    private float[] mDepth;
    private int mOutW, mOutH;
    private boolean mNeedsRender = true;

    private String mUsername = "";
    private int mGeneration = 0;
    private String mLastFetchUser;
    private long mLastFetchTime = 0L;

    private float mYaw = -26f;
    private float mPitch = 8f;
    private float mLastTouchX, mLastTouchY;
    private long mLastTouchTime;
    private float mYawVelocity = 0f;
    private boolean mDragging = false;

    private final float[] mSX = new float[4];
    private final float[] mSY = new float[4];
    private final float[] mSZ = new float[4];

    public HgsSkin3DView(Context context) {
        super(context);
        init(context);
    }

    public HgsSkin3DView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public HgsSkin3DView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context ctx) {
        setFocusable(true);
        setClickable(true);
        mBitmapPaint.setFilterBitmap(false);
        HgsSkinLoader.SkinResult def = HgsSkinLoader.defaultSkin(ctx);
        applySkin(def.bitmap, false, true);
        mShadowPaint.setColor(0x55000000);
        mShadowCorePaint.setColor(0x66000000);
    }

    /** Set the current player's skin username; empty shows the default bundled skin. */
    public void setUsername(String username) {
        String u = username == null ? "" : username.trim();
        if (u.equals(mUsername) && mSkinBitmap != null) return;
        mUsername = u;
        final int gen = ++mGeneration;
        if (u.isEmpty()) {
            HgsSkinLoader.SkinResult def = HgsSkinLoader.defaultSkin(getContext());
            applySkin(def.bitmap, false, true);
            invalidate();
            return;
        }
        HgsSkinLoader.SkinResult cached = HgsSkinLoader.loadCache(getContext(), u);
        if (cached != null) {
            applySkin(cached.bitmap, cached.slim, false);
        } else {
            HgsSkinLoader.SkinResult def = HgsSkinLoader.defaultSkin(getContext());
            applySkin(def.bitmap, false, true);
        }
        invalidate();
        long now = System.currentTimeMillis();
        if (u.equals(mLastFetchUser) && now - mLastFetchTime < 5L * 60L * 1000L) return;
        mLastFetchUser = u;
        mLastFetchTime = now;
        final Context appCtx = getContext().getApplicationContext();
        new Thread(() -> {
            try {
                HgsSkinLoader.SkinResult fetched = HgsSkinLoader.fetch(u);
                HgsSkinLoader.saveCache(appCtx, u, encodePng(fetched.bitmap), fetched.slim);
                post(() -> {
                    if (gen != mGeneration) return;
                    applySkin(fetched.bitmap, fetched.slim, false);
                    invalidate();
                });
            } catch (Throwable ignored) {
                // Keep cached/default skin when the mirror is unreachable or unknown username.
            }
        }, "HgsSkin3D-Fetch").start();
    }

    private static byte[] encodePng(Bitmap bmp) {
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    private void applySkin(Bitmap bmp, boolean slim, boolean isDefault) {
        if (bmp == null) return;
        if (bmp.getWidth() < 64 || bmp.getHeight() < 64) {
            HgsSkinLoader.SkinResult def = HgsSkinLoader.defaultSkin(getContext());
            bmp = def.bitmap;
            slim = false;
            isDefault = true;
        }
        mSkinBitmap = bmp;
        mSlim = slim;
        mUsingDefault = isDefault;
        mSkinW = bmp.getWidth();
        mSkinH = bmp.getHeight();
        mSkinPixels = new int[mSkinW * mSkinH];
        bmp.getPixels(mSkinPixels, 0, mSkinW, 0, 0, mSkinW, mSkinH);
        buildMesh();
        mNeedsRender = true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        int outH = Math.min(480, Math.max(200, h));
        int outW = Math.max(80, Math.round(outH * (w / (float) h)));
        if (outW > 460) {
            float scale = 460f / outW;
            outW = 460;
            outH = Math.max(100, Math.round(outH * scale));
        }
        if (mOutput == null || mOutW != outW || mOutH != outH) {
            mOutW = outW;
            mOutH = outH;
            mOutput = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
            mPixels = new int[outW * outH];
            mDepth = new float[outW * outH];
            mNeedsRender = true;
        }
    }

    private void buildMesh() {
        List<Quad> quads = new ArrayList<>();
        int armW = mSlim ? 3 : 4;
        // Base layer
        addBox(quads, -4f, 4f, 24f, 32f, -4f, 4f, 0, 0, 8, 8, 8, 0f, false);
        addBox(quads, -4f, 4f, 12f, 24f, -2f, 2f, 16, 16, 8, 12, 4, 0f, false);
        addBox(quads, -4f - armW, -4f, 12f, 24f, -2f, 2f, 40, 16, armW, 12, 4, 0f, false);
        addBox(quads, 4f, 4f + armW, 12f, 24f, -2f, 2f, 32, 48, armW, 12, 4, 0f, false);
        addBox(quads, -4f, 0f, 0f, 12f, -2f, 2f, 0, 16, 4, 12, 4, 0f, false);
        addBox(quads, 0f, 4f, 0f, 12f, -2f, 2f, 16, 48, 4, 12, 4, 0f, false);
        // Outer / overlay layer
        addBox(quads, -4f, 4f, 24f, 32f, -4f, 4f, 32, 0, 8, 8, 8, 0.5f, true);
        addBox(quads, -4f, 4f, 12f, 24f, -2f, 2f, 16, 32, 8, 12, 4, 0.25f, true);
        addBox(quads, -4f - armW, -4f, 12f, 24f, -2f, 2f, 40, 32, armW, 12, 4, 0.25f, true);
        addBox(quads, 4f, 4f + armW, 12f, 24f, -2f, 2f, 48, 48, armW, 12, 4, 0.25f, true);
        addBox(quads, -4f, 0f, 0f, 12f, -2f, 2f, 0, 32, 4, 12, 4, 0.25f, true);
        addBox(quads, 0f, 4f, 0f, 12f, -2f, 2f, 0, 48, 4, 12, 4, 0.25f, true);
        mQuads = quads;
    }

    private static void addBox(List<Quad> out, float bx0, float bx1, float by0, float by1,
                               float bz0, float bz1, int texU, int texV, int w, int h, int d,
                               float inflate, boolean overlay) {
        float x0 = bx0 - inflate, x1 = bx1 + inflate;
        float y0 = by0 - inflate, y1 = by1 + inflate;
        float z0 = bz0 - inflate, z1 = bz1 + inflate;
        // Front (+Z)
        addQuad(out,
                new float[]{x0, x1, x1, x0}, new float[]{y1, y1, y0, y0}, new float[]{z1, z1, z1, z1},
                new float[]{texU + d, texU + d + w, texU + d + w, texU + d},
                new float[]{texV + d, texV + d, texV + d + h, texV + d + h},
                0f, 0f, 1f);
        // Back (-Z)
        addQuad(out,
                new float[]{x1, x0, x0, x1}, new float[]{y1, y1, y0, y0}, new float[]{z0, z0, z0, z0},
                new float[]{texU + d + w + d, texU + d + w + d + w, texU + d + w + d + w, texU + d + w + d},
                new float[]{texV + d, texV + d, texV + d + h, texV + d + h},
                0f, 0f, -1f);
        // Right side (player right = -X)
        addQuad(out,
                new float[]{x0, x0, x0, x0}, new float[]{y1, y1, y0, y0}, new float[]{z0, z1, z1, z0},
                new float[]{texU, texU + d, texU + d, texU},
                new float[]{texV + d, texV + d, texV + d + h, texV + d + h},
                -1f, 0f, 0f);
        // Left side (player left = +X)
        addQuad(out,
                new float[]{x1, x1, x1, x1}, new float[]{y1, y1, y0, y0}, new float[]{z1, z0, z0, z1},
                new float[]{texU + d + w, texU + d + w + d, texU + d + w + d, texU + d + w},
                new float[]{texV + d, texV + d, texV + d + h, texV + d + h},
                1f, 0f, 0f);
        // Top (+Y)
        addQuad(out,
                new float[]{x0, x1, x1, x0}, new float[]{y1, y1, y1, y1}, new float[]{z0, z0, z1, z1},
                new float[]{texU + d, texU + d + w, texU + d + w, texU + d},
                new float[]{texV, texV, texV + d, texV + d},
                0f, 1f, 0f);
        // Bottom (-Y)
        addQuad(out,
                new float[]{x1, x0, x0, x1}, new float[]{y0, y0, y0, y0}, new float[]{z0, z0, z1, z1},
                new float[]{texU + d + w, texU + d + w + w, texU + d + w + w, texU + d + w},
                new float[]{texV, texV, texV + d, texV + d},
                0f, -1f, 0f);
    }

    private static void addQuad(List<Quad> out, float[] xs, float[] ys, float[] zs,
                                float[] us, float[] vs, float nx, float ny, float nz) {
        Quad q = new Quad();
        System.arraycopy(xs, 0, q.x, 0, 4);
        System.arraycopy(ys, 0, q.y, 0, 4);
        System.arraycopy(zs, 0, q.z, 0, 4);
        System.arraycopy(us, 0, q.u, 0, 4);
        System.arraycopy(vs, 0, q.v, 0, 4);
        q.nx = nx; q.ny = ny; q.nz = nz;
        out.add(q);
    }

    private void renderModel() {
        if (mQuads == null || mSkinPixels == null || mOutput == null) return;
        Arrays.fill(mPixels, 0);
        Arrays.fill(mDepth, Float.NEGATIVE_INFINITY);
        float yaw = (float) Math.toRadians(mYaw);
        float pitch = (float) Math.toRadians(mPitch);
        float cyaw = (float) Math.cos(yaw), syaw = (float) Math.sin(yaw);
        float cpitch = (float) Math.cos(pitch), spitch = (float) Math.sin(pitch);
        float focal = mOutH * 1.95f;
        float cx = mOutW * 0.5f;
        float cy = mOutH * 0.53f;
        float texScaleX = mSkinW / 64f;
        float texScaleY = mSkinH / 64f;
        for (Quad q : mQuads) {
            // Rotate normal
            float n1y = q.ny * cpitch - q.nz * spitch;
            float n1z = q.ny * spitch + q.nz * cpitch;
            float n2x = q.nx * cyaw + n1z * syaw;
            float n2y = n1y;
            float n2z = -q.nx * syaw + n1z * cyaw;
            float dot = n2x * LIGHT_X + n2y * LIGHT_Y + n2z * LIGHT_Z;
            if (dot < 0f) dot = 0f;
            float shade = 0.72f + 0.36f * Math.min(1.05f, dot);
            if (shade > 1.06f) shade = 1.06f;
            boolean valid = true;
            for (int i = 0; i < 4; i++) {
                float px = q.x[i];
                float py = q.y[i] - 16f;
                float pz = q.z[i];
                float y1 = py * cpitch - pz * spitch;
                float z1 = py * spitch + pz * cpitch;
                float x2 = px * cyaw + z1 * syaw;
                float z2 = -px * syaw + z1 * cyaw;
                float denom = CAM_DIST - z2;
                if (denom < 8f) { valid = false; break; }
                float sc = focal / denom;
                mSX[i] = cx + x2 * sc;
                mSY[i] = cy - y1 * sc;
                mSZ[i] = z2;
            }
            if (!valid) continue;
            drawTriangle(0, 1, 2, q, shade, texScaleX, texScaleY);
            drawTriangle(0, 2, 3, q, shade, texScaleX, texScaleY);
        }
        mOutput.setPixels(mPixels, 0, mOutW, 0, 0, mOutW, mOutH);
    }

    private void drawTriangle(int i0, int i1, int i2, Quad q, float shade, float texScaleX, float texScaleY) {
        float x0 = mSX[i0], y0 = mSY[i0], z0 = mSZ[i0];
        float x1 = mSX[i1], y1 = mSY[i1], z1 = mSZ[i1];
        float x2 = mSX[i2], y2 = mSY[i2], z2 = mSZ[i2];
        float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
        if (area > -0.001f && area < 0.001f) return;
        int minX = (int) Math.floor(Math.min(x0, Math.min(x1, x2)));
        int maxX = (int) Math.ceil(Math.max(x0, Math.max(x1, x2)));
        int minY = (int) Math.floor(Math.min(y0, Math.min(y1, y2)));
        int maxY = (int) Math.ceil(Math.max(y0, Math.max(y1, y2)));
        if (maxX < 0 || maxY < 0 || minX >= mOutW || minY >= mOutH) return;
        if (minX < 0) minX = 0;
        if (minY < 0) minY = 0;
        if (maxX >= mOutW) maxX = mOutW - 1;
        if (maxY >= mOutH) maxY = mOutH - 1;
        float invArea = 1f / area;
        float u0 = q.u[i0] * texScaleX, v0 = q.v[i0] * texScaleY;
        float u1 = q.u[i1] * texScaleX, v1 = q.v[i1] * texScaleY;
        float u2 = q.u[i2] * texScaleX, v2 = q.v[i2] * texScaleY;
        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            int row = y * mOutW;
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;
                float w0 = ((x1 - px) * (y2 - py) - (x2 - px) * (y1 - py)) * invArea;
                float w1 = ((x2 - px) * (y0 - py) - (x0 - px) * (y2 - py)) * invArea;
                float w2 = 1f - w0 - w1;
                if (w0 < 0f || w1 < 0f || w2 < 0f) continue;
                float z = w0 * z0 + w1 * z1 + w2 * z2;
                int idx = row + x;
                if (z <= mDepth[idx] + 0.0005f) continue;
                float u = w0 * u0 + w1 * u1 + w2 * u2;
                float v = w0 * v0 + w1 * v1 + w2 * v2;
                int tx = (int) u;
                int ty = (int) v;
                if (tx < 0) tx = 0; else if (tx >= mSkinW) tx = mSkinW - 1;
                if (ty < 0) ty = 0; else if (ty >= mSkinH) ty = mSkinH - 1;
                int color = mSkinPixels[ty * mSkinW + tx];
                int a = (color >>> 24) & 0xFF;
                if (a == 0) continue;
                int r = (color >> 16) & 0xFF;
                int g = (color >> 8) & 0xFF;
                int b = color & 0xFF;
                r = Math.min(255, Math.round(r * shade));
                g = Math.min(255, Math.round(g * shade));
                b = Math.min(255, Math.round(b * shade));
                int dst = mPixels[idx];
                int da = (dst >>> 24) & 0xFF;
                if (a >= 250 || da == 0) {
                    mPixels[idx] = (a << 24) | (r << 16) | (g << 8) | b;
                } else {
                    float sa = a / 255f;
                    float inv = 1f - sa;
                    int dr = ((dst >> 16) & 0xFF), dg = ((dst >> 8) & 0xFF), db = (dst & 0xFF);
                    int rr = Math.min(255, Math.round(r * sa + dr * inv));
                    int gg = Math.min(255, Math.round(g * sa + dg * inv));
                    int bb = Math.min(255, Math.round(b * sa + db * inv));
                    mPixels[idx] = (0xFF << 24) | (rr << 16) | (gg << 8) | bb;
                }
                mDepth[idx] = z;
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mOutput == null) return;
        if (mNeedsRender) {
            renderModel();
            mNeedsRender = false;
        }
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        // Soft floor shadow under the model.
        float cx = w * 0.5f;
        float cy = h * 0.93f;
        float rx = w * 0.30f, ry = h * 0.055f;
        mShadowPaint.setShader(new RadialGradient(cx, cy, Math.max(rx, 1f), 0x66000000, 0x00000000, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.scale(1f, ry / Math.max(rx, 1f), cx, cy);
        canvas.drawCircle(cx, cy, rx, mShadowPaint);
        canvas.restore();
        canvas.drawOval(cx - rx * 0.55f, cy - ry * 0.35f, cx + rx * 0.55f, cy + ry * 0.35f, mShadowCorePaint);
        canvas.drawBitmap(mOutput, null, new android.graphics.Rect(0, 0, w, h), mBitmapPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float density = getResources().getDisplayMetrics().density;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                mDragging = true;
                mYawVelocity = 0f;
                mLastTouchX = event.getX();
                mLastTouchY = event.getY();
                mLastTouchTime = event.getEventTime();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = (event.getX() - mLastTouchX) / density;
                float dy = (event.getY() - mLastTouchY) / density;
                long dt = Math.max(1L, event.getEventTime() - mLastTouchTime);
                mYaw += dx * 0.48f;
                mPitch += dy * 0.24f;
                if (mPitch < -16f) mPitch = -16f;
                if (mPitch > 24f) mPitch = 24f;
                if (dt > 0) mYawVelocity = (dx * 0.48f) * (16f / dt);
                if (mYawVelocity > 18f) mYawVelocity = 18f;
                if (mYawVelocity < -18f) mYawVelocity = -18f;
                mLastTouchX = event.getX();
                mLastTouchY = event.getY();
                mLastTouchTime = event.getEventTime();
                if (mYaw > 180f) mYaw -= 360f;
                if (mYaw < -180f) mYaw += 360f;
                mNeedsRender = true;
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mDragging = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                if (event.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(mYawVelocity) > 0.25f) {
                    startFling();
                } else {
                    mYawVelocity = 0f;
                }
                if (event.getActionMasked() == MotionEvent.ACTION_UP) performClick();
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void startFling() {
        postOnAnimation(new Runnable() {
            @Override
            public void run() {
                if (mDragging) return;
                mYaw += mYawVelocity;
                mYawVelocity *= 0.90f;
                if (Math.abs(mYawVelocity) < 0.05f) {
                    mYawVelocity = 0f;
                    return;
                }
                if (mYaw > 180f) mYaw -= 360f;
                if (mYaw < -180f) mYaw += 360f;
                mNeedsRender = true;
                invalidate();
                postOnAnimation(this);
            }
        });
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDetachedFromWindow() {
        mGeneration++;
        super.onDetachedFromWindow();
    }
}
