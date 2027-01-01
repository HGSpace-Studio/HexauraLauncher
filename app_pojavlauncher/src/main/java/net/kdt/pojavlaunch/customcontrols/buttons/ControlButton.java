package net.kdt.pojavlaunch.customcontrols.buttons;

import static net.kdt.pojavlaunch.LwjglGlfwKeycode.GLFW_KEY_UNKNOWN;
import static org.lwjgl.glfw.CallbackBridge.sendKeyPress;
import static org.lwjgl.glfw.CallbackBridge.sendMouseButton;

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import net.kdt.pojavlaunch.EfficientAndroidLWJGLKeycode;
import net.kdt.pojavlaunch.LwjglGlfwKeycode;
import net.kdt.pojavlaunch.MainActivity;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.customcontrols.ControlData;
import net.kdt.pojavlaunch.customcontrols.ControlLayout;
import net.kdt.pojavlaunch.customcontrols.HgsBedrockIcons;
import net.kdt.pojavlaunch.customcontrols.handleview.EditControlSideDialog;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;

import org.lwjgl.glfw.CallbackBridge;

@SuppressLint({"ViewConstructor", "AppCompatCustomView"})
public class ControlButton extends TextView implements ControlInterface {
    private final Paint mRectPaint = new Paint();
    private final Paint mBitmapPaint = new Paint();
    private final Paint mCaptionBgPaint = new Paint();
    private final Paint mCaptionTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mCaptionShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected ControlData mProperties;
    private final ControlLayout mControlLayout;

    /* Cache value from the ControlData radius for drawing purposes */
    private float mComputedRadius;

    protected boolean mIsToggled = false;
    protected boolean mIsPointerOutOfBounds = false;

    public ControlButton(ControlLayout layout, ControlData properties) {
        super(layout.getContext());
        mControlLayout = layout;
        setGravity(Gravity.CENTER);
        setAllCaps(LauncherPreferences.PREF_BUTTON_ALL_CAPS);
        setTextColor(Color.WHITE);
        setPadding(4, 4, 4, 4);
        setTextSize(14); // Nullify the default size setting
        setOutlineProvider(null); // Disable shadow casting, removing one drawing pass

        //setOnLongClickListener(this);

        //When a button is created, the width/height has yet to be processed to fit the scaling.
        setProperties(preProcessProperties(properties, layout));

        mBitmapPaint.setFilterBitmap(false);
        mBitmapPaint.setAntiAlias(false);
        mCaptionBgPaint.setColor(0x99000000);
        mCaptionTextPaint.setColor(Color.WHITE);
        mCaptionTextPaint.setTextAlign(Paint.Align.LEFT);
        mCaptionShadowPaint.setColor(0xCC000000);
        mCaptionShadowPaint.setTextAlign(Paint.Align.LEFT);

        injectBehaviors();
    }

    @Override
    public View getControlView() {return this;}

    public ControlData getProperties() {
        return mProperties;
    }

