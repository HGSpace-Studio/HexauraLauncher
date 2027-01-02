package net.kdt.pojavlaunch;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.tasks.AsyncVersionList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** New portrait ZL2Plus-style Minecraft version picker. */
public class HgsVersionSelectActivity extends HgsPortraitActivity {
    public static final String EXTRA_VERSION = "version_id";
    public static final String EXTRA_TITLE = "title";
    private static final int PAGE_LIMIT = 80;

    private LinearLayout mList;
    private TextView mStatus;
    private EditText mSearch;
    private TextView mChipRelease, mChipSnapshot, mChipAll, mMoreBtn;
    private String mQuery = "";
    private int mFilter = 0; // 0 release, 1 snapshot, 2 all
    private int mLimit = PAGE_LIMIT;
    private List<JMinecraftVersionList.Version> mAll = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title == null || title.isEmpty()) title = "选择游戏版本";
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, title, true, true, false));

        int pad = HgsUi.dp(this, 10);
        LinearLayout searchCard = HgsUi.section(this);
        searchCard.setPadding(pad, pad, pad, pad);
        LinearLayout searchRow = HgsUi.row(this);
        mSearch = new EditText(this);
        mSearch.setHint("搜索版本号，例如 26.4.1 / 1.21");
        mSearch.setHintTextColor(HgsUi.MUTED);
        mSearch.setTextColor(HgsUi.TEXT);
        mSearch.setTextSize(14f);
        mSearch.setSingleLine(true);
        mSearch.setInputType(InputType.TYPE_CLASS_TEXT);
        mSearch.setBackground(null);
        mSearch.setPadding(HgsUi.dp(this, 6), 0, HgsUi.dp(this, 6), 0);
        searchRow.addView(mSearch, new LinearLayout.LayoutParams(0, HgsUi.dp(this, 44), 1f));
        mSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                mQuery = s.toString().trim();
                mLimit = PAGE_LIMIT;
                renderList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        searchCard.addView(searchRow);
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = HgsUi.row(this);
        mChipRelease = chip("正式版");
        mChipSnapshot = chip("快照");
        mChipAll = chip("全部");
        mChipRelease.setOnClickListener(v -> { mFilter = 0; mLimit = PAGE_LIMIT; styleChips(); renderList(); });
        mChipSnapshot.setOnClickListener(v -> { mFilter = 1; mLimit = PAGE_LIMIT; styleChips(); renderList(); });
        mChipAll.setOnClickListener(v -> { mFilter = 2; mLimit = PAGE_LIMIT; styleChips(); renderList(); });
        chips.addView(mChipRelease, chipLp());
        chips.addView(mChipSnapshot, chipLp());
        chips.addView(mChipAll, chipLp());
        hsv.addView(chips);
        searchCard.addView(hsv);
        root.addView(searchCard);

        mStatus = HgsUi.text(this, "正在获取版本列表…", 13f, HgsUi.MUTED, false);
        mStatus.setGravity(Gravity.CENTER);
        root.addView(mStatus);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mList = HgsUi.contentColumn(this);
        sv.addView(mList, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        styleChips();

        JMinecraftVersionList cached = null;
        try { cached = (JMinecraftVersionList) ExtraCore.getValue(ExtraConstants.RELEASE_TABLE); } catch (Throwable ignored) {}
        if (cached != null && cached.versions != null && cached.versions.length > 0) {
            applyVersions(cached.versions);
        } else {
            new AsyncVersionList().getVersionList(versions -> runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (versions != null && versions.versions != null && versions.versions.length > 0) {
                    try { ExtraCore.setValue(ExtraConstants.RELEASE_TABLE, versions); } catch (Throwable ignored) {}
                    applyVersions(versions.versions);
                } else {
                    mStatus.setText("获取版本列表失败，请检查网络后重试");
                }
            }), false);
        }
    }

    private void applyVersions(JMinecraftVersionList.Version[] versions) {
        mAll.clear();
        if (versions != null) for (JMinecraftVersionList.Version v : versions) if (v != null && v.id != null) mAll.add(v);
        mStatus.setVisibility(View.GONE);
        mLimit = PAGE_LIMIT;
        renderList();
    }

    private void renderList() {
        if (mList == null) return;
        mList.removeAllViews();
        if (mAll.isEmpty()) return;
        String q = mQuery.toLowerCase(Locale.ROOT);
        List<JMinecraftVersionList.Version> filtered = new ArrayList<>();
        for (JMinecraftVersionList.Version v : mAll) {
            String type = v.type == null ? "" : v.type;
            if (mFilter == 0 && !"release".equalsIgnoreCase(type)) continue;
            if (mFilter == 1 && !"snapshot".equalsIgnoreCase(type) && !"old_beta".equalsIgnoreCase(type) && !"old_alpha".equalsIgnoreCase(type)) continue;
            if (!q.isEmpty() && !v.id.toLowerCase(Locale.ROOT).contains(q)) continue;
            filtered.add(v);
        }
        LinearLayout card = HgsUi.section(this);
        if (filtered.isEmpty()) {
            TextView empty = HgsUi.text(this, "没有匹配的版本", 13f, HgsUi.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, HgsUi.dp(this, 18), 0, HgsUi.dp(this, 18));
            card.addView(empty);
            mList.addView(card);
            return;
        }
        int count = Math.min(filtered.size(), mLimit);
        for (int i = 0; i < count; i++) {
            JMinecraftVersionList.Version v = filtered.get(i);
            if (i > 0) card.addView(HgsUi.divider(this));
            String typeLabel = "release".equalsIgnoreCase(v.type) ? "正式版" : ("snapshot".equalsIgnoreCase(v.type) ? "快照" : (v.type == null ? "" : v.type));
            String date = v.releaseTime == null ? "" : v.releaseTime;
            if (date.length() >= 10) date = date.substring(0, 10);
            final String id = v.id;
            card.addView(HgsUi.rowButton(this, R.drawable.ic_zl_game, v.id,
                    typeLabel + (date.isEmpty() ? "" : " · " + date), () -> {
                        Intent out = new Intent();
                        out.putExtra(EXTRA_VERSION, id);
                        setResult(RESULT_OK, out);
                        finish();
                    }));
        }
        if (filtered.size() > count) {
            mMoreBtn = chip("加载更多（剩余 " + (filtered.size() - count) + " 个）");
            LinearLayout row = HgsUi.row(this);
            row.setGravity(Gravity.CENTER);
            row.addView(mMoreBtn);
            card.addView(HgsUi.divider(this));
            card.addView(row);
            mMoreBtn.setOnClickListener(v -> { mLimit += PAGE_LIMIT; renderList(); });
        }
        mList.addView(card);
    }

    private TextView chip(String label) {
        TextView tv = HgsUi.text(this, label, 13f, HgsUi.TEXT, true);
        tv.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 6), HgsUi.dp(this, 12), HgsUi.dp(this, 6));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        return tv;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(HgsUi.dp(this, 6));
        lp.topMargin = HgsUi.dp(this, 6);
        return lp;
    }

    private void styleChips() {
        styleChip(mChipRelease, mFilter == 0);
        styleChip(mChipSnapshot, mFilter == 1);
        styleChip(mChipAll, mFilter == 2);
    }

    private void styleChip(TextView tv, boolean selected) {
        tv.setTextColor(selected ? HgsUi.ON_PRIMARY : HgsUi.TEXT);
        tv.setBackground(HgsUi.round(selected ? HgsUi.GOLD : HgsUi.VARIANT, selected ? HgsUi.GOLD : HgsUi.OUTLINE, 16, this, 1));
    }
}
