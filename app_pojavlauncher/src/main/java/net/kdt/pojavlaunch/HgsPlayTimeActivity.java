package net.kdt.pojavlaunch;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.LinkedHashMap;
import java.util.Map;

/** Portrait play-time statistics screen. */
public class HgsPlayTimeActivity extends HgsPortraitActivity {
    private LinearLayout mContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "游戏时长统计", true, true, true));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mContent = HgsUi.contentColumn(this);
        sv.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        mContent.removeAllViews();
        long total = HgsPlayTimeManager.getTotalMillis(this);
        long today = HgsPlayTimeManager.getTodayMillis(this);
        long last = HgsPlayTimeManager.getLastSessionMillis(this);
        int launches = HgsPlayTimeManager.getLaunchCount(this);
        LinearLayout head = HgsUi.section(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView totalLabel = HgsUi.text(this, "累计游戏时长", 13f, HgsUi.MUTED, false);
        head.addView(totalLabel);
        TextView totalVal = HgsUi.text(this, HgsPlayTimeManager.format(total), 30f, HgsUi.GOLD_BRIGHT, true);
        totalVal.setPadding(0, HgsUi.dp(this, 8), 0, HgsUi.dp(this, 10));
        head.addView(totalVal);
        TextView todayRow = HgsUi.text(this, "今日游戏 " + HgsPlayTimeManager.format(today)
                + (last > 0 ? " · 上次 " + HgsPlayTimeManager.formatShort(last) : ""), 13f, HgsUi.TEXT, false);
        head.addView(todayRow);
        TextView sub = HgsUi.text(this, "启动游戏 " + launches + " 次 · 平均每次 " + (launches > 0 ? HgsPlayTimeManager.format(total / launches) : "0 分钟"), 12f, HgsUi.MUTED, false);
        sub.setPadding(0, HgsUi.dp(this, 4), 0, 0);
        head.addView(sub);
        mContent.addView(head);

        LinearLayout note = HgsUi.section(this);
        TextView noteTv = HgsUi.text(this, "仅统计真正进入 Minecraft 游戏后的时间（游戏界面处于前台时累加），不包含在启动器中停留或游戏切到后台的时间。", 12f, HgsUi.MUTED, false);
        noteTv.setLineSpacing(HgsUi.dp(this, 2), 1.12f);
        note.addView(noteTv);
        mContent.addView(note);

        LinkedHashMap<String, Long> profiles = HgsPlayTimeManager.getPerProfile(this);
        LinearLayout list = HgsUi.section(this);
        list.addView(HgsUi.header(this, "按版本 / 配置统计"));
        if (profiles.isEmpty()) {
            list.addView(HgsUi.text(this, "还没有游玩记录，启动游戏后会自动统计。", 13f, HgsUi.MUTED, false));
        } else {
            long max = 1;
            for (Map.Entry<String, Long> e : profiles.entrySet()) max = Math.max(max, e.getValue());
            boolean first = true;
            for (Map.Entry<String, Long> e : profiles.entrySet()) {
                if (!first) list.addView(HgsUi.divider(this));
                first = false;
                LinearLayout row = HgsUi.row(this);
                LinearLayout texts = HgsUi.column(this);
                texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                texts.addView(HgsUi.text(this, e.getKey(), 15f, HgsUi.TEXT, true));
                float frac = Math.max(0.02f, e.getValue() / (float) max);
                LinearLayout track = HgsUi.row(this);
                track.setBackground(HgsUi.round(HgsUi.VARIANT, 0, 6, this, 0));
                track.setWeightSum(1f);
                View barFill = new View(this);
                barFill.setBackground(HgsUi.round(HgsUi.GOLD, 0, 6, this, 0));
                track.addView(barFill, new LinearLayout.LayoutParams(0, HgsUi.dp(this, 6), frac));
                View rest = new View(this);
                track.addView(rest, new LinearLayout.LayoutParams(0, HgsUi.dp(this, 6), Math.max(0f, 1f - frac)));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, HgsUi.dp(this, 6));
                blp.topMargin = HgsUi.dp(this, 6);
                texts.addView(track, blp);
                row.addView(texts);
                TextView val = HgsUi.text(this, HgsPlayTimeManager.format(e.getValue()), 13f, HgsUi.GOLD_BRIGHT, true);
                val.setPadding(HgsUi.dp(this, 10), 0, 0, 0);
                row.addView(val);
                list.addView(row);
            }
        }
        mContent.addView(list);

        LinearLayout resetCard = HgsUi.section(this);
        resetCard.addView(HgsUi.rowButton(this, R.drawable.ic_zl_delete, "重置游戏时长统计", "清空累计时长、启动次数与按版本统计", () ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle("重置游玩统计")
                        .setMessage("确定清空所有游玩时长记录吗？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("重置", (d, w) -> {
                            HgsPlayTimeManager.reset(this);
                            render();
                        }).show()));
        mContent.addView(resetCard);
    }
}
