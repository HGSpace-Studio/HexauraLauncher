package net.kdt.pojavlaunch.modloaders.modpacks.api;

import android.app.Activity;
import android.net.Uri;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kdt.mcgui.ProgressLayout;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.modloaders.modpacks.models.Constants;
import net.kdt.pojavlaunch.modloaders.modpacks.models.ModDetail;
import net.kdt.pojavlaunch.modloaders.modpacks.models.ModItem;
import net.kdt.pojavlaunch.modloaders.modpacks.models.ModrinthIndex;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchFilters;
import net.kdt.pojavlaunch.modloaders.modpacks.models.SearchResult;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;
import net.kdt.pojavlaunch.progresskeeper.DownloaderProgressWrapper;
import net.kdt.pojavlaunch.utils.GsonJsonUtils;
import net.kdt.pojavlaunch.utils.DownloadUtils;
import net.kdt.pojavlaunch.utils.ZipUtils;

import java.io.File;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

public class ModrinthApi implements ModpackApi{
    private final ApiHandler mApiHandler;
    public ModrinthApi(){
        mApiHandler = new ApiHandler("https://api.modrinth.com/v2");
    }

    @Override
    public SearchResult searchMod(SearchFilters searchFilters, SearchResult previousPageResult) {
        if (previousPageResult != null && previousPageResult.previousOffset >= previousPageResult.totalResultCount) {
            ModrinthSearchResult emptyResult = new ModrinthSearchResult();
            emptyResult.results = new ModItem[0];
            emptyResult.totalResultCount = previousPageResult.totalResultCount;
            emptyResult.previousOffset = previousPageResult.previousOffset;
            return emptyResult;
        }
        // Direct project ID / slug lookup ("按 ID 搜索")
        if (searchFilters.projectId != null && !searchFilters.projectId.trim().isEmpty()) {
            ModrinthSearchResult lookup = new ModrinthSearchResult();
            JsonObject project = mApiHandler.get("project/" + searchFilters.projectId.trim(), JsonObject.class);
            if (project == null) {
                lookup.results = new ModItem[0];
                lookup.totalResultCount = 0;
                return lookup;
            }
            String type = project.has("project_type") ? project.get("project_type").getAsString() : "mod";
            ModItem item = new ModItem(
                    Constants.SOURCE_MODRINTH,
                    "modpack".equals(type),
                    project.get("id").getAsString(),
                    project.has("title") && !project.get("title").isJsonNull() ? project.get("title").getAsString() : searchFilters.projectId.trim(),
                    project.has("description") && !project.get("description").isJsonNull() ? project.get("description").getAsString() : "",
                    project.has("icon_url") && !project.get("icon_url").isJsonNull() ? project.get("icon_url").getAsString() : null
            );
            item.projectType = type;
            lookup.results = new ModItem[]{item};
            lookup.totalResultCount = 1;
            lookup.previousOffset = 1;
            return lookup;
        }

        ModrinthSearchResult modrinthSearchResult = (ModrinthSearchResult) previousPageResult;
        if (modrinthSearchResult != null && modrinthSearchResult.previousOffset >= modrinthSearchResult.totalResultCount) {
            ModrinthSearchResult emptyResult = new ModrinthSearchResult();
            emptyResult.results = new ModItem[0];
            emptyResult.totalResultCount = modrinthSearchResult.totalResultCount;
            emptyResult.previousOffset = modrinthSearchResult.previousOffset;
            return emptyResult;
        }

        String projectType = searchFilters.projectType != null && !searchFilters.projectType.isEmpty()
                ? searchFilters.projectType : (searchFilters.isModpack ? "modpack" : "mod");
        HashMap<String, Object> params = new HashMap<>();
        StringBuilder facetString = new StringBuilder();
        facetString.append("[");
        facetString.append(String.format("[\"project_type:%s\"]", projectType));
        if (searchFilters.mcVersion != null && !searchFilters.mcVersion.isEmpty())
            facetString.append(String.format(",[\"versions:%s\"]", searchFilters.mcVersion));
        if ("mod".equals(projectType) || "modpack".equals(projectType)) {
            String loader = searchFilters.loader == null ? "" : searchFilters.loader.trim();
            if (loader.isEmpty() && "mod".equals(projectType)) loader = "fabric";
            if (!loader.isEmpty() && !"any".equalsIgnoreCase(loader)) {
                facetString.append(String.format(",[\"categories:%s\"]", loader));
            }
        }
        if (searchFilters.category != null && !searchFilters.category.trim().isEmpty()) {
            facetString.append(String.format(",[\"categories:%s\"]", searchFilters.category.trim()));
        }
        facetString.append("]");
        params.put("facets", facetString.toString());
        params.put("query", searchFilters.name == null ? "" : searchFilters.name);
        int limit = searchFilters.limit > 0 ? Math.min(50, searchFilters.limit) : 20;
        params.put("limit", limit);
        String index = searchFilters.sortIndex == null || searchFilters.sortIndex.isEmpty() ? "relevance" : searchFilters.sortIndex;
        params.put("index", index);
        int offset = searchFilters.offset > 0 ? searchFilters.offset : (modrinthSearchResult != null ? modrinthSearchResult.previousOffset : 0);
        if (offset > 0) params.put("offset", offset);

        JsonObject response = mApiHandler.get("search", params, JsonObject.class);
        if (response == null) return null;
        JsonArray responseHits = response.getAsJsonArray("hits");
        if (responseHits == null) return null;

        ModItem[] items = new ModItem[responseHits.size()];
        for(int i=0; i<responseHits.size(); ++i){
            JsonObject hit = responseHits.get(i).getAsJsonObject();
            String icon = hit.has("icon_url") && !hit.get("icon_url").isJsonNull() ? hit.get("icon_url").getAsString() : null;
            items[i] = new ModItem(
                    Constants.SOURCE_MODRINTH,
                    hit.get("project_type").getAsString().equals("modpack"),
                    hit.get("project_id").getAsString(),
                    hit.get("title").getAsString(),
                    hit.get("description").getAsString(),
                    icon
            );
            items[i].projectType = hit.get("project_type").getAsString();
        }
        if(modrinthSearchResult == null) modrinthSearchResult = new ModrinthSearchResult();
        modrinthSearchResult.previousOffset = offset + responseHits.size();
        modrinthSearchResult.results = items;
        modrinthSearchResult.totalResultCount = response.get("total_hits").getAsInt();
        return modrinthSearchResult;
    }

