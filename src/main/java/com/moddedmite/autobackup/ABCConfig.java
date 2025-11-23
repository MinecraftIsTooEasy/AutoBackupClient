package com.moddedmite.autobackup;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fi.dy.masa.malilib.config.ConfigTab;
import fi.dy.masa.malilib.config.ConfigUtils;
import fi.dy.masa.malilib.config.SimpleConfigs;
import fi.dy.masa.malilib.config.options.ConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigInteger;
import fi.dy.masa.malilib.util.JsonUtils;

import java.util.ArrayList;
import java.util.List;

public class ABCConfig extends SimpleConfigs {
    public static final ConfigBoolean BackupWorld = new ConfigBoolean("autobackup.BackupWorld", true);
    public static final ConfigInteger BackupDelay = new ConfigInteger("autobackup.BackupDelay", 1200, 60, Integer.MAX_VALUE, false, "autobackup.BackupDelay");
    public static final ConfigInteger MaxBackupCount = new ConfigInteger("autobackup.MaxBackupCount", 10, 1, 100, false, "");
    public static final ConfigBoolean BackupDats = new ConfigBoolean("autobackup.BackupDats", true, "autobackup.BackupDats.comment");
    public static final ConfigInteger DatsBackupDelay = new ConfigInteger("autobackup.DatsBackupDelay", 300, 60, Integer.MAX_VALUE, false, "autobackup.DatsBackupDelay");
    public static final ConfigInteger MaxDatsBackupCount = new ConfigInteger("autobackup.MaxDatsBackupCount", 20, 1, 100, false, "");

    private static final ABCConfig Instance;
    public static final List<ConfigBase<?>> world;
    public static final List<ConfigBase<?>> dats;
    public static final List<ConfigTab> tabs = new ArrayList<>();

    public ABCConfig() {
        super("AutoBackupClient", null, world);
    }

    static {
        world = List.of(BackupWorld, BackupDelay, MaxBackupCount);
        dats = List.of(BackupDats, DatsBackupDelay, MaxDatsBackupCount);
        tabs.add(new ConfigTab("AutoBackupClient.world", world));
        tabs.add(new ConfigTab("AutoBackupClient.dats", dats));
        Instance = new ABCConfig();
    }

    public static ABCConfig getInstance() {
        return Instance;
    }

    @Override
    public List<ConfigTab> getConfigTabs() {
        return tabs;
    }

    @Override
    public void save() {
        JsonObject root = new JsonObject();
        ConfigUtils.writeConfigBase(root, "World", world);
        ConfigUtils.writeConfigBase(root, "dats", dats);
        JsonUtils.writeJsonToFile(root, this.optionsFile);
    }

    @Override
    public void load() {
        if (!this.optionsFile.exists()) {
            this.save();
        } else {
            JsonElement jsonElement = JsonUtils.parseJsonFile(this.optionsFile);
            if (jsonElement != null && jsonElement.isJsonObject()) {
                JsonObject root = jsonElement.getAsJsonObject();
                ConfigUtils.readConfigBase(root, "World", world);
                ConfigUtils.readConfigBase(root, "dats", dats);
            }
        }
    }
}
