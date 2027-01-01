package net.kdt.pojavlaunch.customcontrols.handleview;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import net.kdt.pojavlaunch.LwjglGlfwKeycode;
import net.kdt.pojavlaunch.customcontrols.ControlData;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Floating full standard landscape keyboard picker for binding control buttons to keys / mouse. */
public final class HgsKeyPickerDialog {
    public interface Listener {
        void onKeySelected(int keycode, String label);
    }

    private static final Map<Integer, String> VALUE_TO_NAME = new HashMap<>();
    private static final Map<String, Integer> NAME_TO_VALUE = new HashMap<>();

    static {
        try {
            for (Field f : LwjglGlfwKeycode.class.getFields()) {
                if (!f.getName().startsWith("GLFW_KEY_")) continue;
                int val = f.getShort(null);
                if (!VALUE_TO_NAME.containsKey(val) || f.getName().matches("GLFW_KEY_[A-Z0-9]$")) {
                    VALUE_TO_NAME.put(val, fieldToDisplay(f.getName()));
                }
                NAME_TO_VALUE.put(f.getName(), val);
            }
        } catch (Throwable ignored) {
        }
    }

    private static String fieldToDisplay(String field) {
        String n = field.substring("GLFW_KEY_".length());
        if (n.length() == 1) return n;
        switch (n) {
            case "SPACE": return "空格";
            case "ENTER": return "回车";
            case "TAB": return "Tab";
            case "BACKSPACE": return "退格";
            case "ESCAPE": return "Esc";
            case "DELETE": return "Delete";
            case "INSERT": return "Insert";
            case "HOME": return "Home";
            case "END": return "End";
            case "PAGE_UP": return "PageUp";
            case "PAGE_DOWN": return "PageDown";
            case "CAPS_LOCK": return "Caps";
            case "LEFT_SHIFT": return "左Shift";
            case "RIGHT_SHIFT": return "右Shift";
            case "LEFT_CONTROL": return "左Ctrl";
            case "RIGHT_CONTROL": return "右Ctrl";
            case "LEFT_ALT": return "左Alt";
            case "RIGHT_ALT": return "右Alt";
            case "UP": return "↑";
            case "DOWN": return "↓";
            case "LEFT": return "←";
            case "RIGHT": return "→";
            case "MINUS": return "-";
            case "EQUAL": return "=";
            case "LEFT_BRACKET": return "[";
            case "RIGHT_BRACKET": return "]";
            case "BACKSLASH": return "\\";
            case "SEMICOLON": return ";";
            case "APOSTROPHE": return "'";
            case "COMMA": return ",";
            case "PERIOD": return ".";
            case "SLASH": return "/";
            case "GRAVE_ACCENT": return "`";
            default: return n;
        }
    }

    public static String displayName(int keycode) {
        switch (keycode) {
            case ControlData.SPECIALBTN_KEYBOARD: return "键盘开关";
            case ControlData.SPECIALBTN_TOGGLECTRL: return "模式切换";
            case ControlData.SPECIALBTN_MOUSEPRI: return "鼠标左键";
            case ControlData.SPECIALBTN_MOUSESEC: return "鼠标右键";
            case ControlData.SPECIALBTN_MOUSEMID: return "鼠标中键";
            case ControlData.SPECIALBTN_VIRTUALMOUSE: return "鼠标显示";
            case ControlData.SPECIALBTN_SCROLLUP: return "滚轮上";
            case ControlData.SPECIALBTN_SCROLLDOWN: return "滚轮下";
            case ControlData.SPECIALBTN_MENU: return "游戏菜单";
            case ControlData.SPECIALBTN_MOUSEBCK: return "鼠标后退";
            case ControlData.SPECIALBTN_MOUSEFWD: return "鼠标前进";
            case LwjglGlfwKeycode.GLFW_KEY_UNKNOWN: return "未设置";
            default:
                String n = VALUE_TO_NAME.get(keycode);
                return n == null ? ("键 " + keycode) : n;
        }
    }

