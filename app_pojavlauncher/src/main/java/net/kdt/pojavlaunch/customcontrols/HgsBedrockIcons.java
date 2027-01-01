package net.kdt.pojavlaunch.customcontrols;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bedrock-style button sprites (TouchController classic textures + HGSpace extras). */
public final class HgsBedrockIcons {
    public static final class Entry {
        public final String id;
        public final String label;
        Entry(String id, String label) { this.id = id; this.label = label; }
    }

    private static final String[] IDS = {
            "hgs_blank", "hgs_mouse", "hgs_keyboard", "hgs_settings",
            "classic_attack_attack", "classic_interact_interact", "classic_jump_jump",
            "classic_sneak_sneak", "classic_sprint_sprint",
            "classic_dpad_up", "classic_dpad_down", "classic_dpad_left", "classic_dpad_right",
            "classic_chat_chat", "classic_inventory_inventory", "classic_pickaxe_pickaxe",
            "classic_perspective_perspective", "classic_hide_hud_hide_hud",
            "classic_player_list_player_list", "classic_function_menu_function_menu",
            "classic_pause_pause", "classic_ascend_ascend", "classic_descend_descend",
            "classic_debug_screen_debug_screen", "classic_emote_emote",
            "classic_screenshot_screenshot", "classic_touchcontroller_config_touchcontroller_config",
            "classic_use_use", "classic_pick_pick", "classic_joystick_pad"
    };
    private static final String[] LABELS = {
            "空白贴图", "鼠标", "键盘", "设置",
            "攻击", "交互", "跳跃", "潜行", "疾跑",
            "方向上", "方向下", "方向左", "方向右",
            "聊天", "背包", "采集", "视角", "隐藏 HUD", "玩家列表", "功能菜单",
            "暂停", "上升", "下降", "调试屏幕", "表情", "截图", "触控设置",
            "使用", "拾取", "摇杆底盘"
    };
    private static final Map<String, Bitmap> CACHE = new HashMap<>();
    private static List<Entry> ENTRIES;

    private HgsBedrockIcons() {}

    public static List<Entry> entries() {
        if (ENTRIES == null) {
            List<Entry> list = new ArrayList<>();
            for (int i = 0; i < IDS.length; i++) list.add(new Entry(IDS[i], LABELS[i]));
            ENTRIES = list;
        }
        return ENTRIES;
    }

    public static String labelOf(String id) {
        if (id == null || id.isEmpty()) return "纯文字";
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return LABELS[i];
        return id;
    }

    public static Bitmap get(Context context, String id, boolean active) {
        if (context == null || id == null || id.isEmpty()) return null;
        AssetManager am = context.getAssets();
        String path = "hgs_ui/" + id + (active ? "_active" : "") + ".png";
        Bitmap bmp = loadCached(am, path);
        if (bmp == null && active) bmp = loadCached(am, "hgs_ui/" + id + ".png");
        return bmp;
    }

    private static Bitmap loadCached(AssetManager am, String path) {
        if (CACHE.containsKey(path)) return CACHE.get(path);
        Bitmap bmp = null;
        try (InputStream is = am.open(path)) {
            bmp = BitmapFactory.decodeStream(is);
        } catch (IOException ignored) {
        }
        CACHE.put(path, bmp);
        return bmp;
    }
}
