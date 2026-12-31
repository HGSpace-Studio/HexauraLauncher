package net.kdt.pojavlaunch.customcontrols;

import android.util.Log;

import net.kdt.pojavlaunch.LwjglGlfwKeycode;
import net.kdt.pojavlaunch.Tools;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Imports Fold Craft Launcher (FCL) and Zalith Launcher 2 (ZL2) control layout JSON
 * into the Pojav/Amethyst v8 layout model.
 */
public final class HgsControlConverter {
    private static final String TAG = "HgsControlConv";
    private static final Map<String, Integer> GLFW_TO_FCL = new HashMap<>();
    private static final Map<Integer, String> FCL_TO_GLFW = new HashMap<>();

    static {
        putKey("GLFW_KEY_UNKNOWN", 240);
        putKey("GLFW_KEY_SPACE", 57);
        putKey("GLFW_KEY_APOSTROPHE", 40);
        putKey("GLFW_KEY_COMMA", 51);
        putKey("GLFW_KEY_MINUS", 12);
        putKey("GLFW_KEY_PERIOD", 52);
        putKey("GLFW_KEY_SLASH", 53);
        putKey("GLFW_KEY_0", 11); putKey("GLFW_KEY_1", 2); putKey("GLFW_KEY_2", 3); putKey("GLFW_KEY_3", 4);
        putKey("GLFW_KEY_4", 5); putKey("GLFW_KEY_5", 6); putKey("GLFW_KEY_6", 7); putKey("GLFW_KEY_7", 8);
        putKey("GLFW_KEY_8", 9); putKey("GLFW_KEY_9", 10);
        putKey("GLFW_KEY_SEMICOLON", 39); putKey("GLFW_KEY_EQUAL", 13);
        putKey("GLFW_KEY_A", 30); putKey("GLFW_KEY_B", 48); putKey("GLFW_KEY_C", 46); putKey("GLFW_KEY_D", 32);
        putKey("GLFW_KEY_E", 18); putKey("GLFW_KEY_F", 33); putKey("GLFW_KEY_G", 34); putKey("GLFW_KEY_H", 35);
        putKey("GLFW_KEY_I", 23); putKey("GLFW_KEY_J", 36); putKey("GLFW_KEY_K", 37); putKey("GLFW_KEY_L", 38);
        putKey("GLFW_KEY_M", 50); putKey("GLFW_KEY_N", 49); putKey("GLFW_KEY_O", 24); putKey("GLFW_KEY_P", 25);
        putKey("GLFW_KEY_Q", 16); putKey("GLFW_KEY_R", 19); putKey("GLFW_KEY_S", 31); putKey("GLFW_KEY_T", 20);
        putKey("GLFW_KEY_U", 22); putKey("GLFW_KEY_V", 47); putKey("GLFW_KEY_W", 17); putKey("GLFW_KEY_X", 45);
        putKey("GLFW_KEY_Y", 21); putKey("GLFW_KEY_Z", 44);
        putKey("GLFW_KEY_LEFT_BRACKET", 26); putKey("GLFW_KEY_RIGHT_BRACKET", 27); putKey("GLFW_KEY_BACKSLASH", 43);
        putKey("GLFW_KEY_GRAVE_ACCENT", 41); putKey("GLFW_KEY_ESCAPE", 1); putKey("GLFW_KEY_ENTER", 28);
        putKey("GLFW_KEY_TAB", 15); putKey("GLFW_KEY_BACKSPACE", 14); putKey("GLFW_KEY_INSERT", 110);
        putKey("GLFW_KEY_DELETE", 111); putKey("GLFW_KEY_RIGHT", 106); putKey("GLFW_KEY_LEFT", 105);
        putKey("GLFW_KEY_DOWN", 108); putKey("GLFW_KEY_UP", 103); putKey("GLFW_KEY_PAGE_UP", 104);
        putKey("GLFW_KEY_PAGE_DOWN", 109); putKey("GLFW_KEY_HOME", 102); putKey("GLFW_KEY_END", 107);
        putKey("GLFW_KEY_CAPS_LOCK", 58); putKey("GLFW_KEY_SCROLL_LOCK", 70); putKey("GLFW_KEY_NUM_LOCK", 69);
        putKey("GLFW_KEY_PRINT_SCREEN", 99); putKey("GLFW_KEY_PAUSE", 119);
        putKey("GLFW_KEY_F1", 59); putKey("GLFW_KEY_F2", 60); putKey("GLFW_KEY_F3", 61); putKey("GLFW_KEY_F4", 62);
        putKey("GLFW_KEY_F5", 63); putKey("GLFW_KEY_F6", 64); putKey("GLFW_KEY_F7", 65); putKey("GLFW_KEY_F8", 66);
        putKey("GLFW_KEY_F9", 67); putKey("GLFW_KEY_F10", 68); putKey("GLFW_KEY_F11", 87); putKey("GLFW_KEY_F12", 88);
        putKey("GLFW_KEY_F13", 183); putKey("GLFW_KEY_F14", 184); putKey("GLFW_KEY_F15", 185); putKey("GLFW_KEY_F16", 186);
        putKey("GLFW_KEY_F17", 187); putKey("GLFW_KEY_F18", 188); putKey("GLFW_KEY_F19", 189); putKey("GLFW_KEY_F20", 190);
        putKey("GLFW_KEY_F21", 191); putKey("GLFW_KEY_F22", 192); putKey("GLFW_KEY_F23", 193); putKey("GLFW_KEY_F24", 194);
        putKey("GLFW_KEY_KP_0", 82); putKey("GLFW_KEY_KP_1", 79); putKey("GLFW_KEY_KP_2", 80); putKey("GLFW_KEY_KP_3", 81);
        putKey("GLFW_KEY_KP_4", 75); putKey("GLFW_KEY_KP_5", 76); putKey("GLFW_KEY_KP_6", 77); putKey("GLFW_KEY_KP_7", 71);
        putKey("GLFW_KEY_KP_8", 72); putKey("GLFW_KEY_KP_9", 73); putKey("GLFW_KEY_KP_DECIMAL", 83);
        putKey("GLFW_KEY_KP_DIVIDE", 98); putKey("GLFW_KEY_KP_MULTIPLY", 55); putKey("GLFW_KEY_KP_SUBTRACT", 74);
        putKey("GLFW_KEY_KP_ADD", 78); putKey("GLFW_KEY_KP_ENTER", 96); putKey("GLFW_KEY_KP_EQUAL", 117);
        putKey("GLFW_KEY_LEFT_SHIFT", 42); putKey("GLFW_KEY_LEFT_CONTROL", 29); putKey("GLFW_KEY_LEFT_ALT", 56);
        putKey("GLFW_KEY_LEFT_SUPER", 125); putKey("GLFW_KEY_RIGHT_SHIFT", 54); putKey("GLFW_KEY_RIGHT_CONTROL", 97);
        putKey("GLFW_KEY_RIGHT_ALT", 100); putKey("GLFW_KEY_RIGHT_SUPER", 126);
    }

