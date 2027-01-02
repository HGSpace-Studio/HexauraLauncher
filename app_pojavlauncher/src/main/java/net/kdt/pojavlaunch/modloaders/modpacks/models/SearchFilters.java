package net.kdt.pojavlaunch.modloaders.modpacks.models;

import org.jetbrains.annotations.Nullable;

/**
 * Search filters, passed to APIs
 */
public class SearchFilters {
    public boolean isModpack;
    public String projectType = "mod";
    public String name;
    @Nullable public String mcVersion;
    public String sortIndex = "relevance";
    public String loader = "";
    public String category = "";
    public String projectId = "";
    public int offset = 0;
    public int limit = 20;

}