    private static int key(String name) {
        Integer v = NAME_TO_VALUE.get(name);
        return v == null ? LwjglGlfwKeycode.GLFW_KEY_UNKNOWN : v;
    }

    private static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static Drawable keyBackground(Context ctx, boolean selected, boolean accent) {
        float d = ctx.getResources().getDisplayMetrics().density;
        int color = selected ? 0xFFF0BE62 : (accent ? 0xFF27231E : 0xFF2F2C28);
        int pressed = selected ? 0xFFE2AD4F : 0xFF49443C;
        int stroke = selected ? 0xFFFFFFFF : (accent ? 0xFF7A6440 : 0xFF57524A);
        GradientDrawable normal = new GradientDrawable();
        normal.setCornerRadius(8 * d);
        normal.setColor(color);
        normal.setStroke(Math.max(1, dp(ctx, 1)), stroke);
        GradientDrawable pr = new GradientDrawable();
        pr.setCornerRadius(8 * d);
        pr.setColor(pressed);
        pr.setStroke(Math.max(1, dp(ctx, 1)), stroke);
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed}, pr);
        sl.addState(new int[]{}, normal);
        return sl;
    }

    private static TextView makeKey(Context ctx, String label, boolean selected, float heightDp, float textSp, boolean accent) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setAllCaps(false);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(textSp);
        tv.setTextColor(selected ? 0xFF1B1308 : (accent ? 0xFFF0D9A8 : 0xFFFFFFFF));
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setIncludeFontPadding(false);
        tv.setMinWidth(0);
        tv.setMinimumWidth(0);
        tv.setMinHeight(0);
        tv.setMinimumHeight(0);
        tv.setPadding(dp(ctx, 2), 0, dp(ctx, 2), 0);
        tv.setBackground(keyBackground(ctx, selected, accent));
        tv.setClickable(true);
        tv.setFocusable(false);
        return tv;
    }

    private static void addKey(LinearLayout row, Context ctx, String label, int code, float weight,
                               float heightDp, float textSp, int currentKey, Listener listener, Dialog dialog, boolean accent) {
        TextView tv = makeKey(ctx, label, code == currentKey, heightDp, textSp, accent);
        tv.setOnClickListener(v -> {
            listener.onKeySelected(code, displayName(code));
            dialog.dismiss();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(ctx, heightDp), weight);
        int m = dp(ctx, 2.5f);
        lp.setMargins(m, dp(ctx, 3), m, 0);
        row.addView(tv, lp);
    }

    private static LinearLayout newRow(Context ctx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    public static void show(Context context, int slot, int currentKey, Listener listener) {
        final Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout overlay = new FrameLayout(context);
        overlay.setBackgroundColor(0xB8000000);

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setCornerRadius(dp(context, 22));
        panelBg.setColor(0xFF1C1A17);
        panelBg.setStroke(dp(context, 2), 0xFF6C5838);
        panel.setBackground(panelBg);
        panel.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 10));
        panel.setElevation(dp(context, 14));

        // ---- header: tabs + cancel (no instruction paragraphs)
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tabKeyboard = makeKey(context, "键盘", true, 36, 16f, false);
        TextView tabSpecial = makeKey(context, "鼠标 · 特殊", false, 36, 16f, false);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(context, 36));
        tlp.setMargins(dp(context, 2), 0, dp(context, 2), 0);
        header.addView(tabKeyboard, tlp);
        LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(context, 36));
        tlp2.setMargins(dp(context, 2), 0, dp(context, 2), 0);
        header.addView(tabSpecial, tlp2);

        View spacer = new View(context);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView cancel = makeKey(context, "取消", false, 36, 15f, true);
        cancel.setPadding(dp(context, 16), 0, dp(context, 16), 0);
        cancel.setOnClickListener(v -> dialog.dismiss());
        header.addView(cancel, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(context, 36)));
        panel.addView(header, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // ---- keyboard page
        LinearLayout keyboardPage = new LinearLayout(context);
        keyboardPage.setOrientation(LinearLayout.VERTICAL);
        keyboardPage.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final float MAIN_H = 50f, F_H = 34f, MAIN_TXT = 17f, F_TXT = 12.5f;

        LinearLayout fRow = newRow(context);
        addKey(fRow, context, "Esc", key("GLFW_KEY_ESCAPE"), 1.25f, F_H, F_TXT, currentKey, listener, dialog, false);
        for (int i = 1; i <= 12; i++) {
            addKey(fRow, context, "F" + i, key("GLFW_KEY_F" + i), 1f, F_H, F_TXT, currentKey, listener, dialog, false);
        }
        keyboardPage.addView(fRow);

        LinearLayout numRow = newRow(context);
        String[] numLabels = {"`", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "="};
        String[] numCodes = {"GRAVE_ACCENT", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "MINUS", "EQUAL"};
        for (int i = 0; i < numLabels.length; i++) {
            String nm = numCodes[i];
            String glfw = nm.length() == 1 && Character.isDigit(nm.charAt(0)) ? "GLFW_KEY_" + nm
                    : (nm.equals("GRAVE_ACCENT") ? "GLFW_KEY_GRAVE_ACCENT" : "GLFW_KEY_" + nm);
            addKey(numRow, context, numLabels[i], key(glfw), 1f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        }
        addKey(numRow, context, "⌫", key("GLFW_KEY_BACKSPACE"), 1.8f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        keyboardPage.addView(numRow);

        LinearLayout qRow = newRow(context);
        addKey(qRow, context, "Tab", key("GLFW_KEY_TAB"), 1.35f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        String[] qLabels = {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "[", "]", "\\"};
        String[] qCodes = {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "LEFT_BRACKET", "RIGHT_BRACKET", "BACKSLASH"};
        for (int i = 0; i < qLabels.length; i++) {
            String glfw = qCodes[i].length() == 1 ? "GLFW_KEY_" + qCodes[i] : "GLFW_KEY_" + qCodes[i];
            addKey(qRow, context, qLabels[i], key(glfw), 1f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        }
        keyboardPage.addView(qRow);

        LinearLayout aRow = newRow(context);
        addKey(aRow, context, "Caps", key("GLFW_KEY_CAPS_LOCK"), 1.5f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        String[] aLabels = {"A", "S", "D", "F", "G", "H", "J", "K", "L", ";", "'"};
        String[] aCodes = {"A", "S", "D", "F", "G", "H", "J", "K", "L", "SEMICOLON", "APOSTROPHE"};
        for (int i = 0; i < aLabels.length; i++) {
            addKey(aRow, context, aLabels[i], key("GLFW_KEY_" + aCodes[i]), 1f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        }
        addKey(aRow, context, "回车", key("GLFW_KEY_ENTER"), 1.7f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        keyboardPage.addView(aRow);

        LinearLayout zRow = newRow(context);
        addKey(zRow, context, "Shift", key("GLFW_KEY_LEFT_SHIFT"), 1.7f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        String[] zLabels = {"Z", "X", "C", "V", "B", "N", "M", ",", ".", "/"};
        String[] zCodes = {"Z", "X", "C", "V", "B", "N", "M", "COMMA", "PERIOD", "SLASH"};
        for (int i = 0; i < zLabels.length; i++) {
            addKey(zRow, context, zLabels[i], key("GLFW_KEY_" + zCodes[i]), 1f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        }
        addKey(zRow, context, "Shift", key("GLFW_KEY_RIGHT_SHIFT"), 1.7f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(zRow, context, "↑", key("GLFW_KEY_UP"), 0.9f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        keyboardPage.addView(zRow);

        LinearLayout bRow = newRow(context);
        addKey(bRow, context, "Ctrl", key("GLFW_KEY_LEFT_CONTROL"), 1.2f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "Alt", key("GLFW_KEY_LEFT_ALT"), 1.0f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "空格", key("GLFW_KEY_SPACE"), 4.2f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "Alt", key("GLFW_KEY_RIGHT_ALT"), 1.0f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "Ctrl", key("GLFW_KEY_RIGHT_CONTROL"), 1.2f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "←", key("GLFW_KEY_LEFT"), 0.9f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "↓", key("GLFW_KEY_DOWN"), 0.9f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        addKey(bRow, context, "→", key("GLFW_KEY_RIGHT"), 0.9f, MAIN_H, MAIN_TXT, currentKey, listener, dialog, false);
        keyboardPage.addView(bRow);

        panel.addView(keyboardPage);

        // ---- mouse / special page
        LinearLayout specialPage = new LinearLayout(context);
        specialPage.setOrientation(LinearLayout.VERTICAL);
        specialPage.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        specialPage.setVisibility(View.GONE);

        final float SP_H = 58f, SP_TXT = 18f;
        LinearLayout s1 = newRow(context);
        addKey(s1, context, "鼠标左键", ControlData.SPECIALBTN_MOUSEPRI, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s1, context, "鼠标中键", ControlData.SPECIALBTN_MOUSEMID, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s1, context, "鼠标右键", ControlData.SPECIALBTN_MOUSESEC, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s1, context, "滚轮上", ControlData.SPECIALBTN_SCROLLUP, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        specialPage.addView(s1);

        LinearLayout s2 = newRow(context);
        addKey(s2, context, "滚轮下", ControlData.SPECIALBTN_SCROLLDOWN, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s2, context, "鼠标后退", ControlData.SPECIALBTN_MOUSEBCK, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s2, context, "鼠标前进", ControlData.SPECIALBTN_MOUSEFWD, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        specialPage.addView(s2);

        LinearLayout s3 = newRow(context);
        addKey(s3, context, "键盘开关", ControlData.SPECIALBTN_KEYBOARD, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s3, context, "模式切换", ControlData.SPECIALBTN_TOGGLECTRL, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s3, context, "鼠标显示", ControlData.SPECIALBTN_VIRTUALMOUSE, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        addKey(s3, context, "游戏菜单", ControlData.SPECIALBTN_MENU, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        specialPage.addView(s3);

        LinearLayout s4 = newRow(context);
        addKey(s4, context, "清除映射", LwjglGlfwKeycode.GLFW_KEY_UNKNOWN, 1f, SP_H, SP_TXT, currentKey, listener, dialog, true);
        specialPage.addView(s4);

        panel.addView(specialPage);

        final boolean[] onKeyboard = {true};
        View.OnClickListener tabClick = v -> {
            boolean wantKeyboard = (v == tabKeyboard);
            onKeyboard[0] = wantKeyboard;
            keyboardPage.setVisibility(wantKeyboard ? View.VISIBLE : View.GONE);
            specialPage.setVisibility(wantKeyboard ? View.GONE : View.VISIBLE);
            styleTab(tabKeyboard, wantKeyboard);
            styleTab(tabSpecial, !wantKeyboard);
        };
        tabKeyboard.setOnClickListener(tabClick);
        tabSpecial.setOnClickListener(tabClick);

        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        plp.setMargins(dp(context, 14), dp(context, 6), dp(context, 14), dp(context, 6));
        overlay.addView(panel, plp);
        dialog.setContentView(overlay);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    private static void styleTab(TextView tab, boolean selected) {
        Context ctx = tab.getContext();
        tab.setBackground(keyBackground(ctx, selected, false));
        tab.setTextColor(selected ? 0xFF1B1308 : 0xFFFFFFFF);
    }

    private HgsKeyPickerDialog() {}
}