    @Override
    public ModDetail getModDetails(ModItem item) {
        fillInMissingModItemData(item);
        JsonArray response = mApiHandler.get(String.format("project/%s/version", item.id), JsonArray.class);
        if (response == null) return null;
        List<JsonObject> versions = new ArrayList<>();
        boolean modpack = item.isModpack || "modpack".equals(item.projectType);
        boolean isMod = "mod".equals(item.projectType);
        if (modpack) {
            for (int i = 0; i < response.size(); i++) versions.add(response.get(i).getAsJsonObject());
        } else {
            String targetMc = currentMcVersion();
            for (int i = 0; i < response.size(); i++) {
                JsonObject version = response.get(i).getAsJsonObject();
                if (isMod && !supportsLoader(version, "fabric")) continue;
                if (targetMc != null && !supportsGameVersion(version, targetMc)) continue;
                versions.add(version);
            }
            if (versions.isEmpty() && isMod) {
                for (int i = 0; i < response.size(); i++) {
                    JsonObject version = response.get(i).getAsJsonObject();
                    if (supportsLoader(version, "fabric")) versions.add(version);
                }
            }
            if (versions.isEmpty()) {
                for (int i = 0; i < response.size(); i++) versions.add(response.get(i).getAsJsonObject());
            }
        }
        String[] names = new String[versions.size()];
        String[] ids = new String[versions.size()];
        String[] mcNames = new String[versions.size()];
        String[] urls = new String[versions.size()];
        String[] hashes = new String[versions.size()];
        ModDetail.Dependencies[][] dependencies = new ModDetail.Dependencies[versions.size()][];

        for (int i=0; i<versions.size(); ++i) {
            JsonObject version = versions.get(i);
            names[i] = version.get("name") != null ? version.get("name").getAsString() : version.get("version_number").getAsString();
            ids[i] = version.get("id").getAsString();
            try {
                JsonArray dependenciesJsonArray = version.getAsJsonArray("dependencies");
                dependencies[i] = new ModDetail.Dependencies[dependenciesJsonArray.size()];
                for (int i1 = 0; i1 < dependenciesJsonArray.size(); ++i1) {
                    JsonObject obj = dependenciesJsonArray.get(i1).getAsJsonObject();
                    dependencies[i][i1] = new ModDetail.Dependencies(
                            GsonJsonUtils.getStringSafe(obj, "project_id"),
                            GsonJsonUtils.getStringSafe(obj, "version_id"),
                            GsonJsonUtils.getStringSafe(obj, "file_name"),
                            GsonJsonUtils.getStringSafe(obj, "dependency_type")
                    );
                }
            } catch (Exception ignored) {}

            JsonArray gameVersions = version.get("game_versions").getAsJsonArray();
            mcNames[i] = gameVersions.size() > 0 ? gameVersions.get(0).getAsString() : "";
            urls[i] = version.get("files").getAsJsonArray().get(0).getAsJsonObject().get("url").getAsString();
            JsonObject hashesMap = version.get("files").getAsJsonArray().get(0).getAsJsonObject()
                    .get("hashes").getAsJsonObject();
            if(hashesMap == null || hashesMap.get("sha1") == null){
                hashes[i] = null;
                continue;
            }
            hashes[i] = hashesMap.get("sha1").getAsString();
        }

        return new ModDetail(item, names, ids, mcNames, urls, hashes, dependencies);
    }

