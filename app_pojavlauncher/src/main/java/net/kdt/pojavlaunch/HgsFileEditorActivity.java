package net.kdt.pojavlaunch;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Built-in text file editor. */
public class HgsFileEditorActivity extends HgsPortraitActivity {
    public static final String EXTRA_PATH = "path";
    private File mFile;
    private EditText mEditor;
    private TextView mStatus;
    private boolean mDirty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent().getStringExtra(EXTRA_PATH);
        mFile = path == null ? null : new File(path);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, mFile == null ? "文件编辑器" : mFile.getName(), true, true, false));
        LinearLayout toolbar = HgsUi.row(this);
        int pad = HgsUi.dp(this, 10);
        toolbar.setPadding(pad, HgsUi.dp(this, 6), pad, HgsUi.dp(this, 6));
        TextView save = HgsUi.text(this, "保存", 14f, HgsUi.GOLD_BRIGHT, true);
        save.setBackgroundResource(R.drawable.bg_zl_chip);
        save.setPadding(HgsUi.dp(this, 16), HgsUi.dp(this, 8), HgsUi.dp(this, 16), HgsUi.dp(this, 8));
        save.setOnClickListener(v -> saveFile());
        toolbar.addView(save);
        mStatus = HgsUi.text(this, "", 11f, HgsUi.MUTED, false);
        mStatus.setSingleLine(true);
        mStatus.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.setMarginStart(HgsUi.dp(this, 10));
        toolbar.addView(mStatus, slp);
        root.addView(toolbar);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mEditor = new EditText(this);
        mEditor.setBackgroundColor(HgsUi.VARIANT);
        mEditor.setTextColor(HgsUi.TEXT);
        mEditor.setTextSize(13f);
        mEditor.setTypeface(Typeface.MONOSPACE);
        mEditor.setGravity(Gravity.TOP | Gravity.START);
        mEditor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        mEditor.setHorizontallyScrolling(true);
        mEditor.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 12), HgsUi.dp(this, 12), HgsUi.dp(this, 12));
        mEditor.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                mDirty = true;
                mStatus.setText("未保存的修改");
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        sv.addView(mEditor, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        loadFile();
    }

    private void loadFile() {
        if (mFile == null) return;
        try {
            if (!mFile.exists()) {
                mStatus.setText("新文件");
                return;
            }
            long len = mFile.length();
            if (len > 2 * 1024 * 1024) {
                mEditor.setText("文件超过 2MB，内置编辑器仅支持较小的文本文件。");
                mEditor.setEnabled(false);
                return;
            }
            byte[] buf = new byte[(int) len];
            try (FileInputStream in = new FileInputStream(mFile)) {
                int off = 0;
                while (off < buf.length) {
                    int n = in.read(buf, off, buf.length - off);
                    if (n < 0) break;
                    off += n;
                }
            }
            String text = new String(buf, StandardCharsets.UTF_8);
            mEditor.setText(text);
            mEditor.setSelection(0);
            mDirty = false;
            mStatus.setText("已保存");
        } catch (Exception e) {
            mStatus.setText("读取失败：" + e.getMessage());
        }
    }

    private void saveFile() {
        if (mFile == null) return;
        try {
            File parent = mFile.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            try (FileOutputStream out = new FileOutputStream(mFile)) {
                out.write(mEditor.getText().toString().getBytes(StandardCharsets.UTF_8));
            }
            mDirty = false;
            mStatus.setText("已保存");
            HgsUi.toast(this, "已保存");
        } catch (Exception e) {
            mStatus.setText("保存失败：" + e.getMessage());
            HgsUi.toast(this, "保存失败：" + e.getMessage());
        }
    }

    @Override
    public void onBackPressed() {
        if (mDirty) {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("未保存的修改")
                    .setMessage("要保存修改后再退出吗？")
                    .setPositiveButton("保存并退出", (d, w) -> { saveFile(); finish(); })
                    .setNegativeButton("放弃修改", (d, w) -> finish())
                    .setNeutralButton("取消", null)
                    .show();
        } else {
            super.onBackPressed();
        }
    }
}