    private HgsControlConverter() {}

    private static void putKey(String glfwName, int fclCode) {
        GLFW_TO_FCL.put(glfwName, fclCode);
        FCL_TO_GLFW.put(fclCode, glfwName);
    }

    public static boolean isConvertible(JSONObject root) {
        if (root == null) return false;
        if (root.has("version") && root.has("mControlDataList")) return false;
        if (root.has("layers") && (root.has("editorVersion") || root.has("info"))) return true;
        return root.has("viewGroups") && (root.has("controllerVersion") || root.has("buttonStyles") || root.has("directionStyles"));
    }

    public static JSONObject convertIfNeeded(JSONObject root) throws JSONException {
        if (!isConvertible(root)) return null;
        CustomControls result;
        if (root.has("layers")) result = convertZl2(root);
        else result = convertFcl(root);
        result.version = 8;
        return new JSONObject(Tools.GLOBAL_GSON.toJson(result));
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------
    private static int glfwKey(String name) {
        if (name == null) return LwjglGlfwKeycode.GLFW_KEY_UNKNOWN;
        String key = name.trim();
        String upper = key.toUpperCase(Locale.ROOT);
        if (upper.startsWith("KEY.KEYBOARD.")) {
            String tail = key.substring("key.keyboard.".length());
            if (tail.matches("[0-9]")) key = "GLFW_KEY_" + tail;
            else if (tail.matches("[a-z]")) key = "GLFW_KEY_" + tail.toUpperCase(Locale.ROOT);
            else if (tail.matches("f[0-9]{1,2}")) key = "GLFW_KEY_" + tail.toUpperCase(Locale.ROOT);
            else if (tail.equals("space")) key = "GLFW_KEY_SPACE";
            else if (tail.equals("left.shift")) key = "GLFW_KEY_LEFT_SHIFT";
            else if (tail.equals("right.shift")) key = "GLFW_KEY_RIGHT_SHIFT";
            else if (tail.equals("left.control")) key = "GLFW_KEY_LEFT_CONTROL";
            else if (tail.equals("right.control")) key = "GLFW_KEY_RIGHT_CONTROL";
            else if (tail.equals("left.alt")) key = "GLFW_KEY_LEFT_ALT";
            else if (tail.equals("right.alt")) key = "GLFW_KEY_RIGHT_ALT";
            else if (tail.equals("enter")) key = "GLFW_KEY_ENTER";
            else if (tail.equals("tab")) key = "GLFW_KEY_TAB";
            else if (tail.equals("escape")) key = "GLFW_KEY_ESCAPE";
            else if (tail.equals("backspace")) key = "GLFW_KEY_BACKSPACE";
            else if (tail.equals("delete")) key = "GLFW_KEY_DELETE";
            else if (tail.equals("up")) key = "GLFW_KEY_UP";
            else if (tail.equals("down")) key = "GLFW_KEY_DOWN";
            else if (tail.equals("left")) key = "GLFW_KEY_LEFT";
            else if (tail.equals("right")) key = "GLFW_KEY_RIGHT";
            else key = "GLFW_KEY_" + tail.toUpperCase(Locale.ROOT).replace('.', '_');
        }
        if (key.equals("GLFW_MOUSE_BUTTON_LEFT") || key.equals("GLFW_MOUSE_BUTTON_1")) return ControlData.SPECIALBTN_MOUSEPRI;
        if (key.equals("GLFW_MOUSE_BUTTON_RIGHT") || key.equals("GLFW_MOUSE_BUTTON_2")) return ControlData.SPECIALBTN_MOUSESEC;
        if (key.equals("GLFW_MOUSE_BUTTON_MIDDLE") || key.equals("GLFW_MOUSE_BUTTON_3")) return ControlData.SPECIALBTN_MOUSEMID;
        try {
            Field field = LwjglGlfwKeycode.class.getField(key);
            return (int) field.getShort(null);
        } catch (Throwable ignored) {
            return LwjglGlfwKeycode.GLFW_KEY_UNKNOWN;
        }
    }

    private static int fclKey(int code) {
        switch (code) {
            case 1000: return ControlData.SPECIALBTN_MOUSEPRI;
            case 1001: return ControlData.SPECIALBTN_MOUSEMID;
            case 1002: return ControlData.SPECIALBTN_MOUSESEC;
            case 1003: return ControlData.SPECIALBTN_SCROLLUP;
            case 1004: return ControlData.SPECIALBTN_SCROLLDOWN;
            case 240: return LwjglGlfwKeycode.GLFW_KEY_UNKNOWN;
            default:
                String name = FCL_TO_GLFW.get(code);
                return name == null ? LwjglGlfwKeycode.GLFW_KEY_UNKNOWN : glfwKey(name);
        }
    }

    private static String textOf(JSONObject obj, String key) {
        if (obj == null) return "";
        Object value = obj.opt(key);
        if (value instanceof JSONObject) {
            JSONObject textObj = (JSONObject) value;
            String s = textObj.optString("default", "");
            return s;
        }
        return value == null || value == JSONObject.NULL ? "" : String.valueOf(value);
    }

    private static String posExpr(double ratio) {
        return String.format(Locale.US, "%.6f", Math.max(0.0, Math.min(1.0, ratio))) + " * ${screen_width}";
    }

    private static String posExprY(double ratio) {
        return String.format(Locale.US, "%.6f", Math.max(0.0, Math.min(1.0, ratio))) + " * ${screen_height}";
    }

    private static float screenDpWidth() {
        return Tools.pxToDp(Tools.currentDisplayMetrics.widthPixels);
    }

    private static float screenDpHeight() {
        return Tools.pxToDp(Tools.currentDisplayMetrics.heightPixels);
    }

    private static int[] keycodeArray(List<Integer> keys) {
        int[] result = new int[]{LwjglGlfwKeycode.GLFW_KEY_UNKNOWN, LwjglGlfwKeycode.GLFW_KEY_UNKNOWN,
                LwjglGlfwKeycode.GLFW_KEY_UNKNOWN, LwjglGlfwKeycode.GLFW_KEY_UNKNOWN};
        int count = 0;
        for (Integer key : keys) {
            if (key == null || count >= 4) continue;
            boolean duplicate = false;
            for (int i = 0; i < count; i++) if (result[i] == key) duplicate = true;
            if (!duplicate) result[count++] = key;
        }
        return result;
    }

    private static int unpackColor(JSONObject style, String key, int fallback) {
        if (style == null || !style.has(key)) return fallback;
        try {
            long value = style.optLong(key, fallback);
            int argb = (int) (value >>> 32);
            if (argb != 0 || value == Long.MIN_VALUE || value == 0) return argb;
            return (int) value;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static int applyAlpha(int argb, float alpha) {
        int a = (argb >>> 24) & 0xFF;
        a = Math.max(0, Math.min(255, Math.round(a * alpha)));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    // ---------------------------------------------------------------------
    // Zalith Launcher 2
    // ---------------------------------------------------------------------
    private static CustomControls convertZl2(JSONObject root) throws JSONException {
        CustomControls result = new CustomControls();
        Map<String, Style> styles = new HashMap<>();
        JSONArray styleArray = root.optJSONArray("styles");
        if (styleArray != null) {
            for (int i = 0; i < styleArray.length(); i++) {
                JSONObject s = styleArray.optJSONObject(i);
                if (s == null) continue;
                String uuid = s.optString("uuid", "");
                JSONObject light = s.optJSONObject("lightStyle");
                Style style = new Style();
                if (light != null) {
                    float alpha = (float) light.optDouble("alpha", 1.0);
                    style.bgColor = applyAlpha(unpackColor(light, "backgroundColor", 0x80000000), alpha);
                    style.strokeColor = unpackColor(light, "borderColor", 0xFFFFFFFF);
                    style.strokeWidth = Math.max(0f, (float) light.optDouble("borderWidth", 0.0));
                    JSONObject radius = light.optJSONObject("borderRadius");
                    if (radius != null) {
                        float total = 0f;
                        int count = 0;
                        for (String k : new String[]{"topStart", "topEnd", "bottomEnd", "bottomStart"}) {
                            total += (float) radius.optDouble(k, 0.0);
                            count++;
                        }
                        style.cornerRadius = count == 0 ? 25f : Math.max(0f, Math.min(100f, total / count));
                    } else {
                        style.cornerRadius = 25f;
                    }
                }
                styles.put(uuid, style);
            }
        }
        JSONArray layers = root.optJSONArray("layers");
        if (layers == null) return result;
        for (int li = 0; li < layers.length(); li++) {
            JSONObject layer = layers.optJSONObject(li);
            if (layer == null || layer.optBoolean("hide", false)) continue;
            String layerVisibility = layer.optString("visibilityType", "always");
            JSONArray buttons = layer.optJSONArray("normalButtons");
            if (buttons != null) {
                for (int bi = 0; bi < buttons.length(); bi++) {
                    JSONObject button = buttons.optJSONObject(bi);
                    if (button == null) continue;
                    ControlData control = convertZl2Button(button, layerVisibility, styles);
                    if (control != null) result.mControlDataList.add(control);
                }
            }
            JSONArray textBoxes = layer.optJSONArray("textBoxes");
            if (textBoxes != null) {
                for (int bi = 0; bi < textBoxes.length(); bi++) {
                    JSONObject textBox = textBoxes.optJSONObject(bi);
                    if (textBox == null) continue;
                    ControlData control = convertZl2Button(textBox, layerVisibility, styles);
                    if (control != null) {
                        control.passThruEnabled = true;
                        result.mControlDataList.add(control);
                    }
                }
            }
            JSONArray joysticks = layer.optJSONArray("joystickButtons");
            if (joysticks != null) {
                for (int ji = 0; ji < joysticks.length(); ji++) {
                    JSONObject joy = joysticks.optJSONObject(ji);
                    if (joy == null) continue;
                    ControlJoystickData joystick = convertZl2Joystick(joy, layerVisibility);
                    if (joystick != null) result.mJoystickDataList.add(joystick);
                }
            }
        }
        return result;
    }

    private static ControlData convertZl2Button(JSONObject button, String layerVisibility, Map<String, Style> styles) {
        String name = textOf(button, "text");
        List<Integer> keys = new ArrayList<>();
        JSONArray events = button.optJSONArray("clickEvents");
        if (events != null) {
            for (int i = 0; i < events.length() && keys.size() < 4; i++) {
                JSONObject event = events.optJSONObject(i);
                if (event == null) continue;
                String type = event.optString("type", "");
                String key = event.optString("key", "");
                if ("key".equals(type)) {
                    keys.add(glfwKey(key));
                } else if ("launcher_event".equals(type)) {
                    if (key.contains("switch_ime")) keys.add(ControlData.SPECIALBTN_KEYBOARD);
                    else if (key.contains("switch_menu")) keys.add(ControlData.SPECIALBTN_MENU);
                    else if (key.contains("scroll_up")) keys.add(ControlData.SPECIALBTN_SCROLLUP);
                    else if (key.contains("scroll_down")) keys.add(ControlData.SPECIALBTN_SCROLLDOWN);
                    else keys.add(glfwKey(key));
                } else if ("send_text".equals(type)) {
                    keys.add(ControlData.SPECIALBTN_KEYBOARD);
                }
            }
        }
        boolean decorative = keys.isEmpty();
        if (decorative) keys.add((int) LwjglGlfwKeycode.GLFW_KEY_UNKNOWN);
        String visibility = button.optString("visibilityType", layerVisibility);
        boolean inGame = !("menu".equals(visibility) || "in_menu".equals(visibility));
        boolean inMenu = !"in_game".equals(visibility);

        JSONObject position = button.optJSONObject("position");
        double x = position == null ? 0.5 : position.optDouble("x", 5000.0) / 10000.0;
        double y = position == null ? 0.5 : position.optDouble("y", 5000.0) / 10000.0;
        float widthDp = 48f;
        float heightDp = 48f;
        JSONObject size = button.optJSONObject("buttonSize");
        if (size != null) {
            String sizeType = size.optString("type", "percentage");
            if ("absolute".equals(sizeType) || "dp".equals(sizeType)) {
                widthDp = (float) size.optDouble("widthDp", 50.0);
                heightDp = (float) size.optDouble("heightDp", 50.0);
            } else if ("wrap_content".equals(sizeType)) {
                widthDp = Math.max(36f, name.length() * 10f + 20f);
                heightDp = 40f;
            } else {
                boolean widthByHeight = "screen_height".equals(size.optString("widthReference", "screen_width"));
                boolean heightByWidth = "screen_width".equals(size.optString("heightReference", "screen_height"));
                double wp = size.optDouble("widthPercentage", 500.0) / 10000.0;
                double hp = size.optDouble("heightPercentage", 500.0) / 10000.0;
                widthDp = (float) (wp * (widthByHeight ? screenDpHeight() : screenDpWidth()));
                heightDp = (float) (hp * (heightByWidth ? screenDpWidth() : screenDpHeight()));
            }
        }
        widthDp = clampSize(widthDp);
        heightDp = clampSize(heightDp);
        Style style = styles.get(button.optString("buttonStyle", ""));
        if (style == null) style = new Style();
        ControlData control = new ControlData(name, keycodeArray(keys), posExpr(x), posExprY(y), widthDp, heightDp,
                button.optBoolean("isToggleable", false), 1f, style.bgColor, style.strokeColor,
                style.strokeWidth, style.cornerRadius, inGame, inMenu, false, decorative);
        return control;
    }

    private static ControlJoystickData convertZl2Joystick(JSONObject joy, String layerVisibility) {
        JSONObject position = joy.optJSONObject("position");
        double x = position == null ? 0.1 : position.optDouble("x", 1000.0) / 10000.0;
        double y = position == null ? 0.6 : position.optDouble("y", 6000.0) / 10000.0;
        float sizeDp = 120f;
        String sizeType = joy.optString("sizeType", "percentage");
        if ("dp".equals(sizeType) || "absolute".equals(sizeType)) {
            sizeDp = (float) joy.optDouble("sizeDp", 120.0);
        } else {
            sizeDp = (float) (joy.optDouble("sizePercentage", 2500.0) / 10000.0 * screenDpHeight());
        }
        sizeDp = clampSize(sizeDp);
        ControlJoystickData data = new ControlJoystickData();
        data.name = "Joystick";
        data.dynamicX = posExpr(x);
        data.dynamicY = posExprY(y);
        data.setWidth(Tools.dpToPx(sizeDp));
        data.setHeight(Tools.dpToPx(sizeDp));
        data.opacity = 1f;
        data.bgColor = 0x66000000;
        data.strokeColor = 0xFFFFFFFF;
        data.strokeWidth = 1f;
        data.cornerRadius = 50f;
        data.displayInGame = !("menu".equals(layerVisibility) || "in_menu".equals(layerVisibility));
        data.displayInMenu = !"in_game".equals(layerVisibility);
        data.keycodes = keycodeArray(java.util.Arrays.asList((int) LwjglGlfwKeycode.GLFW_KEY_W, (int) LwjglGlfwKeycode.GLFW_KEY_S,
                (int) LwjglGlfwKeycode.GLFW_KEY_A, (int) LwjglGlfwKeycode.GLFW_KEY_D));
        return data;
    }

    // ---------------------------------------------------------------------
    // Fold Craft Launcher
    // ---------------------------------------------------------------------
    private static CustomControls convertFcl(JSONObject root) throws JSONException {
        CustomControls result = new CustomControls();
        Map<String, Style> styles = new HashMap<>();
        JSONArray styleArray = root.optJSONArray("buttonStyles");
        if (styleArray != null) {
            for (int i = 0; i < styleArray.length(); i++) {
                JSONObject s = styleArray.optJSONObject(i);
                if (s == null) continue;
                Style style = new Style();
                style.bgColor = s.optInt("fillColor", 0x4D000000);
                style.strokeColor = s.optInt("strokeColor", 0xFFFFFFFF);
                style.strokeWidth = Math.max(0f, s.optInt("strokeWidth", 10) / 10f);
                style.cornerRadius = Math.max(0f, Math.min(100f, s.optInt("cornerRadius", 250) / 10f));
                styles.put(s.optString("name", "Default"), style);
            }
        }
        JSONArray groups = root.optJSONArray("viewGroups");
        if (groups == null) return result;
        for (int gi = 0; gi < groups.length(); gi++) {
            JSONObject group = groups.optJSONObject(gi);
            if (group == null) continue;
            if ("INVISIBLE".equalsIgnoreCase(group.optString("visibility", "VISIBLE"))) continue;
            JSONObject viewData = group.optJSONObject("viewData");
            if (viewData == null) continue;
            JSONArray buttons = viewData.optJSONArray("buttonList");
            if (buttons != null) {
                for (int bi = 0; bi < buttons.length(); bi++) {
                    JSONObject button = buttons.optJSONObject(bi);
                    if (button == null) continue;
                    ControlData control = convertFclButton(button, styles);
                    if (control != null) result.mControlDataList.add(control);
                }
            }
            JSONArray directions = viewData.optJSONArray("directionList");
            if (directions != null) {
                for (int di = 0; di < directions.length(); di++) {
                    JSONObject direction = directions.optJSONObject(di);
                    if (direction == null) continue;
                    ControlJoystickData joystick = convertFclJoystick(direction);
                    if (joystick != null) result.mJoystickDataList.add(joystick);
                }
            }
        }
        return result;
    }

    private static ControlData convertFclButton(JSONObject button, Map<String, Style> styles) {
        String name = textOf(button, "text");
        List<Integer> keys = new ArrayList<>();
        JSONObject event = button.optJSONObject("event");
        boolean toggle = false;
        if (event != null) {
            toggle = event.optJSONObject("pressEvent") != null && event.optJSONObject("pressEvent").optBoolean("autoKeep", false);
            for (String eventName : new String[]{"pressEvent", "clickEvent", "doubleClickEvent", "longPressEvent"}) {
                JSONObject eventObj = event.optJSONObject(eventName);
                if (eventObj == null) continue;
                JSONArray keyArray = eventObj.optJSONArray("outputKeycodes");
                if (keyArray != null) {
                    for (int i = 0; i < keyArray.length() && keys.size() < 4; i++) keys.add(fclKey(keyArray.optInt(i)));
                }
                if (eventObj.optBoolean("input", false) || eventObj.optBoolean("quickInput", false)) keys.add(ControlData.SPECIALBTN_KEYBOARD);
                if (eventObj.optBoolean("openMenu", false)) keys.add(ControlData.SPECIALBTN_MENU);
                if (eventObj.optBoolean("switchMouseMode", false) || eventObj.optBoolean("switchTouchMode", false)) keys.add(ControlData.SPECIALBTN_MENU);
            }
        }
        boolean decorative = keys.isEmpty();
        if (decorative) keys.add((int) LwjglGlfwKeycode.GLFW_KEY_UNKNOWN);
        JSONObject baseInfo = button.optJSONObject("baseInfo");
        if (baseInfo == null) baseInfo = new JSONObject();
        double x = baseInfo.optDouble("xPosition", 500.0) / 1000.0;
        double y = baseInfo.optDouble("yPosition", 500.0) / 1000.0;
        float widthDp = 48f;
        float heightDp = 48f;
        String sizeType = baseInfo.optString("sizeType", "PERCENTAGE");
        if ("ABSOLUTE".equals(sizeType)) {
            widthDp = (float) baseInfo.optDouble("absoluteWidth", 50.0);
            heightDp = (float) baseInfo.optDouble("absoluteHeight", 50.0);
        } else {
            JSONObject pw = baseInfo.optJSONObject("percentageWidth");
            JSONObject ph = baseInfo.optJSONObject("percentageHeight");
            double wsize = pw == null ? 50.0 : pw.optDouble("size", 50.0) / 1000.0;
            double hsize = ph == null ? 50.0 : ph.optDouble("size", 50.0) / 1000.0;
            boolean wByHeight = pw != null && "SCREEN_HEIGHT".equalsIgnoreCase(pw.optString("reference", "SCREEN_WIDTH"));
            boolean hByWidth = ph != null && "SCREEN_WIDTH".equalsIgnoreCase(ph.optString("reference", "SCREEN_HEIGHT"));
            widthDp = (float) (wsize * (wByHeight ? screenDpHeight() : screenDpWidth()));
            heightDp = (float) (hsize * (hByWidth ? screenDpWidth() : screenDpHeight()));
        }
        widthDp = clampSize(widthDp);
        heightDp = clampSize(heightDp);
        String visibility = baseInfo.optString("visibilityType", "ALWAYS");
        boolean inGame = !"MENU".equalsIgnoreCase(visibility);
        boolean inMenu = !"IN_GAME".equalsIgnoreCase(visibility);
        Style style = styles.get(button.optString("style", "Default"));
        if (style == null) style = new Style();
        return new ControlData(name, keycodeArray(keys), posExpr(x), posExprY(y), widthDp, heightDp,
                toggle, 1f, style.bgColor, style.strokeColor, style.strokeWidth, style.cornerRadius,
                inGame, inMenu, false, decorative);
    }

    private static ControlJoystickData convertFclJoystick(JSONObject direction) {
        JSONObject baseInfo = direction.optJSONObject("baseInfo");
        if (baseInfo == null) baseInfo = new JSONObject();
        double x = baseInfo.optDouble("xPosition", 100.0) / 1000.0;
        double y = baseInfo.optDouble("yPosition", 600.0) / 1000.0;
        float sizeDp = 120f;
        String sizeType = baseInfo.optString("sizeType", "PERCENTAGE");
        if ("ABSOLUTE".equals(sizeType)) {
            sizeDp = (float) Math.max(baseInfo.optDouble("absoluteWidth", 80.0), baseInfo.optDouble("absoluteHeight", 80.0));
        } else {
            JSONObject pw = baseInfo.optJSONObject("percentageWidth");
            double psize = pw == null ? 200.0 : pw.optDouble("size", 200.0) / 1000.0;
            boolean byHeight = pw != null && "SCREEN_HEIGHT".equalsIgnoreCase(pw.optString("reference", "SCREEN_WIDTH"));
            sizeDp = (float) (psize * (byHeight ? screenDpHeight() : screenDpWidth()));
        }
        sizeDp = clampSize(sizeDp);
        ControlJoystickData data = new ControlJoystickData();
        data.name = "Joystick";
        data.dynamicX = posExpr(x);
        data.dynamicY = posExprY(y);
        data.setWidth(Tools.dpToPx(sizeDp));
        data.setHeight(Tools.dpToPx(sizeDp));
        data.opacity = 1f;
        data.bgColor = 0x66000000;
        data.strokeColor = 0xFFFFFFFF;
        data.strokeWidth = 1f;
        data.cornerRadius = 50f;
        String visibility = baseInfo.optString("visibilityType", "ALWAYS");
        data.displayInGame = !"MENU".equalsIgnoreCase(visibility);
        data.displayInMenu = !"IN_GAME".equalsIgnoreCase(visibility);
        data.keycodes = keycodeArray(java.util.Arrays.asList((int) LwjglGlfwKeycode.GLFW_KEY_W, (int) LwjglGlfwKeycode.GLFW_KEY_S,
                (int) LwjglGlfwKeycode.GLFW_KEY_A, (int) LwjglGlfwKeycode.GLFW_KEY_D));
        return data;
    }

    private static float clampSize(float value) {
        if (!Float.isFinite(value)) return 48f;
        return Math.max(20f, Math.min(260f, value));
    }

    private static final class Style {
        int bgColor = 0x4D000000;
        int strokeColor = 0xFFFFFFFF;
        float strokeWidth = 1f;
        float cornerRadius = 25f;
    }
}
