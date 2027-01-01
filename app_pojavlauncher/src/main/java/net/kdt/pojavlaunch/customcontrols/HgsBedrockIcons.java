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

/** New-version Minecraft/Bedrock UI button sprites from TouchController + HGSpace extras. */
public final class HgsBedrockIcons {
    public static final class Entry {
        public final String id;
        public final String label;
        Entry(String id, String label) { this.id = id; this.label = label; }
    }

    private static final String[] IDS = {
            "hgs_blank",
            "hgs_mouse",
            "hgs_keyboard",
            "hgs_settings",
            "new_attack_attack",
            "new_interact_interact",
            "new_interact_interact_empty",
            "new_interact_lock_interact_lock",
            "new_jump_jump",
            "new_jump_jump_horse",
            "new_regression_jump_jump",
            "new_regression_jump_jump_flying",
            "new_sneak_sneak",
            "new_sneak_sneak_horse",
            "new_regression_sneak_sneak",
            "new_regression_sneak_sneak_secret",
            "new_sprint_sprint",
            "new_dpad_up",
            "new_dpad_down",
            "new_dpad_left",
            "new_dpad_right",
            "new_dpad_up_left",
            "new_dpad_up_right",
            "new_dpad_down_left",
            "new_dpad_down_right",
            "new_joystick_pad",
            "new_joystick_stick",
            "new_chat_chat",
            "new_inventory_inventory",
            "new_pickaxe_pickaxe",
            "new_pick_pick",
            "new_use_use",
            "new_emote_emote",
            "new_shield_shield",
            "new_perspective_perspective",
            "new_perspective_perspective_first_person",
            "new_perspective_perspective_third_person_front",
            "new_perspective_perspective_third_person_back",
            "new_hide_hud_hide_hud",
            "new_player_list_player_list",
            "new_function_menu_function_menu",
            "new_pause_pause",
            "new_panorama_panorama",
            "new_screenshot_screenshot",
            "new_debug_screen_debug_screen",
            "new_touchcontroller_config_touchcontroller_config",
            "new_ascend_ascend",
            "new_ascend_ascend_swimming",
            "new_descend_descend",
            "new_descend_descend_swimming",
            "new_regression_ascend_ascend",
            "new_regression_descend_descend",
            "new_dismount_dismount_box",
            "new_dismount_dismount_horse"
    };
    private static final String[] LABELS = {
            "自定义文字",
            "鼠标",
            "键盘",
            "设置",
            "攻击",
            "交互（长条）",
            "交互（空）",
            "锁定交互",
            "跳跃",
            "骑马跳跃",
            "跳跃（旧版）",
            "飞行上升（旧版）",
            "潜行",
            "骑乘潜行",
            "潜行（旧版）",
            "潜行切换（旧版）",
            "疾跑",
            "方向 上 / 前进",
            "方向 下 / 后退",
            "方向 左",
            "方向 右",
            "方向 左上",
            "方向 右上",
            "方向 左下",
            "方向 右下",
            "摇杆底盘",
            "摇杆帽 / 空白",
            "聊天",
            "背包",
            "采集 / 镐",
            "拾取物品",
            "使用",
            "表情",
            "盾牌",
            "视角",
            "第一人称",
            "第三人称正面",
            "第三人称背面",
            "隐藏 HUD",
            "玩家列表",
            "功能菜单",
            "暂停",
            "全景",
            "截图",
            "调试屏幕",
            "触控设置",
            "上升",
            "游泳上升",
            "下降",
            "游泳下降",
            "上升（旧版）",
            "下降（旧版）",
            "下马 / 下船",
            "下马"
    };
    private static final Map<String, Bitmap> CACHE = new HashMap<>();
    private static List<Entry> ENTRIES;

    private HgsBedrockIcons() {}

    /** Map legacy classic_* ids from 1.7.0 to the new-version sprites. */
    public static String normalizeId(String id) {
        if (id == null || id.isEmpty()) return id;
        if (id.startsWith(CLASSIC_PREFIX)) return "new_" + id.substring(CLASSIC_PREFIX.length());
        return id;
    }

    private static final String CLASSIC_PREFIX = "classic_";
    public static final String CUSTOM_PREFIX = "custom:";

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
        if (id.startsWith(CUSTOM_PREFIX)) return "自定义图片";
        id = normalizeId(id);
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return LABELS[i];
        return id;
    }

    public static Bitmap get(Context context, String id, boolean active) {
        if (context == null || id == null || id.isEmpty()) return null;
        if (id.startsWith(CUSTOM_PREFIX)) {
            java.io.File f = net.kdt.pojavlaunch.HgsCustomAssets.iconFile(context, id);
            if (f == null || !f.isFile()) return null;
            String path = f.getAbsolutePath();
            if (CACHE.containsKey(path)) return CACHE.get(path);
            Bitmap custom = null;
            try { custom = android.graphics.BitmapFactory.decodeFile(path); } catch (Throwable ignored) {}
            CACHE.put(path, custom);
            return custom;
        }
        id = normalizeId(id);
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
