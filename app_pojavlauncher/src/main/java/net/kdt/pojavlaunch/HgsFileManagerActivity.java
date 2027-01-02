package net.kdt.pojavlaunch;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Built-in file manager for the Minecraft game directory with text editor & image viewer. */
public class HgsFileManagerActivity extends HgsPortraitActivity {
    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_SELECT_FOLDER = "select_folder";
    public static final String EXTRA_SELECTED_PATH = "selected_path";
    private boolean mSelectFolder = false;
    private static final String[] TEXT_EXT = {"txt", "json", "log", "properties", "cfg", "conf", "yml", "yaml",
            "toml", "ini", "md", "js", "ts", "html", "css", "xml", "sh", "lang", "mcmeta", "csv", "json5", "pdn"};
    private File mCurrentDir;
    private LinearLayout mContent;
    private TextView mPathView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent().getStringExtra(EXTRA_PATH);
        mSelectFolder = getIntent().getBooleanExtra(EXTRA_SELECT_FOLDER, false);
        if (path == null) path = Tools.DIR_GAME_NEW;
        mCurrentDir = new File(path);
        if (!mCurrentDir.isDirectory()) mCurrentDir = new File(Tools.DIR_GAME_NEW);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, mSelectFolder ? "选择游戏目录" : "文件管理", true, true, !mSelectFolder));
        int pad = HgsUi.dp(this, 10);
        mPathView = HgsUi.text(this, "", 12f, HgsUi.MUTED, false);
        mPathView.setPadding(pad, HgsUi.dp(this, 6), pad, HgsUi.dp(this, 4));
        mPathView.setSingleLine(true);
        mPathView.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        root.addView(mPathView);
        LinearLayout actions = HgsUi.row(this);
        actions.setPadding(pad, 0, pad, HgsUi.dp(this, 6));
        if (mSelectFolder) {
            TextView choose = HgsUi.text(this, "✓ 选择当前文件夹", 13f, HgsUi.ON_PRIMARY, true);
            choose.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 7), HgsUi.dp(this, 12), HgsUi.dp(this, 7));
            choose.setBackground(HgsUi.round(HgsUi.GOLD, HgsUi.GOLD, 16, this, 1));
            choose.setOnClickListener(v -> {
                Intent out = new Intent();
                out.putExtra(EXTRA_SELECTED_PATH, mCurrentDir.getAbsolutePath());
                setResult(RESULT_OK, out);
                finish();
            });
            actions.addView(choose);
            actions.addView(HgsUi.space(this, 0));
        }
        actions.addView(chip("新建文件夹", v -> createFolderDialog()));
        actions.addView(HgsUi.space(this, 0));
        actions.addView(chip("新建文件", v -> createFileDialog()));
        actions.addView(HgsUi.space(this, 0));
        actions.addView(chip("刷新", v -> render()));
        root.addView(actions);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mContent = HgsUi.contentColumn(this);
        sv.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private TextView chip(String label, View.OnClickListener c) {
        TextView tv = HgsUi.text(this, label, 13f, HgsUi.TEXT, true);
        tv.setPadding(HgsUi.dp(this, 11), HgsUi.dp(this, 6), HgsUi.dp(this, 11), HgsUi.dp(this, 6));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        tv.setOnClickListener(c);
        return tv;
    }

    private void render() {
        mPathView.setText(mCurrentDir.getAbsolutePath());
        mContent.removeAllViews();
        List<File> dirs = new ArrayList<>();
        List<File> files = new ArrayList<>();
        File[] list = mCurrentDir.listFiles();
        if (list != null) {
            for (File f : list) {
                if (f.isDirectory()) dirs.add(f);
                else files.add(f);
            }
        }
        dirs.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        files.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        LinearLayout card = HgsUi.section(this);
        File parent = mCurrentDir.getParentFile();
        if (parent != null) {
            LinearLayout up = HgsUi.row(this);
            up.setPadding(0, HgsUi.dp(this, 8), 0, HgsUi.dp(this, 8));
            up.addView(HgsUi.icon(this, R.drawable.ic_zl_folder, HgsUi.GOLD_BRIGHT), new LinearLayout.LayoutParams(HgsUi.dp(this, 26), HgsUi.dp(this, 26)));
            TextView t = HgsUi.text(this, "  .. 上级目录", 15f, HgsUi.TEXT, true);
            up.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            up.setOnClickListener(v -> { mCurrentDir = parent; render(); });
            card.addView(up);
            card.addView(HgsUi.divider(this));
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
        boolean first = true;
        for (File d : dirs) {
            if (!first) card.addView(HgsUi.divider(this));
            first = false;
            LinearLayout row = fileRow(d, R.drawable.ic_zl_folder, HgsUi.GOLD_BRIGHT, "文件夹", fmt);
            row.setOnClickListener(v -> { mCurrentDir = d; render(); });
            row.setOnLongClickListener(v -> { showItemMenu(d); return true; });
            card.addView(row);
        }
        for (File f : files) {
            if (!first) card.addView(HgsUi.divider(this));
            first = false;
            String ext = ext(f);
            int icon = isText(f) ? R.drawable.ic_zl_edit : (HgsGalleryActivity.isImage(f) ? R.drawable.ic_zl_gallery : (HgsGalleryActivity.isVideo(f) ? R.drawable.ic_zl_video : R.drawable.ic_zl_modpack));
            LinearLayout row = fileRow(f, icon, HgsUi.TEXT, humanSize(f.length()) + " · " + fmt.format(new Date(f.lastModified())), fmt);
            row.setOnClickListener(v -> openFile(f));
            row.setOnLongClickListener(v -> { showItemMenu(f); return true; });
            card.addView(row);
        }
        if (first) {
            TextView empty = HgsUi.text(this, "空文件夹", 13f, HgsUi.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, HgsUi.dp(this, 20), 0, HgsUi.dp(this, 20));
            card.addView(empty);
        }
        mContent.addView(card);
    }

    private LinearLayout fileRow(File f, int icon, int iconTint, String subtitle, SimpleDateFormat fmt) {
        LinearLayout row = HgsUi.row(this);
        row.setPadding(0, HgsUi.dp(this, 8), 0, HgsUi.dp(this, 8));
        row.setClickable(true);
        row.addView(HgsUi.icon(this, icon, iconTint), new LinearLayout.LayoutParams(HgsUi.dp(this, 24), HgsUi.dp(this, 24)));
        LinearLayout texts = HgsUi.column(this);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(HgsUi.dp(this, 10));
        texts.addView(HgsUi.text(this, f.getName(), 15f, HgsUi.TEXT, false));
        TextView sub = HgsUi.text(this, subtitle, 11f, HgsUi.MUTED, false);
        sub.setPadding(0, HgsUi.dp(this, 2), 0, 0);
        texts.addView(sub);
        row.addView(texts, tlp);
        return row;
    }

    private static String ext(File f) {
        String n = f.getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    private static boolean isText(File f) {
        String e = ext(f);
        return Arrays.asList(TEXT_EXT).contains(e);
    }

    private String humanSize(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", b / 1024f);
        return String.format(Locale.ROOT, "%.1f MB", b / (1024f * 1024f));
    }

    private void openFile(File f) {
        if (isText(f)) {
            Intent i = new Intent(this, HgsFileEditorActivity.class);
            i.putExtra(HgsFileEditorActivity.EXTRA_PATH, f.getAbsolutePath());
            startActivity(i);
        } else if (HgsGalleryActivity.isImage(f)) {
            Dialog dialog = new Dialog(this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout frame = new FrameLayout(this);
            frame.setBackgroundColor(0xFF000000);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp != null) iv.setImageBitmap(bmp);
            frame.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            frame.setOnClickListener(v -> dialog.dismiss());
            dialog.setContentView(frame);
            dialog.show();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.black);
            }
        } else {
            Tools.openPath(this, f, false);
        }
    }

    private void showItemMenu(File f) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(f.getName())
                .setItems(new String[]{"重命名", "复制路径", "删除"}, (d, w) -> {
                    if (w == 0) renameDialog(f);
                    else if (w == 1) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("path", f.getAbsolutePath()));
                        HgsUi.toast(this, "路径已复制");
                    } else {
                        new MaterialAlertDialogBuilder(this)
                                .setTitle("删除")
                                .setMessage("确定删除「" + f.getName() + "」吗？")
                                .setNegativeButton("取消", null)
                                .setPositiveButton("删除", (dd, ww) -> {
                                    deleteRecursive(f);
                                    render();
                                }).show();
                    }
                }).show();
    }

    private void renameDialog(File f) {
        EditText et = new EditText(this);
        et.setText(f.getName());
        et.setTextColor(HgsUi.TEXT);
        et.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        et.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        LinearLayout box = HgsUi.column(this);
        box.setPadding(HgsUi.dp(this, 18), HgsUi.dp(this, 10), HgsUi.dp(this, 18), HgsUi.dp(this, 8));
        box.addView(et);
        new MaterialAlertDialogBuilder(this)
                .setTitle("重命名")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty() || name.contains("/") || name.contains("..")) return;
                    File target = new File(f.getParentFile(), name);
                    if (f.renameTo(target)) render();
                    else HgsUi.toast(this, "重命名失败");
                }).show();
    }

    private void createFolderDialog() {
        nameDialog("新建文件夹", "文件夹名称", name -> {
            File dir = new File(mCurrentDir, name);
            if (!dir.mkdirs() && !dir.isDirectory()) HgsUi.toast(this, "创建失败");
            render();
        });
    }

    private void createFileDialog() {
        nameDialog("新建文件", "文件名（如 options.txt）", name -> {
            File f = new File(mCurrentDir, name);
            try {
                if (!f.exists() && !f.createNewFile()) throw new Exception("无法创建");
                Intent i = new Intent(this, HgsFileEditorActivity.class);
                i.putExtra(HgsFileEditorActivity.EXTRA_PATH, f.getAbsolutePath());
                startActivity(i);
            } catch (Exception e) {
                HgsUi.toast(this, "创建失败：" + e.getMessage());
            }
        });
    }

    private void nameDialog(String title, String hint, java.util.function.Consumer<String> onOk) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(HgsUi.MUTED);
        et.setTextColor(HgsUi.TEXT);
        et.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        et.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        LinearLayout box = HgsUi.column(this);
        box.setPadding(HgsUi.dp(this, 18), HgsUi.dp(this, 10), HgsUi.dp(this, 18), HgsUi.dp(this, 8));
        box.addView(et);
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty() || name.contains("/") || name.contains("..")) {
                        HgsUi.toast(this, "名称无效");
                        return;
                    }
                    onOk.accept(name);
                }).show();
    }

    private void deleteRecursive(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) deleteRecursive(c);
        }
        f.delete();
    }
}
