package net.kdt.pojavlaunch.fragments;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.HgsThemeManager;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.modloaders.modpacks.ModItemAdapter;
import net.kdt.pojavlaunch.modloaders.modpacks.api.CommonApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModpackApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModrinthApi;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchFilters;
import net.kdt.pojavlaunch.profiles.VersionSelectorDialog;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;

public class SearchModFragment extends Fragment implements ModItemAdapter.SearchResultCallback {

    public static final String TAG = "SearchModFragment";
    private View mOverlay;
    private View mCategoryScroll;
    private EditText mSearchEditText;
    private Button mFilterButton;
    private RecyclerView mRecyclerview;
    private ModItemAdapter mModItemAdapter;
    private ProgressBar mSearchProgressBar;
    private TextView mStatusTextView;
    private ColorStateList mDefaultTextColor;
    private ChipGroup mCategoryGroup;
    private String mProjectType = "mod";
    private boolean mHgsResourceMode = false;
    private View mRootView;

    private ModpackApi modpackApi;

    private final SearchFilters mSearchFilters;

    public SearchModFragment(){
        super(R.layout.fragment_mod_search);
        mSearchFilters = new SearchFilters();
        mSearchFilters.isModpack = true;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        modpackApi = new CommonApi(context.getString(R.string.curseforge_api_key));
    }

    private String hintFor(String type) {
        if ("resourcepack".equals(type)) return "搜索 Modrinth 资源包…";
        if ("shader".equals(type)) return "搜索 Modrinth 光影包…";
        if ("modpack".equals(type)) return "搜索 Modrinth 整合包…";
        return "搜索 Modrinth 模组…";
    }

    private void applyProjectType(String type) {
        mProjectType = type == null ? "mod" : type;
        mSearchFilters.projectType = mProjectType;
        mSearchFilters.isModpack = "modpack".equals(mProjectType);
        mSearchFilters.mcVersion = "26.4.1";
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mRootView = view;
        Bundle args = getArguments();
        mHgsResourceMode = args != null && (args.getBoolean("hgs_resource_center", false) || args.getBoolean("hgs_mods_mode", false));
        if (mHgsResourceMode) {
            modpackApi = new ModrinthApi();
            applyProjectType(args.getString("hgs_project_type", "mod"));
        }
        mModItemAdapter = new ModItemAdapter(getResources(), modpackApi, this);
        ProgressKeeper.addTaskCountListener(mModItemAdapter);

        mOverlay = view.findViewById(R.id.search_mod_overlay);
        mSearchEditText = view.findViewById(R.id.search_mod_edittext);
        mSearchProgressBar = view.findViewById(R.id.search_mod_progressbar);
        mRecyclerview = view.findViewById(R.id.search_mod_list);
        mStatusTextView = view.findViewById(R.id.search_mod_status_text);
        mFilterButton = view.findViewById(R.id.search_mod_filter);
        mCategoryScroll = view.findViewById(R.id.search_mod_category_scroll);
        mCategoryGroup = view.findViewById(R.id.search_mod_category_group);

        mDefaultTextColor = mStatusTextView.getTextColors();

        mRecyclerview.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerview.setAdapter(mModItemAdapter);

        if (mHgsResourceMode) {
            mSearchEditText.setHint(hintFor(mProjectType));
            mCategoryScroll.setVisibility(View.VISIBLE);
            if ("resourcepack".equals(mProjectType)) mCategoryGroup.check(R.id.chip_category_resourcepack);
            else if ("shader".equals(mProjectType)) mCategoryGroup.check(R.id.chip_category_shader);
            else if ("modpack".equals(mProjectType)) mCategoryGroup.check(R.id.chip_category_modpack);
            else mCategoryGroup.check(R.id.chip_category_mod);
            mCategoryGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds == null || checkedIds.isEmpty()) return;
                int checked = checkedIds.get(0);
                String type = checked == R.id.chip_category_resourcepack ? "resourcepack"
                        : checked == R.id.chip_category_shader ? "shader"
                        : checked == R.id.chip_category_modpack ? "modpack" : "mod";
                if (type.equals(mProjectType)) return;
                applyProjectType(type);
                mSearchEditText.setHint(hintFor(type));
                searchMods("");
            });
        }

        mSearchEditText.setOnEditorActionListener((v, actionId, event) -> {
            searchMods(mSearchEditText.getText().toString());
            mSearchEditText.clearFocus();
            return false;
        });
        mFilterButton.setOnClickListener(v -> displayFilterDialog());
        HgsThemeManager.applyResourceCenter(view, requireContext());
        searchMods("");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        ProgressKeeper.removeTaskCountListener(mModItemAdapter);
    }

    @Override
    public void onSearchFinished() {
        mSearchProgressBar.setVisibility(View.GONE);
        mStatusTextView.setVisibility(View.GONE);
    }

    @Override
    public void onSearchError(int error) {
        mSearchProgressBar.setVisibility(View.GONE);
        mStatusTextView.setVisibility(View.VISIBLE);
        switch (error) {
            case ERROR_INTERNAL:
                mStatusTextView.setTextColor(Color.parseColor("#FF6B6B"));
                mStatusTextView.setText(R.string.search_modpack_error);
                break;
            case ERROR_NO_RESULTS:
                mStatusTextView.setTextColor(mDefaultTextColor);
                mStatusTextView.setText(R.string.search_modpack_no_result);
                break;
        }
    }

    private void searchMods(String name) {
        mSearchProgressBar.setVisibility(View.VISIBLE);
        mSearchFilters.name = name == null ? "" : name;
        mModItemAdapter.performSearchQuery(mSearchFilters);
    }

    private void displayFilterDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        builder.setView(R.layout.dialog_mod_filters);
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(dialogInterface -> {
            TextView selectedVersion = dialog.findViewById(R.id.search_mod_selected_mc_version_textview);
            Button selectVersionButton = dialog.findViewById(R.id.search_mod_mc_version_button);
            Button applyButton = dialog.findViewById(R.id.search_mod_apply_filters);
            if (selectVersionButton == null || selectedVersion == null || applyButton == null) return;
            selectVersionButton.setOnClickListener(v -> VersionSelectorDialog.open(v.getContext(), true, (id, snapshot) -> selectedVersion.setText(id)));
            selectedVersion.setText(mSearchFilters.mcVersion);
            applyButton.setOnClickListener(v -> {
                mSearchFilters.mcVersion = selectedVersion.getText().toString();
                searchMods(mSearchEditText.getText().toString());
                dialogInterface.dismiss();
            });
        });
        dialog.show();
    }
}
