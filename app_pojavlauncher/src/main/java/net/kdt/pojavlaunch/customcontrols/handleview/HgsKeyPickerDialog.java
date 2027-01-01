package net.kdt.pojavlaunch.customcontrols.handleview;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import net.kdt.pojavlaunch.LwjglGlfwKeycode;
import net.kdt.pojavlaunch.customcontrols.ControlData;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Standard on-screen keyboard picker for binding control buttons to keyboard/mouse keys. */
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
            case ControlData.SPECIALBTN_TOGGLECTRL: return "切换按键显示";
            case ControlData.SPECIALBTN_MOUSEPRI: return "鼠标左键";
            case ControlData.SPECIALBTN_MOUSESEC: return "鼠标右键";
            case ControlData.SPECIALBTN_MOUSEMID: return "鼠标中键";
            case ControlData.SPECIALBTN_VIRTUALMOUSE: return "虚拟鼠标";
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

    public static void show(Context context, int slot, int currentKey, Listener listener) {
        float d = context.getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int)(14*d), (int)(10*d), (int)(14*d), (int)(8*d));

        TextView tip = new TextView(context);
        tip.setText("键盘映射 · 第 " + (slot + 1) + " 个按键（点击下方键盘，或直接用输入法打字）");
        tip.setTextColor(0xFFF5D9A6);
        tip.setTextSize(14f);
        root.addView(tip);

        EditText input = new EditText(context);
        input.setHint("点这里唤起系统键盘：输入 A / E / F5 / space / shift ...");
        input.setHintTextColor(0xFF888888);
        input.setTextColor(Color.WHITE);
        input.setSingleLine(true);
        input.setTextSize(14f);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        root.addView(input, ilp);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(root);
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("选择按键映射")
                .setView(scroll)
                .setNegativeButton("取消", null)
                .create();

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                String text = s.toString().trim();
                if (text.isEmpty()) return;
                Integer code = parseTypedKey(text);
                if (code != null) {
                    input.setText("");
                    listener.onKeySelected(code, displayName(code));
                    dialog.dismiss();
                }
            }
        });
        input.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        });

        addSection(root, context, "键盘");
        addRow(root, context, new String[][]{
                {"Esc", "GLFW_KEY_ESCAPE"}, {"F1", "GLFW_KEY_F1"}, {"F2", "GLFW_KEY_F2"}, {"F3", "GLFW_KEY_F3"},
                {"F4", "GLFW_KEY_F4"}, {"F5", "GLFW_KEY_F5"}, {"F6", "GLFW_KEY_F6"}, {"F7", "GLFW_KEY_F7"},
                {"F8", "GLFW_KEY_F8"}, {"F9", "GLFW_KEY_F9"}, {"F10", "GLFW_KEY_F10"}, {"F11", "GLFW_KEY_F11"},
                {"F12", "GLFW_KEY_F12"}, {"退格", "GLFW_KEY_BACKSPACE"}
        }, currentKey, listener, dialog);
        addRow(root, context, new String[][]{
                {"Tab", "GLFW_KEY_TAB"}, {"Q", "GLFW_KEY_Q"}, {"W", "GLFW_KEY_W"}, {"E", "GLFW_KEY_E"},
                {"R", "GLFW_KEY_R"}, {"T", "GLFW_KEY_T"}, {"Y", "GLFW_KEY_Y"}, {"U", "GLFW_KEY_U"},
                {"I", "GLFW_KEY_I"}, {"O", "GLFW_KEY_O"}, {"P", "GLFW_KEY_P"}, {"[", "GLFW_KEY_LEFT_BRACKET"},
                {"]", "GLFW_KEY_RIGHT_BRACKET"}, {"\\", "GLFW_KEY_BACKSLASH"}
        }, currentKey, listener, dialog);
        addRow(root, context, new String[][]{
                {"Caps", "GLFW_KEY_CAPS_LOCK"}, {"A", "GLFW_KEY_A"}, {"S", "GLFW_KEY_S"}, {"D", "GLFW_KEY_D"},
                {"F", "GLFW_KEY_F"}, {"G", "GLFW_KEY_G"}, {"H", "GLFW_KEY_H"}, {"J", "GLFW_KEY_J"},
                {"K", "GLFW_KEY_K"}, {"L", "GLFW_KEY_L"}, {";", "GLFW_KEY_SEMICOLON"}, {"'", "GLFW_KEY_APOSTROPHE"},
                {"回车", "GLFW_KEY_ENTER"}
        }, currentKey, listener, dialog);
        addRow(root, context, new String[][]{
                {"左Shift", "GLFW_KEY_LEFT_SHIFT"}, {"Z", "GLFW_KEY_Z"}, {"X", "GLFW_KEY_X"}, {"C", "GLFW_KEY_C"},
                {"V", "GLFW_KEY_V"}, {"B", "GLFW_KEY_B"}, {"N", "GLFW_KEY_N"}, {"M", "GLFW_KEY_M"},
                {",", "GLFW_KEY_COMMA"}, {".", "GLFW_KEY_PERIOD"}, {"/", "GLFW_KEY_SLASH"},
                {"右Shift", "GLFW_KEY_RIGHT_SHIFT"}, {"↑", "GLFW_KEY_UP"}
        }, currentKey, listener, dialog);
        addRow(root, context, new String[][]{
                {"左Ctrl", "GLFW_KEY_LEFT_CONTROL"}, {"左Alt", "GLFW_KEY_LEFT_ALT"}, {"空格", "GLFW_KEY_SPACE"},
                {"右Alt", "GLFW_KEY_RIGHT_ALT"}, {"右Ctrl", "GLFW_KEY_RIGHT_CONTROL"},
                {"←", "GLFW_KEY_LEFT"}, {"↓", "GLFW_KEY_DOWN"}, {"→", "GLFW_KEY_RIGHT"}
        }, currentKey, listener, dialog);
        addRow(root, context, new String[][]{
                {"1", "GLFW_KEY_1"}, {"2", "GLFW_KEY_2"}, {"3", "GLFW_KEY_3"}, {"4", "GLFW_KEY_4"},
                {"5", "GLFW_KEY_5"}, {"6", "GLFW_KEY_6"}, {"7", "GLFW_KEY_7"}, {"8", "GLFW_KEY_8"},
                {"9", "GLFW_KEY_9"}, {"0", "GLFW_KEY_0"}, {"Insert", "GLFW_KEY_INSERT"}, {"Delete", "GLFW_KEY_DELETE"},
                {"Home", "GLFW_KEY_HOME"}, {"End", "GLFW_KEY_END"}, {"PgUp", "GLFW_KEY_PAGE_UP"}, {"PgDn", "GLFW_KEY_PAGE_DOWN"}
        }, currentKey, listener, dialog);

        addSection(root, context, "鼠标");
        addSpecialRow(root, context, new String[][]{
                {"鼠标左键", String.valueOf(ControlData.SPECIALBTN_MOUSEPRI)},
                {"鼠标中键", String.valueOf(ControlData.SPECIALBTN_MOUSEMID)},
                {"鼠标右键", String.valueOf(ControlData.SPECIALBTN_MOUSESEC)},
                {"滚轮上", String.valueOf(ControlData.SPECIALBTN_SCROLLUP)},
                {"滚轮下", String.valueOf(ControlData.SPECIALBTN_SCROLLDOWN)},
                {"后退", String.valueOf(ControlData.SPECIALBTN_MOUSEBCK)},
                {"前进", String.valueOf(ControlData.SPECIALBTN_MOUSEFWD)}
        }, currentKey, listener, dialog);

        addSection(root, context, "特殊功能");
        addSpecialRow(root, context, new String[][]{
                {"键盘开关", String.valueOf(ControlData.SPECIALBTN_KEYBOARD)},
                {"切换按键显示", String.valueOf(ControlData.SPECIALBTN_TOGGLECTRL)},
                {"虚拟鼠标", String.valueOf(ControlData.SPECIALBTN_VIRTUALMOUSE)},
                {"游戏菜单", String.valueOf(ControlData.SPECIALBTN_MENU)},
                {"清除映射", String.valueOf(LwjglGlfwKeycode.GLFW_KEY_UNKNOWN)}
        }, currentKey, listener, dialog);

        dialog.show();
    }

    private static Integer parseTypedKey(String text) {
        String t = text.trim().toLowerCase(Locale.ROOT);
        if (t.length() == 1) {
            char c = t.charAt(0);
            if (c >= 'a' && c <= 'z') { Integer v = NAME_TO_VALUE.get("GLFW_KEY_" + Character.toUpperCase(c)); if (v != null) return v; }
            if (c >= '0' && c <= '9') { Integer v = NAME_TO_VALUE.get("GLFW_KEY_" + c); if (v != null) return v; }
            switch (c) {
                case ' ': return key("GLFW_KEY_SPACE");
                case '-': return key("GLFW_KEY_MINUS");
                case '=': return key("GLFW_KEY_EQUAL");
                case '[': return key("GLFW_KEY_LEFT_BRACKET");
                case ']': return key("GLFW_KEY_RIGHT_BRACKET");
                case '\\': return key("GLFW_KEY_BACKSLASH");
                case ';': return key("GLFW_KEY_SEMICOLON");
                case '\'': return key("GLFW_KEY_APOSTROPHE");
                case ',': return key("GLFW_KEY_COMMA");
                case '.': return key("GLFW_KEY_PERIOD");
                case '/': return key("GLFW_KEY_SLASH");
            }
        }
        String up = t.toUpperCase(Locale.ROOT).replace(' ', '_');
        if (up.equals("ESC")) up = "ESCAPE";
        if (up.equals("回车")) return key("GLFW_KEY_ENTER");
        if (up.equals("空格")) return key("GLFW_KEY_SPACE");
        if (up.equals("退格")) return key("GLFW_KEY_BACKSPACE");
        if (up.equals("SHIFT")) return key("GLFW_KEY_LEFT_SHIFT");
        if (up.equals("CTRL") || up.equals("CONTROL")) return key("GLFW_KEY_LEFT_CONTROL");
        if (up.equals("ALT")) return key("GLFW_KEY_LEFT_ALT");
        Integer v = NAME_TO_VALUE.get("GLFW_KEY_" + up);
        if (v != null) return v;
        return null;
    }

    private static void addSection(LinearLayout root, Context ctx, String title) {
        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(0xFF9FC49B);
        tv.setTextSize(12f);
        float d = ctx.getResources().getDisplayMetrics().density;
        tv.setPadding(0, (int)(8 * d), 0, (int)(3 * d));
        root.addView(tv);
    }

    private static Button makeKeyButton(Context ctx, String label, boolean selected, View.OnClickListener click) {
        float d = ctx.getResources().getDisplayMetrics().density;
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(11f);
        b.setTextColor(selected ? 0xFF1A1208 : 0xFFFFFFFF);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding((int)(5*d), 0, (int)(5*d), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(6 * d);
        bg.setColor(selected ? 0xFFF0BE62 : 0xFF2E2E2E);
        bg.setStroke((int)(1*d), selected ? 0xFFFFFFFF : 0xFF777777);
        b.setBackground(bg);
        b.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, (int)(32 * d)));
        b.setOnClickListener(click);
        return b;
    }

    private static void addRow(LinearLayout root, Context ctx, String[][] keys, int currentKey, Listener listener, AlertDialog dialog) {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] pair : keys) {
            int code = key(pair[1]);
            Button b = makeKeyButton(ctx, pair[0], code == currentKey, v -> {
                listener.onKeySelected(code, displayName(code));
                dialog.dismiss();
            });
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
            lp.setMargins((int)(2*d), (int)(2*d), (int)(2*d), (int)(2*d));
            row.addView(b, lp);
        }
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(row);
        root.addView(hsv);
    }

    private static void addSpecialRow(LinearLayout root, Context ctx, String[][] keys, int currentKey, Listener listener, AlertDialog dialog) {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] pair : keys) {
            int code = Integer.parseInt(pair[1]);
            Button b = makeKeyButton(ctx, pair[0], code == currentKey, v -> {
                listener.onKeySelected(code, displayName(code));
                dialog.dismiss();
            });
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
            lp.setMargins((int)(2*d), (int)(2*d), (int)(2*d), (int)(2*d));
            row.addView(b, lp);
        }
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(row);
        root.addView(hsv);
    }

    private HgsKeyPickerDialog() {}
}