    private static String currentMcVersion() {
        try {
            MinecraftProfile profile = LauncherProfiles.getCurrentProfile();
            if (profile != null && profile.lastVersionId != null) {
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(26\\.[0-9]+(?:\\.[0-9]+)?|1\\.[0-9]+(?:\\.[0-9]+)?)").matcher(profile.lastVersionId);
                if (matcher.find()) return matcher.group(1);
            }
        } catch (Throwable ignored) {
        }
        return "26.4.1";
    }

    private static boolean supportsLoader(JsonObject version, String loader) {
        JsonArray loaders = version.getAsJsonArray("loaders");
        if (loaders == null) return false;
        for (JsonElement element : loaders) {
            if (loader.equalsIgnoreCase(element.getAsString())) return true;
        }
        return false;
    }

    private static boolean supportsGameVersion(JsonObject version, String targetMc) {
        JsonArray gameVersions = version.getAsJsonArray("game_versions");
        if (gameVersions == null) return false;
        boolean fallbackMatch = false;
        for (JsonElement element : gameVersions) {
            String v = element.getAsString();
            if (v.equals(targetMc)) return true;
            if (targetMc.startsWith(v + ".") || v.startsWith(targetMc + ".")) fallbackMatch = true;
        }
        return fallbackMatch;
    }

    private void fillInMissingModItemData(ModItem item) {
        if (!(item.title == null || item.description == null || item.imageUrl == null)) return;
        JsonObject projectResponse = mApiHandler.get(String.format("project/%s", item.id), JsonObject.class);
        if (projectResponse == null) return;
        if (item.title == null) {
            JsonElement title = projectResponse.get("title");
            item.title = title != null ? title.getAsString() : "";
        }
        if (item.description == null) {
            JsonElement description = projectResponse.get("description");
            item.description = description != null ? description.getAsString() : "";
        }
        if (item.imageUrl == null) {
            JsonElement imageUrl = projectResponse.get("icon_url");
            item.imageUrl = imageUrl != null ? imageUrl.getAsString() : null;
        }
    }

    @Override
    public ModLoader installMod(ModDetail modDetail, int selectedVersion) throws IOException{
        if (!modDetail.isModpack && !"modpack".equals(modDetail.projectType)) {
            return installModFile(modDetail, selectedVersion);
        }
        return ModpackInstaller.installModpack(modDetail, selectedVersion, this::installMrpack);
    }

