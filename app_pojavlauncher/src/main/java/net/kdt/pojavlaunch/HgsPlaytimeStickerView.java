package net.kdt.pojavlaunch;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import net.kdt.pojavlaunch.value.MinecraftAccount;

import java.util.Calendar;

/** Theme-aware taped "sticker" note on the home screen: greeting + play-time summary. */
public class HgsPlaytimeStickerView extends FrameLayout {
    private LinearLayout mCard;
    private ImageView mGreetIcon;
    private ViewGroup mTape;
    private TextView mGreeting, mMood, mTotal, mMeta, mAction;

    public HgsPlaytimeStickerView(Context context) {
        super(context);
        init(context);
    }

    public HgsPlaytimeStickerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public HgsPlaytimeStickerView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private static int mix(int c1, int c2, float ratio) {
        int r = Math.round(Color.red(c1) * (1 - ratio) + Color.red(c2) * ratio);
        int g = Math.round(Color.green(c1) * (1 - ratio) + Color.green(c2) * ratio);
        int b = Math.round(Color.blue(c1) * (1 - ratio) + Color.blue(c2) * ratio);
        return Color.rgb(r, g, b);
    }

    private void init(Context ctx) {
        setClipChildren(false);
        setClipToPadding(false);
        setPadding(0, HgsUi.dp(ctx, 10), 0, HgsUi.dp(ctx, 2));

        mCard = new LinearLayout(ctx);
        mCard.setOrientation(LinearLayout.VERTICAL);
        mCard.setClickable(true);
        mCard.setFocusable(true);
        mCard.setElevation(HgsUi.dp(ctx, 3));
        mCard.setPadding(HgsUi.dp(ctx, 16), HgsUi.dp(ctx, 15), HgsUi.dp(ctx, 16), HgsUi.dp(ctx, 13));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = HgsUi.dp(ctx, 8);
        addView(mCard, clp);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        mGreetIcon = HgsUi.icon(ctx, R.drawable.ic_zl_sun, 0);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(HgsUi.dp(ctx, 26), HgsUi.dp(ctx, 26));
        ilp.setMarginEnd(HgsUi.dp(ctx, 11));
        top.addView(mGreetIcon, ilp);

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mGreeting = HgsUi.text(ctx, "", 18f, HgsUi.TEXT, true);
        mGreeting.setSingleLine(true);
        mGreeting.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(mGreeting);
        mMood = HgsUi.text(ctx, "", 11.5f, HgsUi.MUTED, false);
        mMood.setPadding(0, HgsUi.dp(ctx, 3), 0, 0);
        texts.addView(mMood);
        top.addView(texts);
        mCard.addView(top);

        mCard.addView(HgsUi.divider(ctx));

        LinearLayout statRow = new LinearLayout(ctx);
        statRow.setOrientation(LinearLayout.HORIZONTAL);
        statRow.setGravity(Gravity.CENTER_VERTICAL);
        mTotal = HgsUi.text(ctx, "", 15f, HgsUi.TEXT, true);
        mTotal.setSingleLine(true);
        mTotal.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mTotal.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        statRow.addView(mTotal);
        mAction = HgsUi.text(ctx, "查看统计 ›", 12.5f, HgsUi.GOLD_BRIGHT, true);
        statRow.addView(mAction);
        mCard.addView(statRow);

        mMeta = HgsUi.text(ctx, "", 11.5f, HgsUi.MUTED, false);
        mMeta.setPadding(0, HgsUi.dp(ctx, 5), 0, 0);
        mCard.addView(mMeta);

        // Washi tape decor pinned across the top edge
        mTape = new FrameLayout(ctx);
        mTape.setRotation(-3.2f);
        GradientDrawable tapeBg = new GradientDrawable();
        tapeBg.setShape(GradientDrawable.RECTANGLE);
        tapeBg.setCornerRadius(HgsUi.dp(ctx, 3));
        mTape.setBackground(tapeBg);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(HgsUi.dp(ctx, 70), HgsUi.dp(ctx, 18), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        tlp.topMargin = HgsUi.dp(ctx, 1);
        addView(mTape, tlp);

        OnClickListener open = v -> {
            Context c = getContext();
            c.startActivity(new Intent(c, HgsPlayTimeActivity.class));
        };
        mCard.setOnClickListener(open);
        setOnClickListener(open);
    }

    /** Refresh greeting, user name and play-time values from current state/theme. */
    public void refresh() {
        Context ctx = getContext();
        if (ctx == null || mCard == null) return;
        HgsUi.applyTheme(ctx);
        HgsThemeManager.Theme t = HgsThemeManager.getTheme(ctx);

        int fill = mix(t.surface, t.primary, 0.11f);
        int stroke = mix(t.outline, t.primary, 0.42f);
        mCard.setBackground(HgsUi.round(fill, stroke, 22, ctx, 1.5f));
        GradientDrawable tapeBg = new GradientDrawable();
        tapeBg.setShape(GradientDrawable.RECTANGLE);
        tapeBg.setCornerRadius(HgsUi.dp(ctx, 3));
        int tapeFill = Color.argb(185, Color.red(t.primary), Color.green(t.primary), Color.blue(t.primary));
        int tapeEdge = Color.argb(70, 255, 255, 255);
        tapeBg.setColor(tapeFill);
        tapeBg.setStroke(Math.max(1, HgsUi.dp(ctx, 1)), tapeEdge);
        mTape.setBackground(tapeBg);

        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        String greet;
        String mood;
        int iconRes;
        int iconTint;
        if (hour >= 5 && hour < 11) {
            greet = "早上好";
            mood = "新的一天，愿你在方块世界里有个好心情";
            iconRes = R.drawable.ic_zl_sun;
            iconTint = t.primary;
        } else if (hour >= 11 && hour < 13) {
            greet = "中午好";
            mood = "记得休息一下眼睛，再去哈蟹岛逛逛";
            iconRes = R.drawable.ic_zl_sun;
            iconTint = t.primary;
        } else if (hour >= 13 && hour < 18) {
            greet = "下午好";
            mood = "午后时光，来哈蟹岛放松一下吧";
            iconRes = R.drawable.ic_zl_sun;
            iconTint = t.primary;
        } else {
            greet = "晚上好";
            mood = "夜深了，注意休息，别玩太晚";
            iconRes = R.drawable.ic_zl_moon;
            iconTint = mix(t.primary, 0xFFFFFFFF, 0.25f);
        }

        String name = "";
        try {
            MinecraftAccount acc = PojavProfile.getCurrentProfileContent(ctx, null);
            if (acc != null && acc.username != null) name = acc.username.trim();
        } catch (Throwable ignored) {}
        if (name.isEmpty()) name = "冒险家";

        mGreeting.setText(greet + "，" + name);
        mGreeting.setTextColor(t.text);
        mMood.setText(mood);
        mMood.setTextColor(t.secondary);
        mGreetIcon.setImageResource(iconRes);
        mGreetIcon.setColorFilter(iconTint);

        long total = HgsPlayTimeManager.getTotalMillis(ctx);
        long today = HgsPlayTimeManager.getTodayMillis(ctx);
        int launches = HgsPlayTimeManager.getLaunchCount(ctx);
        mTotal.setText("游戏时长 " + HgsPlayTimeManager.format(total));
        mTotal.setTextColor(t.text);
        mMeta.setText("今日游戏 " + HgsPlayTimeManager.format(today) + " · 已启动 " + launches + " 次");
        mMeta.setTextColor(t.secondary);
        mAction.setTextColor(t.primary);
        setContentDescription(greet + "，" + name + "，累计游戏时长 " + HgsPlayTimeManager.format(total));
    }
}