    public void setProperties(ControlData properties, boolean changePos) {
        mProperties = properties;
        ControlInterface.super.setProperties(properties, changePos);
        mComputedRadius = ControlInterface.super.computeCornerRadius(mProperties.cornerRadius);

        if (mProperties.isToggle) {
            //For the toggle layer
            final TypedValue value = new TypedValue();
            getContext().getTheme().resolveAttribute(R.attr.colorAccent, value, true);
            mRectPaint.setColor(value.data);
            mRectPaint.setAlpha(128);
        } else {
            mRectPaint.setColor(Color.WHITE);
            mRectPaint.setAlpha(60);
        }

        if (mProperties.hgsIcon != null && !mProperties.hgsIcon.isEmpty()) {
            setText("");
        } else {
            setText(properties.name);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        String icon = mProperties.hgsIcon;
        if (icon != null && !icon.isEmpty()) {
            drawBedrockButton(canvas, icon);
            return;
        }
        super.onDraw(canvas);
        if (mIsToggled || (!mProperties.isToggle && isActivated()))
            canvas.drawRoundRect(0, 0, getWidth(), getHeight(), mComputedRadius, mComputedRadius, mRectPaint);
    }

    private void drawBedrockButton(Canvas canvas, String icon) {
        boolean active = mIsToggled || (!mProperties.isToggle && isActivated());
        Bitmap bmp = HgsBedrockIcons.get(getContext(), icon, active);
        int w = getWidth(), h = getHeight();
        if (bmp != null) {
            float scale = Math.min((float) w / bmp.getWidth(), (float) h / bmp.getHeight());
            float dw = bmp.getWidth() * scale;
            float dh = bmp.getHeight() * scale;
            float dx = (w - dw) / 2f;
            float dy = (h - dh) / 2f;
            canvas.drawBitmap(bmp, null, new RectF(dx, dy, dx + dw, dy + dh), mBitmapPaint);
        }
        // Presets with their own Bedrock glyph need no text. Only user-made / blank buttons show a label,
        // and the label is drawn inside the button itself instead of a caption strip underneath.
        String norm = HgsBedrockIcons.normalizeId(icon);
        boolean customLabel = "hgs_blank".equals(norm);
        String label = mProperties.name == null ? "" : mProperties.name.trim();
        if (customLabel && !label.isEmpty()) {
            float density = getResources().getDisplayMetrics().scaledDensity;
            mCaptionTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
            mCaptionShadowPaint.setTypeface(Typeface.DEFAULT_BOLD);
            mCaptionTextPaint.setTextAlign(Paint.Align.CENTER);
            mCaptionShadowPaint.setTextAlign(Paint.Align.CENTER);
            float size = Math.min(15f * density, Math.max(10f * density, h * 0.30f));
            mCaptionTextPaint.setTextSize(size);
            mCaptionShadowPaint.setTextSize(size);
            float maxTextW = Math.max(8f, w * 0.84f);
            while (mCaptionTextPaint.measureText(label) > maxTextW && size > 8f * density) {
                size -= 1f * density;
                mCaptionTextPaint.setTextSize(size);
                mCaptionShadowPaint.setTextSize(size);
            }
            if (mCaptionTextPaint.measureText(label) > w) {
                label = label.substring(0, Math.max(1, label.length() - 1)) + "…";
            }
            float tx = w / 2f;
            float ty = h / 2f - (mCaptionTextPaint.descent() + mCaptionTextPaint.ascent()) / 2f;
            mCaptionShadowPaint.setStyle(Paint.Style.FILL);
            canvas.drawText(label, tx + 1f, ty + 1.5f, mCaptionShadowPaint);
            // soft outline for readability over the plate texture
            mCaptionShadowPaint.setStyle(Paint.Style.STROKE);
            mCaptionShadowPaint.setStrokeWidth(Math.max(2f, size * 0.12f));
            mCaptionShadowPaint.setColor(0xCC000000);
            canvas.drawText(label, tx, ty, mCaptionShadowPaint);
            mCaptionShadowPaint.setStyle(Paint.Style.FILL);
            mCaptionShadowPaint.setColor(0xCC000000);
            canvas.drawText(label, tx, ty, mCaptionTextPaint);
        }
        if (active) {
            float radius = Math.max(8f, h * 0.12f);
            canvas.drawRoundRect(0, 0, w, h, radius, radius, mRectPaint);
        }
    }


    public void loadEditValues(EditControlSideDialog editControlPopup){
        editControlPopup.loadValues(getProperties());
    }

    /** Add another instance of the ControlButton to the parent layout */
    public void cloneButton(){
        ControlData cloneData = new ControlData(getProperties());
        cloneData.dynamicX = "0.5 * ${screen_width}";
        cloneData.dynamicY = "0.5 * ${screen_height}";
        ((ControlLayout) getParent()).addControlButton(cloneData);
    }

    /** Remove any trace of this button from the layout */
    public void removeButton() {
        getControlLayoutParent().getLayout().mControlDataList.remove(getProperties());
        getControlLayoutParent().removeView(this);
    }


    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()){
            case MotionEvent.ACTION_MOVE:
                //Send the event to be taken as a mouse action
                if(getProperties().passThruEnabled && CallbackBridge.isGrabbing()){
                    View gameSurface = getControlLayoutParent().getGameSurface();
                    if(gameSurface != null) gameSurface.dispatchTouchEvent(event);
                }

                //If out of bounds
                if(event.getX() < getControlView().getLeft() || event.getX() > getControlView().getRight() ||
                        event.getY() < getControlView().getTop()  || event.getY() > getControlView().getBottom()){
                    if(getProperties().isSwipeable && !mIsPointerOutOfBounds){
                        //Remove keys
                        if(!triggerToggle()) {
                            sendKeyPresses(false);
                        }
                    }
                    mIsPointerOutOfBounds = true;
                    getControlLayoutParent().onTouch(this, event);
                    break;
                }

                //Else if we now are in bounds
                if(mIsPointerOutOfBounds) {
                    getControlLayoutParent().onTouch(this, event);
                    //RE-press the button
                    if(getProperties().isSwipeable && !getProperties().isToggle){
                        sendKeyPresses(true);
                    }
                }
                mIsPointerOutOfBounds = false;
                break;

            case MotionEvent.ACTION_DOWN: // 0
            case MotionEvent.ACTION_POINTER_DOWN: // 5
                if(!getProperties().isToggle){
                    sendKeyPresses(true);
                }
                break;

            case MotionEvent.ACTION_UP: // 1
            case MotionEvent.ACTION_CANCEL: // 3
            case MotionEvent.ACTION_POINTER_UP: // 6
                if(getProperties().passThruEnabled){
                    View gameSurface = getControlLayoutParent().getGameSurface();
                    if(gameSurface != null) gameSurface.dispatchTouchEvent(event);
                }
                if(mIsPointerOutOfBounds) getControlLayoutParent().onTouch(this, event);
                mIsPointerOutOfBounds = false;

                if(!triggerToggle()) {
                    sendKeyPresses(false);
                }
                break;

            default:
                return false;
        }

