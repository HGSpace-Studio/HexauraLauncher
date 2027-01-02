package net.kdt.pojavlaunch;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.modloaders.modpacks.ModItemAdapter;
import net.kdt.pojavlaunch.modloaders.modpacks.api.CommonApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModrinthApi;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchFilters;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchResult;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** ZL2Plus-style portrait download center: categories, filters, pagination, ID lookup, saves manager. */
public class HgsDownloadActivity extends HgsPortraitActivity implements ModItemAdapter.SearchResultCallback {
    public static final String EXTRA_CATEGORY = "start_category";
    private static final String[] CATS = {"模组", "资源包", "存档", "光影包", "按ID搜索", "整合包"};
    private static final int[] CAT_ICONS = {
            R.drawable.ic_zl_mods, R.drawable.ic_zl_folder, R.drawable.ic_zl_saves,
            R.drawable.ic_zl_shader, R.drawable.ic_zl_search, R.drawable.ic_zl_modpack
    };
    private static final String[] CAT_TYPES = {"mod", "resourcepack", "saves", "shader", "id", "modpack"};
    private static final String[] SORT_NAMES = {"相关度", "下载量", "关注量", "最新发布", "最近更新"};
    private static final String[] SORT_VALUES = {"relevance", "downloads", "follows", "newest", "updated"};
    private static final String[] LOADER_NAMES = {"默认（Fabric）", "Fabric", "Quilt", "Forge", "NeoForge", "不限"};
    private static final String[] LOADER_VALUES = {"", "fabric", "quilt", "forge", "neoforge", "any"};
    private static final int PAGE_SIZE = 20;

    private LinearLayout mRail;
    private FrameLayout mContentArea;
    private LinearLayout mSearchPage;
    private ScrollView mSavesPage;
    private EditText mSearchEdit;
    private LinearLayout mChipsRow;
    private TextView mPageLabel;
    private TextView mPrevBtn, mNextBtn;
    private TextView mStatusText;
    private ProgressBar mProgress;
    private View mFilterButton;
    private View mImportModpackBtn;
    private RecyclerView mRecycler;

    private ModItemAdapter mAdapter;
    private ModrinthApi mApi;
    private int mCategory = 0;
    private int mPage = 1;
    private int mTotal = 0;
    private String mType = "mod";
    private String mQuery = "";
    private String mVersion = "";
    private String mSort = "relevance";
    private String mLoader = "";
    private String mCatFilter = "";
    private String mProjectId = "";