    private ModLoader installModFile(ModDetail modDetail, int selectedVersion) throws IOException {
        String url = modDetail.versionUrls[selectedVersion];
        if (url == null || url.isEmpty()) throw new IOException("未找到可下载的模组文件");
        String fileName;
        try {
            fileName = new File(URI.create(url).getPath()).getName();
        } catch (Exception exception) {
            fileName = "mod-" + System.currentTimeMillis() + ".jar";
        }
        String projectType = modDetail.projectType == null ? "mod" : modDetail.projectType;
        String folder = "resourcepack".equals(projectType) ? "resourcepacks"
                : "shader".equals(projectType) ? "shaderpacks" : "mods";
        if (fileName.isEmpty()) fileName = "download-" + System.currentTimeMillis() + ("mods".equals(folder) ? ".jar" : ".zip");
        if ("mods".equals(folder) && !fileName.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) fileName += ".jar";
        LauncherProfiles.load();
        MinecraftProfile profile = LauncherProfiles.getCurrentProfile();
        File gameDir = Tools.getGameDirPath(profile);
        File modsDir = new File(gameDir, folder);
        if (!modsDir.isDirectory() && !modsDir.mkdirs()) throw new IOException("无法创建 " + folder + " 文件夹");
        File target = new File(modsDir, fileName);
        ProgressLayout.setProgress(ProgressLayout.INSTALL_MODPACK, 10, R.string.global_download);
        DownloadUtils.downloadFile(url, target);
        ProgressLayout.clearProgress(ProgressLayout.INSTALL_MODPACK);
        return null;
    }

    @Override
    public ModLoader importModpack(File modpackFile) throws IOException, NoSuchAlgorithmException {
        return ModpackInstaller.importModpack(modpackFile, Constants.SOURCE_MODRINTH, this::installMrpack);
    }

    private static ModLoader createInfo(ModrinthIndex modrinthIndex) {
        if(modrinthIndex == null) return null;
        Map<String, String> dependencies = modrinthIndex.dependencies;
        String mcVersion = dependencies.get("minecraft");
        if(mcVersion == null) return null;
        String modLoaderVersion;
        if((modLoaderVersion = dependencies.get("forge")) != null) {
            return new ModLoader(ModLoader.MOD_LOADER_FORGE, modLoaderVersion, mcVersion);
        }
        if((modLoaderVersion = dependencies.get("fabric-loader")) != null) {
            return new ModLoader(ModLoader.MOD_LOADER_FABRIC, modLoaderVersion, mcVersion);
        }
        if((modLoaderVersion = dependencies.get("quilt-loader")) != null) {
            return new ModLoader(ModLoader.MOD_LOADER_QUILT, modLoaderVersion, mcVersion);
        }
        if((modLoaderVersion = dependencies.get("neoforge")) != null) {
            return new ModLoader(ModLoader.MOD_LOADER_NEOFORGE, modLoaderVersion, mcVersion);
        }
        return null;
    }

    private ModLoader installMrpack(File mrpackFile, File instanceDestination) throws IOException {
        try (ZipFile modpackZipFile = new ZipFile(mrpackFile)){
            ModrinthIndex modrinthIndex = Tools.GLOBAL_GSON.fromJson(
                    Tools.read(ZipUtils.getEntryStream(modpackZipFile, "modrinth.index.json")),
                    ModrinthIndex.class);
            
            ModDownloader modDownloader = new ModDownloader(instanceDestination);
            for(ModrinthIndex.ModrinthIndexFile indexFile : modrinthIndex.files) {
                modDownloader.submitDownload(indexFile.fileSize, indexFile.path, indexFile.hashes.sha1, indexFile.downloads);
            }
            modDownloader.awaitFinish(new DownloaderProgressWrapper(R.string.modpack_download_downloading_mods, ProgressLayout.INSTALL_MODPACK));
            ProgressLayout.setProgress(ProgressLayout.INSTALL_MODPACK, 0, R.string.modpack_download_applying_overrides, 1, 2);
            ZipUtils.zipExtract(modpackZipFile, "overrides/", instanceDestination);
            ProgressLayout.setProgress(ProgressLayout.INSTALL_MODPACK, 50, R.string.modpack_download_applying_overrides, 2, 2);
            ZipUtils.zipExtract(modpackZipFile, "client-overrides/", instanceDestination);
            return createInfo(modrinthIndex);
        }
    }

    class ModrinthSearchResult extends SearchResult {
    }
}