        return super.onTouchEvent(event);
    }



    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean triggerToggle(){
        //returns true a the toggle system is triggered
        if(mProperties.isToggle){
            mIsToggled = !mIsToggled;
            invalidate();
            sendKeyPresses(mIsToggled);
            return true;
        }
        return false;
    }

    public void sendKeyPresses(boolean isDown){
        setActivated(isDown);
        for(int keycode : mProperties.keycodes){
            if(keycode >= GLFW_KEY_UNKNOWN){
                sendKeyPress(keycode, EfficientAndroidLWJGLKeycode.getLwjglChar(keycode), CallbackBridge.getCurrentMods(), isDown);
                CallbackBridge.setModifiers(keycode, isDown);
            }else{
                Log.i("punjabilauncher", "sendSpecialKey("+keycode+","+isDown+")");
                sendSpecialKey(keycode, isDown);
            }
        }
    }

    private void sendSpecialKey(int keycode, boolean isDown){
        switch (keycode) {
            case ControlData.SPECIALBTN_KEYBOARD:
                if(isDown) MainActivity.switchKeyboardState();
                break;

            case ControlData.SPECIALBTN_TOGGLECTRL:
                if(isDown)getControlLayoutParent().toggleControlVisible();
                break;

            case ControlData.SPECIALBTN_VIRTUALMOUSE:
                if(isDown) MainActivity.toggleMouse(getContext());
                break;

            case ControlData.SPECIALBTN_MOUSEPRI:
                sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT, isDown);
                break;

            case ControlData.SPECIALBTN_MOUSEMID:
                sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_MIDDLE, isDown);
                break;

            case ControlData.SPECIALBTN_MOUSESEC:
                sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT, isDown);
                break;

            case ControlData.SPECIALBTN_SCROLLDOWN:
                if (!isDown) CallbackBridge.sendScroll(0, 1f);
                break;

            case ControlData.SPECIALBTN_SCROLLUP:
                if (!isDown) CallbackBridge.sendScroll(0, -1f);
                break;

            case ControlData.SPECIALBTN_MENU:
                mControlLayout.notifyAppMenu();
                break;

            case ControlData.SPECIALBTN_MOUSEBCK:
                sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_4, isDown);
                break;

            case ControlData.SPECIALBTN_MOUSEFWD:
                sendMouseButton(LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_5, isDown);
                break;

            default:
                Toast.makeText(getContext(), R.string.error_key_unsupported, Toast.LENGTH_LONG).show();
                break;
        }
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