    private HgsData.SaveEntry mPendingExportSave;
    private final ActivityResultLauncher<String> mExportSaveLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/zip"), uri -> {
                if (uri != null && mPendingExportSave != null) exportSaveZip(mPendingExportSave, uri);
            });
    private final ActivityResultLauncher<String[]> mImportSaveLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importSaveZip(uri); });
    private final ActivityResultLauncher<String[]> mImportModpackLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importModpack(uri); });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.tintStatusBar(this);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "下载", true, true, true));
        LinearLayout body = HgsUi.row(this);
        body.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mRail = HgsUi.rail(this);
        body.addView(mRail);
        mContentArea = new FrameLayout(this);
        body.addView(mContentArea, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        root.addView(body);
        setContentView(root);
        HgsUi.applyLauncherFullscreen(this);
        mApi = new ModrinthApi();
        mAdapter = new ModItemAdapter(getResources(), mApi, this);
        mAdapter.setAutoLoadMore(false);
        ProgressKeeper.addTaskCountListener(mAdapter);
        buildSearchPage();
        buildSavesPage();
        buildRail();
        int startCategory = getIntent() != null ? getIntent().getIntExtra(EXTRA_CATEGORY, 0) : 0;
        if (startCategory < 0 || startCategory >= CATS.length) startCategory = 0;
        mCategory = startCategory;
        buildRail();
        selectCategory(mCategory);
    }

    @Override
    protected void onResume() {
        super.onResume();
        HgsUi.applyLauncherFullscreen(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mAdapter != null) ProgressKeeper.removeTaskCountListener(mAdapter);
    }

    private void buildRail() {
        mRail.removeAllViews();
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            mRail.addView(HgsUi.railItem(this, CAT_ICONS[i], CATS[i], idx == mCategory, () -> {
                mCategory = idx;
                buildRail();
                selectCategory(idx);
            }));
        }
    }

    private void selectCategory(int idx) {
        mSearchPage.setVisibility(idx == 2 ? View.GONE : View.VISIBLE);
        mSavesPage.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        if (idx == 2) {
            renderSaves();
            return;
        }
        mType = CAT_TYPES[idx];
        mPage = 1;
        mTotal = 0;
        mProjectId = "";
        boolean idMode = "id".equals(mType);
        mChipsRow.setVisibility(idMode ? View.GONE : View.VISIBLE);
        mFilterButton.setVisibility(idMode ? View.GONE : View.VISIBLE);
        mImportModpackBtn.setVisibility("modpack".equals(mType) ? View.VISIBLE : View.GONE);
        mSearchEdit.setHint(idMode ? "输入 Modrinth 项目 ID 或 slug…" : "搜索名称：" + CATS[idx] + "…");
        mSearchEdit.setText("");
        mQuery = "";
        if ("mod".equals(mType)) mLoader = "";
        refreshChips();
        if (idMode) {
            mPageLabel.setText("按 ID 搜索");
            mPrevBtn.setVisibility(View.GONE);
            mNextBtn.setVisibility(View.GONE);
            mAdapter.clearResults();
            mProgress.setVisibility(View.GONE);
            mStatusText.setVisibility(View.VISIBLE);
            mStatusText.setTextColor(HgsUi.MUTED);
            mStatusText.setText("输入 Modrinth 项目 ID 或 slug 后回车搜索");
        } else {
            mPrevBtn.setVisibility(View.VISIBLE);
            mNextBtn.setVisibility(View.VISIBLE);
            runSearch();
        }
    }

    private void buildSearchPage() {
        mSearchPage = HgsUi.column(this);
        mSearchPage.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int pad = HgsUi.dp(this, 10);
        mSearchPage.setPadding(pad, HgsUi.dp(this, 8), pad, 0);

        LinearLayout card = HgsUi.section(this);
        card.setPadding(HgsUi.dp(this, 10), HgsUi.dp(this, 10), HgsUi.dp(this, 10), HgsUi.dp(this, 8));
        LinearLayout searchRow = HgsUi.row(this);
        mSearchEdit = new EditText(this);
        mSearchEdit.setHint("搜索名称…");
        mSearchEdit.setTextColor(HgsUi.TEXT);
        mSearchEdit.setHintTextColor(HgsUi.MUTED);
        mSearchEdit.setTextSize(14f);
        mSearchEdit.setSingleLine(true);
        mSearchEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        mSearchEdit.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        mSearchEdit.setBackground(null);
        mSearchEdit.setPadding(HgsUi.dp(this, 6), 0, HgsUi.dp(this, 6), 0);
        searchRow.addView(mSearchEdit, new LinearLayout.LayoutParams(0, HgsUi.dp(this, 44), 1f));
        ImageView searchBtn = HgsUi.icon(this, R.drawable.ic_zl_search, HgsUi.GOLD_BRIGHT);
        searchBtn.setPadding(HgsUi.dp(this, 10), HgsUi.dp(this, 10), HgsUi.dp(this, 10), HgsUi.dp(this, 10));
        searchBtn.setContentDescription("搜索");
        searchBtn.setOnClickListener(v -> submitSearch());
        searchRow.addView(searchBtn, new LinearLayout.LayoutParams(HgsUi.dp(this, 42), HgsUi.dp(this, 42)));
        mFilterButton = HgsUi.icon(this, R.drawable.ic_zl_filter, HgsUi.TEXT);
        mFilterButton.setPadding(HgsUi.dp(this, 10), HgsUi.dp(this, 10), HgsUi.dp(this, 10), HgsUi.dp(this, 10));
        mFilterButton.setOnClickListener(v -> showFilterDialog());
        searchRow.addView(mFilterButton, new LinearLayout.LayoutParams(HgsUi.dp(this, 42), HgsUi.dp(this, 42)));
        card.addView(searchRow);
        mSearchEdit.setOnEditorActionListener((v, actionId, event) -> {
            submitSearch();
            return true;
        });
        mProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        mProgress.setIndeterminate(true);
        mProgress.setVisibility(View.GONE);
        card.addView(mProgress, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, HgsUi.dp(this, 3)));
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        mChipsRow = HgsUi.row(this);
        hsv.addView(mChipsRow);
        card.addView(hsv);
        mImportModpackBtn = HgsUi.rowButton(this, R.drawable.ic_zl_download, "导入整合包", "导入 .mrpack / .zip 整合包文件", () -> mImportModpackLauncher.launch(new String[]{"*/*"}));
        card.addView(mImportModpackBtn);
        mImportModpackBtn.setVisibility(View.GONE);
        mSearchPage.addView(card);

        LinearLayout pageRow = HgsUi.row(this);
        pageRow.setPadding(0, HgsUi.dp(this, 4), 0, HgsUi.dp(this, 4));
        mPrevBtn = smallBtn("‹ 上一页", v -> { if (mPage > 1) { mPage--; runSearch(); } });
        pageRow.addView(mPrevBtn);
        mPageLabel = HgsUi.text(this, "1 / 1", 13f, HgsUi.TEXT, true);
        mPageLabel.setGravity(Gravity.CENTER);
        pageRow.addView(mPageLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mNextBtn = smallBtn("下一页 ›", v -> { int pages = Math.max(1, (mTotal + PAGE_SIZE - 1) / PAGE_SIZE); if (mPage < pages) { mPage++; runSearch(); } });
        pageRow.addView(mNextBtn);
        mSearchPage.addView(pageRow);

        FrameLayout listWrap = new FrameLayout(this);
        mRecycler = new RecyclerView(this);
        mRecycler.setLayoutManager(new LinearLayoutManager(this));
        mRecycler.setClipToPadding(false);
        mRecycler.setPadding(0, 0, 0, HgsUi.dp(this, 12));
        mRecycler.setAdapter(mAdapter);
        listWrap.addView(mRecycler, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mStatusText = HgsUi.text(this, "", 14f, HgsUi.MUTED, false);
        mStatusText.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams stlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        mStatusText.setVisibility(View.GONE);
        listWrap.addView(mStatusText, stlp);
        mSearchPage.addView(listWrap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mContentArea.addView(mSearchPage);
    }

    private void submitSearch() {
        String q = mSearchEdit.getText().toString().trim();
        mQuery = q;
        mPage = 1;
        if ("id".equals(mType)) mProjectId = q;
        runSearch();
        mSearchEdit.clearFocus();
        try {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(mSearchEdit.getWindowToken(), 0);
        } catch (Throwable ignored) {}
    }

    private TextView smallBtn(String label, View.OnClickListener click) {
        TextView tv = HgsUi.text(this, label, 13f, HgsUi.TEXT, true);
        tv.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 6), HgsUi.dp(this, 12), HgsUi.dp(this, 6));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        tv.setOnClickListener(click);
        return tv;
    }

    private void refreshChips() {
        mChipsRow.removeAllViews();
        String verLabel = (mVersion == null || mVersion.isEmpty()) ? "全部版本" : mVersion;
        String loaderLabel = "默认加载器";
        for (int i = 0; i < LOADER_VALUES.length; i++) {
            if (LOADER_VALUES[i].equals(mLoader == null ? "" : mLoader)) { loaderLabel = LOADER_NAMES[i]; break; }
        }
        String sortLabel = SORT_NAMES[0];
        for (int i = 0; i < SORT_VALUES.length; i++) if (SORT_VALUES[i].equals(mSort)) sortLabel = SORT_NAMES[i];
        addChip("版本：" + verLabel);
        addChip("排序：" + sortLabel);
        if ("mod".equals(mType) || "modpack".equals(mType)) addChip("加载器：" + loaderLabel);
        if (mCatFilter != null && !mCatFilter.isEmpty()) addChip("分类：" + mCatFilter);
    }

    private void addChip(String text) {
        TextView tv = HgsUi.text(this, text, 12f, HgsUi.GOLD_BRIGHT, false);
        tv.setPadding(HgsUi.dp(this, 10), HgsUi.dp(this, 5), HgsUi.dp(this, 10), HgsUi.dp(this, 5));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(HgsUi.dp(this, 6));
        lp.topMargin = HgsUi.dp(this, 6);
        tv.setOnClickListener(v -> showFilterDialog());
        mChipsRow.addView(tv, lp);
    }

    private void showFilterDialog() {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, "筛选条件", 19f, HgsUi.TEXT, true));
        box.addView(HgsUi.text(this, "游戏版本（留空为全部版本）", 12f, HgsUi.MUTED, false));
        EditText ver = new EditText(this);
        ver.setText(mVersion == null ? "" : mVersion);
        ver.setHint("例如 26.4.1");
        ver.setTextColor(HgsUi.TEXT);
        ver.setHintTextColor(HgsUi.MUTED);
        ver.setTextSize(14f);
        ver.setSingleLine(true);
        ver.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        ver.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = HgsUi.dp(this, 4);
        box.addView(ver, ilp);
        TextView sortTitle = HgsUi.text(this, "排序方式", 12f, HgsUi.MUTED, false);
        sortTitle.setPadding(0, HgsUi.dp(this, 10), 0, 0);
        box.addView(sortTitle);
        final int[] sortSel = {0};
        for (int i = 0; i < SORT_VALUES.length; i++) if (SORT_VALUES[i].equals(mSort)) sortSel[0] = i;
        Spinner sortSpinner = makeSpinner(SORT_NAMES, sortSel[0]);
        box.addView(sortSpinner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final int[] loaderSel = {0};
        Spinner loaderSpinner = null;
        if ("mod".equals(mType) || "modpack".equals(mType)) {
            TextView lTitle = HgsUi.text(this, "模组加载器", 12f, HgsUi.MUTED, false);
            lTitle.setPadding(0, HgsUi.dp(this, 10), 0, 0);
            box.addView(lTitle);
            for (int i = 0; i < LOADER_VALUES.length; i++) if (LOADER_VALUES[i].equals(mLoader == null ? "" : mLoader)) loaderSel[0] = i;
            loaderSpinner = makeSpinner(LOADER_NAMES, loaderSel[0]);
            box.addView(loaderSpinner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        TextView cTitle = HgsUi.text(this, "分类（可留空，如 optimization / magic）", 12f, HgsUi.MUTED, false);
        cTitle.setPadding(0, HgsUi.dp(this, 10), 0, 0);
        box.addView(cTitle);
        EditText cat = new EditText(this);
        cat.setText(mCatFilter == null ? "" : mCatFilter);
        cat.setTextColor(HgsUi.TEXT);
        cat.setHintTextColor(HgsUi.MUTED);
        cat.setTextSize(14f);
        cat.setSingleLine(true);
        cat.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        cat.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        box.addView(cat, ilp);
        final Spinner finalLoader = loaderSpinner;
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("应用", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            mVersion = ver.getText().toString().trim();
            mSort = SORT_VALUES[sortSpinner.getSelectedItemPosition()];
            if (finalLoader != null) mLoader = LOADER_VALUES[finalLoader.getSelectedItemPosition()];
            mCatFilter = cat.getText().toString().trim();
            mPage = 1;
            dialog.dismiss();
            refreshChips();
            runSearch();
        }));
        dialog.show();
    }

    private Spinner makeSpinner(String[] names, int selection) {
        Spinner spinner = new Spinner(this);
        spinner.setBackground(null);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(HgsUi.TEXT);
                tv.setTextSize(14f);
                tv.setSingleLine(true);
                tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, HgsDownloadActivity.this, 1));
                tv.setPadding(HgsUi.dp(HgsDownloadActivity.this, 12), HgsUi.dp(HgsDownloadActivity.this, 9),
                        HgsUi.dp(HgsDownloadActivity.this, 12), HgsUi.dp(HgsDownloadActivity.this, 9));
                return tv;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setTextColor(HgsUi.TEXT);
                tv.setTextSize(14f);
                tv.setBackgroundColor(HgsUi.SURFACE);
                tv.setPadding(HgsUi.dp(HgsDownloadActivity.this, 14), HgsUi.dp(HgsDownloadActivity.this, 11),
                        HgsUi.dp(HgsDownloadActivity.this, 14), HgsUi.dp(HgsDownloadActivity.this, 11));
                return tv;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selection);
        return spinner;
    }

    private void runSearch() {
        if ("id".equals(mType) && (mProjectId == null || mProjectId.trim().isEmpty())) {
            mAdapter.clearResults();
            mProgress.setVisibility(View.GONE);
            mStatusText.setVisibility(View.VISIBLE);
            mStatusText.setTextColor(HgsUi.MUTED);
            mStatusText.setText("输入 Modrinth 项目 ID 或 slug 后回车搜索");
            mPageLabel.setText("按 ID 搜索");
            return;
        }
        SearchFilters f = new SearchFilters();
        f.projectType = "saves".equals(mType) ? "mod" : mType;
        f.isModpack = "modpack".equals(mType);
        f.name = mQuery;
        f.mcVersion = mVersion == null || mVersion.isEmpty() ? null : mVersion;
        f.sortIndex = mSort;
        f.loader = mLoader;
        f.category = mCatFilter;
        f.offset = (mPage - 1) * PAGE_SIZE;
        f.limit = PAGE_SIZE;
        f.projectId = "id".equals(mType) ? mProjectId : "";
        mProgress.setVisibility(View.VISIBLE);
        mStatusText.setVisibility(View.GONE);
        mPageLabel.setText(mPage + " / …");
        mAdapter.performSearchQuery(f);
    }

    @Override
    public void onSearchFinished() {
        mProgress.setVisibility(View.GONE);
    }

    @Override
    public void onSearchError(int error) {
        mProgress.setVisibility(View.GONE);
        mStatusText.setVisibility(View.VISIBLE);
        mStatusText.setTextColor(error == ERROR_INTERNAL ? 0xFFFF6B6B : HgsUi.MUTED);
        mStatusText.setText(error == ERROR_INTERNAL ? "搜索失败，请检查网络后重试" : "没有找到结果");
        if ("id".equals(mType)) mPageLabel.setText("按 ID 搜索");
    }

    @Override
    public void onSearchResult(SearchResult result) {
        if (result != null) {
            mTotal = result.totalResultCount;
            if (mTotal > 0) mStatusText.setVisibility(View.GONE);
            if ("id".equals(mType)) {
                mPageLabel.setText(mTotal > 0 ? "找到 1 个项目" : "未找到项目");
                if (mTotal == 0) {
                    mStatusText.setVisibility(View.VISIBLE);
                    mStatusText.setTextColor(HgsUi.MUTED);
                    mStatusText.setText("未找到该项目，请检查 ID 或 slug");
                }
            } else {
                int pages = Math.max(1, (mTotal + PAGE_SIZE - 1) / PAGE_SIZE);
                if (mPage > pages) mPage = pages;
                mPageLabel.setText(mPage + " / " + pages);
            }
        }
    }

    // ------------------------------------------------------------------ saves manager
    private File gameDir() {
        try {
            LauncherProfiles.load();
            MinecraftProfile profile = LauncherProfiles.getCurrentProfile();
            return Tools.getGameDirPath(profile);
        } catch (Throwable t) {
            return new File(Tools.DIR_GAME_NEW);
        }
    }

    private void buildSavesPage() {
        mSavesPage = new ScrollView(this);
        mSavesPage.setFillViewport(true);
        mSavesPage.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mContentArea.addView(mSavesPage);
        mSavesPage.setVisibility(View.GONE);
    }

    private void renderSaves() {
        LinearLayout col = HgsUi.contentColumn(this);
        LinearLayout top = HgsUi.section(this);
        top.addView(HgsUi.header(this, "本地存档"));
        LinearLayout btns = HgsUi.row(this);
        btns.addView(smallBtn("刷新", v -> renderSaves()));
        btns.addView(HgsUi.space(this, 1));
        btns.addView(smallBtn("导入存档 zip", v -> mImportSaveLauncher.launch(new String[]{"application/zip", "*/*"})));
        btns.addView(HgsUi.space(this, 1));
        btns.addView(smallBtn("打开存档目录", v -> {
            File dir = new File(gameDir(), "saves");
            if (!dir.exists()) dir.mkdirs();
            Intent fi = new Intent(this, HgsFileManagerActivity.class);
            fi.putExtra(HgsFileManagerActivity.EXTRA_PATH, dir.getAbsolutePath());
            startActivity(fi);
        }));
        top.addView(btns);
        col.addView(top);
        List<HgsData.SaveEntry> saves = HgsData.listSaves(gameDir());
        if (saves.isEmpty()) {
            LinearLayout empty = HgsUi.section(this);
            TextView tv = HgsUi.text(this, "暂无存档\n进入游戏保存世界后会出现在这里，也可以导入 zip 存档。", 13f, HgsUi.MUTED, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, HgsUi.dp(this, 22), 0, HgsUi.dp(this, 22));
            empty.addView(tv);
            col.addView(empty);
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
            for (HgsData.SaveEntry save : saves) {
                LinearLayout card = HgsUi.section(this);
                LinearLayout topRow = HgsUi.row(this);
                LinearLayout texts = HgsUi.column(this);
                texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                texts.addView(HgsUi.text(this, save.name, 16f, HgsUi.TEXT, true));
                texts.addView(HgsUi.text(this, save.folder + " · " + fmt.format(new Date(save.modified)), 12f, HgsUi.MUTED, false));
                topRow.addView(texts);
                card.addView(topRow);
                card.addView(HgsUi.space(this, 8));
                LinearLayout actions = HgsUi.row(this);
                actions.addView(smallBtn("打开", v -> Tools.openPath(this, new File(new File(gameDir(), "saves"), save.folder), false)));
                actions.addView(HgsUi.space(this, 1));
                actions.addView(smallBtn("导出 zip", v -> {
                    mPendingExportSave = save;
                    mExportSaveLauncher.launch(save.folder + ".zip");
                }));
                actions.addView(HgsUi.space(this, 1));
                actions.addView(smallBtn("删除", v -> new MaterialAlertDialogBuilder(this)
                        .setTitle("删除存档")
                        .setMessage("确定删除存档「" + save.name + "」吗？此操作不可恢复。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("删除", (d, w) -> {
                            deleteRecursive(new File(new File(gameDir(), "saves"), save.folder));
                            renderSaves();
                        }).show()));
                card.addView(actions);
                col.addView(card);
            }
        }
        mSavesPage.removeAllViews();
        mSavesPage.addView(col);
    }

    private void exportSaveZip(HgsData.SaveEntry save, Uri uri) {
        try (OutputStream os = getContentResolver().openOutputStream(uri); ZipOutputStream zos = new ZipOutputStream(os)) {
            if (os == null) throw new Exception("无法写入文件");
            File dir = new File(new File(gameDir(), "saves"), save.folder);
            zipDir(dir, save.folder, zos);
            Toast.makeText(this, "存档已导出", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "导出失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        mPendingExportSave = null;
    }

    private void zipDir(File dir, String base, ZipOutputStream zos) throws Exception {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            String name = base.isEmpty() ? f.getName() : base + "/" + f.getName();
            if (f.isDirectory()) {
                zipDir(f, name, zos);
            } else {
                zos.putNextEntry(new ZipEntry(name));
                try (InputStream in = new java.io.FileInputStream(f)) {
                    byte[] b = new byte[8192];
                    int n;
                    while ((n = in.read(b)) != -1) zos.write(b, 0, n);
                }
                zos.closeEntry();
            }
        }
    }

    private void importSaveZip(Uri uri) {
        try (ZipInputStream zis = new ZipInputStream(getContentResolver().openInputStream(uri))) {
            File savesDir = new File(gameDir(), "saves");
            if (!savesDir.exists()) savesDir.mkdirs();
            // Determine top-level folder name from first entry
            ZipEntry e;
            int count = 0;
            while ((e = zis.getNextEntry()) != null) {
                String name = e.getName().replace('\\', '/').replaceFirst("^/+", "");
                if (name.isEmpty() || name.contains("..")) continue;
                File out = new File(savesDir, name);
                if (e.isDirectory()) {
                    out.mkdirs();
                } else {
                    File parent = out.getParentFile();
                    if (parent != null && !parent.exists()) parent.mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        byte[] b = new byte[8192];
                        int n;
                        while ((n = zis.read(b)) != -1) fos.write(b, 0, n);
                    }
                    count++;
                }
                zis.closeEntry();
            }
            Toast.makeText(this, "已导入 " + count + " 个文件", Toast.LENGTH_SHORT).show();
            renderSaves();
        } catch (Exception e) {
            Toast.makeText(this, "导入失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void deleteRecursive(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) deleteRecursive(c);
        }
        f.delete();
    }

    private void importModpack(Uri uri) {
        Toast.makeText(this, "正在导入整合包…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            File temp = null;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new Exception("无法读取文件");
                temp = new File(Tools.DIR_CACHE, "import_" + System.currentTimeMillis() + ".mrpack");
                try (FileOutputStream fos = new FileOutputStream(temp)) {
                    byte[] b = new byte[8192];
                    int n;
                    while ((n = in.read(b)) != -1) fos.write(b, 0, n);
                }
                new CommonApi(getString(R.string.curseforge_api_key)).importModpack(temp);
                runOnUiThread(() -> Toast.makeText(this, "整合包导入完成", Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "导入失败：" + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                if (temp != null && temp.exists()) temp.delete();
            }
        }).start();
    }
}
