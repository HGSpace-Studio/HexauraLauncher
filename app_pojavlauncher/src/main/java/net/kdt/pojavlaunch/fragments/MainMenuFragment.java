package net.kdt.pojavlaunch.fragments;

import static net.kdt.pojavlaunch.Tools.hasNoOnlineProfileDialog;
import static net.kdt.pojavlaunch.Tools.openPath;
import static net.kdt.pojavlaunch.Tools.shareLog;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.mcVersionSpinner;

import net.kdt.pojavlaunch.CustomControlsActivity;
import net.kdt.pojavlaunch.HgsData;
import net.kdt.pojavlaunch.HgsProfileEditActivity;
import net.kdt.pojavlaunch.HgsProfilesActivity;
import net.kdt.pojavlaunch.HgsPlaytimeStickerView;
import net.kdt.pojavlaunch.HgsSkin3DView;
import net.kdt.pojavlaunch.HgsServerPing;
import net.kdt.pojavlaunch.HgsThemeManager;
import net.kdt.pojavlaunch.LauncherActivity;
import net.kdt.pojavlaunch.PojavApplication;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.util.List;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    private mcVersionSpinner mVersionSpinner;
    private LinearLayout mSavesContainer, mMoreContainer;
    private ImageView mSavesArrow, mMoreArrow;
    private TextView mServersSummary, mSavesSummary;
    private boolean mSavesExpanded = false, mMoreExpanded = false;
    private int mPingGeneration = 0;
    private View mRootView;
    private android.widget.VideoView mBgVideo;
    private String mPrimaryServerIp = "land.hgspace.work";

    public MainMenuFragment() {
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mRootView = view;
        View accountCard = view.findViewById(R.id.home_account_card);
        if (accountCard != null) accountCard.setOnClickListener(v -> startActivity(new Intent(requireContext(), net.kdt.pojavlaunch.HgsAccountActivity.class)));
        Button mCustomControlButton = view.findViewById(R.id.custom_control_button);
        Button mInstallJarButton = view.findViewById(R.id.install_jar_button);
        Button mShareLogsButton = view.findViewById(R.id.share_logs_button);
        Button mOpenDirectoryButton = view.findViewById(R.id.open_files_button);
        View mResourceCenterButton = view.findViewById(R.id.resource_center_button);

        View mEditProfileButton = view.findViewById(R.id.edit_profile_button);
        Button mPlayButton = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);
        mVersionSpinner.setOnClickListener(v -> startActivity(new Intent(requireContext(), HgsProfilesActivity.class)));

        mSavesContainer = view.findViewById(R.id.saves_container);
        mMoreContainer = view.findViewById(R.id.more_container);
        mSavesArrow = view.findViewById(R.id.saves_arrow);
        mMoreArrow = view.findViewById(R.id.more_arrow);
        mServersSummary = view.findViewById(R.id.servers_summary);
        mSavesSummary = view.findViewById(R.id.saves_summary);

        View quickJoin = view.findViewById(R.id.servers_card);
        quickJoin.setOnClickListener(v -> {
            if (requireActivity() instanceof LauncherActivity) {
                ((LauncherActivity) requireActivity()).requestQuickPlay(null, mPrimaryServerIp);
            }
        });
        view.findViewById(R.id.saves_toggle).setOnClickListener(v -> {
            mSavesExpanded = !mSavesExpanded;
            applyExpanded(mSavesContainer, mSavesArrow, mSavesExpanded);
            if (mSavesExpanded) refreshLists();
        });
        view.findViewById(R.id.more_toggle).setOnClickListener(v -> {
            mMoreExpanded = !mMoreExpanded;
            applyExpanded(mMoreContainer, mMoreArrow, mMoreExpanded);
        });

        mResourceCenterButton.setOnClickListener(v -> openResourceCenter());
        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        mInstallJarButton.setOnClickListener(v -> runInstallerWithConfirmation(false));
        mInstallJarButton.setOnLongClickListener(v -> {
            runInstallerWithConfirmation(true);
            return true;
        });
        mEditProfileButton.setOnClickListener(v -> {
            String key = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, "");
            if (key == null || key.isEmpty()) {
                startActivity(new Intent(requireContext(), HgsProfilesActivity.class));
                return;
            }
            Intent i = new Intent(requireContext(), HgsProfileEditActivity.class);
            i.putExtra(HgsProfileEditActivity.EXTRA_PROFILE_KEY, key);
            startActivity(i);
        });
        mPlayButton.setOnClickListener(v -> {
            LauncherActivity.pendingQuickPlayWorld = null;
            LauncherActivity.pendingQuickPlayServer = null;
            ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
        });
        mShareLogsButton.setOnClickListener(v -> shareLog(requireContext()));
        mOpenDirectoryButton.setOnClickListener(v -> {
            if (Tools.isDemoProfile(v.getContext())) {
                hasNoOnlineProfileDialog(getActivity(), getString(R.string.demo_unsupported), getString(R.string.change_account));
            } else {
                openPath(v.getContext(), getCurrentProfileDirectory(), false);
            }
        });
        applyExpanded(mSavesContainer, mSavesArrow, mSavesExpanded);
        applyExpanded(mMoreContainer, mMoreArrow, mMoreExpanded);
        HgsThemeManager.applyMainMenu(view, requireContext());
        mBgVideo = view.findViewById(R.id.home_background_video);
        refreshAccountCard();
        View sticker = view.findViewById(R.id.home_playtime_sticker);
        if (sticker instanceof HgsPlaytimeStickerView) {
            ((HgsPlaytimeStickerView) sticker).refresh();
            sticker.setAlpha(0f);
            sticker.setTranslationY(12 * getResources().getDisplayMetrics().density);
            sticker.animate().alpha(1f).translationY(0f).setDuration(360L).start();
        }
        refreshLists();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mBgVideo != null && mBgVideo.isPlaying()) mBgVideo.pause();
    }

    private void openResourceCenter() {
        startActivity(new Intent(requireContext(), net.kdt.pojavlaunch.HgsDownloadActivity.class));
    }

    private void applyExpanded(LinearLayout container, ImageView arrow, boolean expanded) {
        container.setVisibility(expanded ? View.VISIBLE : View.GONE);
        arrow.animate().rotation(expanded ? 180f : 0f).setDuration(180L).start();
    }

    private void refreshLists() {
        File gameDir = getCurrentProfileDirectory();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        mSavesContainer.removeAllViews();
        final int generation = ++mPingGeneration;

        List<HgsData.ServerEntry> servers = HgsData.listServers(gameDir);
        HgsData.ServerEntry primary = null;
        for (HgsData.ServerEntry server : servers) {
            if (server.name.contains("哈蟹岛") || server.ip.equalsIgnoreCase("land.hgspace.work")) { primary = server; break; }
        }
        if (primary == null && !servers.isEmpty()) primary = servers.get(0);
        mPrimaryServerIp = primary == null || primary.ip.trim().isEmpty() ? "land.hgspace.work" : primary.ip;
        mServersSummary.setText("正在获取服务器状态…");
        final android.content.Context appContext = requireContext().getApplicationContext();
        final String pingIp = mPrimaryServerIp;
        PojavApplication.sExecutorService.execute(() -> {
            HgsServerPing.Status status = HgsServerPing.fetch(appContext, pingIp);
            Tools.runOnUiThread(() -> {
                if (!isAdded() || generation != mPingGeneration) return;
                mServersSummary.setText(status.online ? status.summary() + " · 点击直接加入" : "无法连接服务器 · 点击直接加入");
            });
        });

        List<HgsData.SaveEntry> saves = HgsData.listSaves(gameDir);
        mSavesSummary.setText(saves.isEmpty() ? "暂无存档" : "共 " + saves.size() + " 个存档 · 点击直接进入");
        if (saves.isEmpty()) {
            addEmptyRow(inflater, mSavesContainer, "暂无存档，进入游戏后会自动保存到这里");
        } else {
            for (HgsData.SaveEntry save : saves) {
                TextView subtitle = addRow(inflater, mSavesContainer, save.name, "点击直接进入 · " + save.folder, () -> {
                    if (requireActivity() instanceof LauncherActivity) {
                        ((LauncherActivity) requireActivity()).requestQuickPlay(save.folder, null);
                    }
                });
                subtitle.setOnClickListener(v -> {
                    if (requireActivity() instanceof LauncherActivity) {
                        ((LauncherActivity) requireActivity()).requestQuickPlay(save.folder, null);
                    }
                });
            }
        }
    }

    private TextView addRow(LayoutInflater inflater, LinearLayout parent, String title, String subtitle, Runnable onClick) {
        View row = inflater.inflate(R.layout.item_home_row, parent, false);
        ((TextView) row.findViewById(R.id.home_row_title)).setText(title);
        TextView subtitleView = row.findViewById(R.id.home_row_subtitle);
        subtitleView.setText(subtitle);
        row.setOnClickListener(v -> onClick.run());
        parent.addView(row);
        return subtitleView;
    }

    private void addEmptyRow(LayoutInflater inflater, LinearLayout parent, String text) {
        View row = inflater.inflate(R.layout.item_home_row, parent, false);
        ((TextView) row.findViewById(R.id.home_row_title)).setText(text);
        ((TextView) row.findViewById(R.id.home_row_subtitle)).setVisibility(View.GONE);
        row.setClickable(false);
        row.setFocusable(false);
        parent.addView(row);
    }

    private File getCurrentProfileDirectory() {
        String currentProfile = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if (!Tools.isValidString(currentProfile)) return new File(Tools.DIR_GAME_NEW);
        LauncherProfiles.load();
        MinecraftProfile profileObject = LauncherProfiles.mainProfileJson.profiles.get(currentProfile);
        if (profileObject == null) return new File(Tools.DIR_GAME_NEW);
        return Tools.getGameDirPath(profileObject);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mRootView != null) HgsThemeManager.applyMainMenu(mRootView, requireContext());
        if (mBgVideo != null && mRootView != null) {
            View container = mRootView.findViewById(R.id.home_background_video_container);
            if (container != null && container.getVisibility() == View.VISIBLE) mBgVideo.start();
        }
        mVersionSpinner.reloadProfiles();
        refreshAccountCard();
        if (mRootView != null) {
            View sticker = mRootView.findViewById(R.id.home_playtime_sticker);
            if (sticker instanceof HgsPlaytimeStickerView) ((HgsPlaytimeStickerView) sticker).refresh();
        }
        refreshLists();
    }

    private void refreshAccountCard() {
        if (mRootView == null) return;
        android.widget.ImageView avatar = mRootView.findViewById(R.id.home_account_avatar);
        android.widget.TextView name = mRootView.findViewById(R.id.home_account_name);
        android.widget.TextView type = mRootView.findViewById(R.id.home_account_type);
        if (avatar == null || name == null || type == null) return;
        HgsSkin3DView skinView = mRootView.findViewById(R.id.home_skin_view);
        net.kdt.pojavlaunch.value.MinecraftAccount acc = net.kdt.pojavlaunch.PojavProfile.getCurrentProfileContent(requireContext(), null);
        if (skinView != null) skinView.setUsername(acc == null ? "" : acc.username);
        if (acc == null) {
            name.setText("未登录账户");
            type.setText("点击登录 / 管理账户");
            avatar.setPadding((int)(5 * getResources().getDisplayMetrics().density), (int)(5 * getResources().getDisplayMetrics().density),
                    (int)(5 * getResources().getDisplayMetrics().density), (int)(5 * getResources().getDisplayMetrics().density));
            avatar.setImageResource(R.drawable.ic_hgs_logo);
            return;
        }
        name.setText(acc.username);
        String t;
        if (acc.isMicrosoft) t = "Microsoft 正版";
        else if (acc.authServerUrl != null && !acc.authServerUrl.isEmpty()) {
            if (net.kdt.pojavlaunch.HgsAuthServer.ELY_BY_ALI.equalsIgnoreCase(net.kdt.pojavlaunch.HgsAuthServer.normalizeAli(acc.authServerUrl))) t = "Ely.by";
            else t = "验证服务器";
        } else t = "离线账户";
        type.setText(t + " · 点击管理账户");
        android.graphics.Bitmap face = null;
        try { face = acc.getSkinFace(); } catch (Throwable ignored) {}
        if (face != null) {
            avatar.setPadding(0, 0, 0, 0);
            avatar.setImageBitmap(face);
        } else {
            avatar.setPadding((int)(5 * getResources().getDisplayMetrics().density), (int)(5 * getResources().getDisplayMetrics().density),
                    (int)(5 * getResources().getDisplayMetrics().density), (int)(5 * getResources().getDisplayMetrics().density));
            avatar.setImageResource(R.drawable.ic_hgs_logo);
        }
    }

    private void runInstallerWithConfirmation(boolean isCustomArgs) {
        if (ProgressKeeper.getTaskCount() == 0)
            Tools.installMod(requireActivity(), isCustomArgs);
        else
            Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
    }
}
