package net.kdt.pojavlaunch;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Combined gallery for in-game screenshots and mod-recorded videos. */
public class HgsGalleryActivity extends HgsPortraitActivity {
    private static final Set<String> IMAGE_EXT = new HashSet<>(java.util.Arrays.asList("png", "jpg", "jpeg", "webp", "bmp"));
    private static final Set<String> VIDEO_EXT = new HashSet<>(java.util.Arrays.asList("mp4", "webm", "mkv", "mov", "avi", "3gp"));
    private LinearLayout mContent;
    private int mFilter = 0; // 0 all, 1 images, 2 videos
    private final List<File> mItems = new ArrayList<>();
    private TextView mTabAll, mTabImg, mTabVid, mCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "截屏与视频", true, true, true));
        LinearLayout bar = HgsUi.row(this);
        int pad = HgsUi.dp(this, 10);
        bar.setPadding(pad, HgsUi.dp(this, 6), pad, HgsUi.dp(this, 4));
        mTabAll = chip("全部", v -> { mFilter = 0; refresh(); });
        mTabImg = chip("截屏", v -> { mFilter = 1; refresh(); });
        mTabVid = chip("视频", v -> { mFilter = 2; refresh(); });
        bar.addView(mTabAll);
        bar.addView(HgsUi.space(this, 0));
        bar.addView(mTabImg);
        bar.addView(HgsUi.space(this, 0));
        bar.addView(mTabVid);
        bar.addView(HgsUi.space(this, 0));
        bar.addView(chip("刷新", v -> refresh()));
        root.addView(bar);
        mCount = HgsUi.text(this, "", 12f, HgsUi.MUTED, false);
        mCount.setVisibility(View.GONE);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mContent = HgsUi.contentColumn(this);
        sv.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        refresh();
    }

    private TextView chip(String label, View.OnClickListener c) {
        TextView tv = HgsUi.text(this, label, 13f, HgsUi.TEXT, true);
        tv.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 6), HgsUi.dp(this, 12), HgsUi.dp(this, 6));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        tv.setOnClickListener(c);
        return tv;
    }

    private void styleChip(TextView tv, boolean selected) {
        tv.setTextColor(selected ? HgsUi.GOLD_BRIGHT : HgsUi.TEXT);
        tv.setBackground(HgsUi.round(selected ? HgsUi.PRIMARY_CONTAINER : HgsUi.VARIANT,
                selected ? HgsUi.GOLD : HgsUi.OUTLINE, 16, this, 1));
    }

    private File gameDir() {
        try {
            LauncherProfiles.load();
            MinecraftProfile p = LauncherProfiles.getCurrentProfile();
            return Tools.getGameDirPath(p);
        } catch (Throwable t) {
            return new File(Tools.DIR_GAME_NEW);
        }
    }

    private static String ext(File f) {
        String n = f.getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isImage(File f) { return IMAGE_EXT.contains(ext(f)); }
    public static boolean isVideo(File f) { return VIDEO_EXT.contains(ext(f)); }

    private void refresh() {
        mTabAll.setSelected(mFilter == 0);
        mTabImg.setSelected(mFilter == 1);
        mTabVid.setSelected(mFilter == 2);
        styleChip(mTabAll, mFilter == 0);
        styleChip(mTabImg, mFilter == 1);
        styleChip(mTabVid, mFilter == 2);
        File root = gameDir();
        Set<File> files = new HashSet<>();
        java.util.List<File> scanRoots = new java.util.ArrayList<>();
        for (File base : new File[]{root, new File(Tools.DIR_GAME_NEW)}) {
            scanRoots.add(base);
            scanRoots.add(new File(base, "screenshots"));
            scanRoots.add(new File(base, "replays"));
            scanRoots.add(new File(base, "replay_recordings"));
            scanRoots.add(new File(base, "recordings"));
            scanRoots.add(new File(base, "videos"));
            scanRoots.add(new File(base, "flashback"));
            scanRoots.add(new File(base, "clips"));
        }
        for (File dir : scanRoots) scan(dir, files, 0);
        List<File> all = new ArrayList<>(files);
        all.sort(Comparator.comparingLong(File::lastModified).reversed());
        mItems.clear();
        for (File f : all) {
            boolean img = isImage(f), vid = isVideo(f);
            if (mFilter == 1 && !img) continue;
            if (mFilter == 2 && !vid) continue;
            if (!img && !vid) continue;
            mItems.add(f);
            if (mItems.size() >= 120) break;
        }

        renderGrid();
    }

    private void scan(File dir, Set<File> out, int depth) {
        if (dir == null || !dir.isDirectory() || depth > 2) return;
        String name = dir.getName().toLowerCase(Locale.ROOT);
        if (depth == 0 && (name.equals("mods") || name.equals("libraries") || name.equals("versions")
                || name.equals("assets") || name.equals("config") || name.equals("resourcepacks")
                || name.equals("shaderpacks") || name.equals("saves"))) return;
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) {
                String fn = f.getName().toLowerCase(Locale.ROOT);
                if (fn.equals("screenshots") || fn.equals("replays") || fn.equals("replay_recordings")
                        || fn.equals("recordings") || fn.equals("videos") || fn.equals("flashback")
                        || fn.equals("clips") || depth >= 1) {
                    scan(f, out, depth + 1);
                }
            } else if (isImage(f) || isVideo(f)) {
                out.add(f);
            }
        }
    }

    private void renderGrid() {
        mContent.removeAllViews();
        if (mItems.isEmpty()) {
            LinearLayout empty = HgsUi.section(this);
            TextView tv = HgsUi.text(this, "还没有截屏或视频\n游戏内按 F2 截屏、使用回放/录制模组导出的视频也会自动出现在这里。", 13f, HgsUi.MUTED, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, HgsUi.dp(this, 30), 0, HgsUi.dp(this, 30));
            empty.addView(tv);
            mContent.addView(empty);
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA);
        LinearLayout row = null;
        for (int i = 0; i < mItems.size(); i++) {
            if (i % 2 == 0) {
                row = HgsUi.row(this);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = HgsUi.dp(this, 8);
                mContent.addView(row, rlp);
            }
            File f = mItems.get(i);
            boolean vid = isVideo(f);
            LinearLayout card = HgsUi.column(this);
            card.setBackground(HgsUi.round(HgsUi.SURFACE, HgsUi.OUTLINE, 18, this, 1));
            card.setPadding(HgsUi.dp(this, 6), HgsUi.dp(this, 6), HgsUi.dp(this, 6), HgsUi.dp(this, 8));
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
            Bitmap bmp = vid ? videoThumb(f) : imageThumb(f);
            if (bmp != null) iv.setImageBitmap(bmp);
            else {
                iv.setImageResource(vid ? R.drawable.ic_zl_video : R.drawable.ic_zl_gallery);
                iv.setColorFilter(HgsUi.MUTED);
                iv.setPadding(HgsUi.dp(this, 46), HgsUi.dp(this, 46), HgsUi.dp(this, 46), HgsUi.dp(this, 46));
            }
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, HgsUi.dp(this, 130));
            card.addView(iv, ilp);
            if (vid) {
                // little play badge text overlaid via caption row
                TextView cap = HgsUi.text(this, "▶ " + f.getName(), 11f, HgsUi.GOLD_BRIGHT, true);
                cap.setSingleLine(true);
                cap.setPadding(0, HgsUi.dp(this, 6), 0, 0);
                card.addView(cap);
            } else {
                TextView cap = HgsUi.text(this, f.getName(), 11f, HgsUi.TEXT, false);
                cap.setSingleLine(true);
                cap.setPadding(0, HgsUi.dp(this, 6), 0, 0);
                card.addView(cap);
            }
            TextView date = HgsUi.text(this, fmt.format(new Date(f.lastModified())) + " · " + humanSize(f.length()), 10f, HgsUi.MUTED, false);
            card.addView(date);
            card.setOnClickListener(v -> openMedia(f));
            card.setOnLongClickListener(v -> { showItemMenu(f); return true; });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 0) clp.setMarginEnd(HgsUi.dp(this, 5));
            else clp.setMarginStart(HgsUi.dp(this, 5));
            row.addView(card, clp);
        }
        if (mItems.size() % 2 == 1 && row != null) {
            View filler = new View(this);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, 1, 1f);
            flp.setMarginStart(HgsUi.dp(this, 5));
            row.addView(filler, flp);
        }
    }

    private String humanSize(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", b / 1024f);
        return String.format(Locale.ROOT, "%.1f MB", b / (1024f * 1024f));
    }

    private Bitmap imageThumb(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            int sample = 1;
            while (bounds.outWidth / (sample * 2) > 400 && bounds.outHeight / (sample * 2) > 400) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private Bitmap imageFull(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            int sample = 1;
            while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private Bitmap videoThumb(File f) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(f.getAbsolutePath());
            Bitmap bmp = mmr.getFrameAtTime(0);
            if (bmp != null) {
                int w = bmp.getWidth(), h = bmp.getHeight();
                if (w > 480) {
                    int nh = Math.max(1, Math.round(h * 480f / w));
                    Bitmap scaled = Bitmap.createScaledBitmap(bmp, 480, nh, true);
                    if (scaled != bmp) bmp.recycle();
                    bmp = scaled;
                }
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        } finally {
            try { mmr.release(); } catch (Throwable ignored) {}
        }
    }

    private void showItemMenu(File f) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(f.getName())
                .setItems(new String[]{"打开", "删除"}, (d, which) -> {
                    if (which == 0) openMedia(f);
                    else new MaterialAlertDialogBuilder(this)
                            .setTitle("删除文件")
                            .setMessage("确定删除「" + f.getName() + "」吗？")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("删除", (dd, w) -> {
                                f.delete();
                                refresh();
                            }).show();
                }).show();
    }

    private void openMedia(File f) {
        if (isVideo(f)) {
            Dialog dialog = new Dialog(this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout frame = new FrameLayout(this);
            frame.setBackgroundColor(0xFF000000);
            VideoView vv = new VideoView(this);
            MediaController mc = new MediaController(this);
            mc.setAnchorView(vv);
            vv.setMediaController(mc);
            frame.addView(vv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            dialog.setContentView(frame);
            vv.setVideoPath(f.getAbsolutePath());
            vv.setOnPreparedListener(mp -> vv.start());
            dialog.show();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.black);
            }
        } else {
            Dialog dialog = new Dialog(this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout frame = new FrameLayout(this);
            frame.setBackgroundColor(0xFF000000);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Bitmap bmp = imageFull(f);
            if (bmp != null) iv.setImageBitmap(bmp);
            frame.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            frame.setOnClickListener(v -> dialog.dismiss());
            dialog.setContentView(frame);
            dialog.show();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.black);
            }
        }
    }
}
