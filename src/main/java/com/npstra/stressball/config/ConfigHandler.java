package com.npstra.stressball.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.npstra.stressball.StressBall;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class ConfigHandler {
    private static final Logger LOGGER = LogManager.getLogger(StressBall.MODID);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Set<ResourceLocation> itemBlacklist = Collections.emptySet();
    private static Set<ResourceLocation> entityBlacklist = Collections.emptySet();
    private static Set<ResourceLocation> rightClickItems = Collections.emptySet();
    private static Set<ResourceLocation> autoMineItems = Collections.emptySet();

    public static void load(File configDir) {
        File configFile = new File(configDir, "stressball.json");
        if (!configFile.exists()) {
            createDefaultConfig(configFile);
        }

        ConfigData data = null;
        try {
            String json = new String(Files.readAllBytes(configFile.toPath()), StandardCharsets.UTF_8);
            if (json.startsWith("\uFEFF")) {
                json = json.substring(1);
            }
            data = GSON.fromJson(json, ConfigData.class);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to read {}, using defaults", configFile, e);
        }
        if (data == null) {
            data = createDefaultData();
        }
        itemBlacklist = parse(data.itemBlacklist, "itemBlacklist");
        entityBlacklist = parse(data.entityBlacklist, "entityBlacklist");
        rightClickItems = parse(data.rightClickItems, "rightClickItems");
        autoMineItems = parse(data.autoMineItems, "autoMineItems");
    }

    private static Set<ResourceLocation> parse(String[] values, String key) {
        if (values == null || values.length == 0) {
            return Collections.emptySet();
        }
        Set<ResourceLocation> result = new HashSet<>(values.length);
        for (String raw : values) {
            if (raw == null) {
                continue;
            }
            String value = raw.trim();
            if (value.isEmpty()) {
                continue;
            }
            try {
                result.add(new ResourceLocation(value));
            } catch (RuntimeException e) {
                LOGGER.warn("Ignoring invalid entry \"{}\" in {} (expected \"namespace:path\")", raw, key);
            }
        }
        return result.isEmpty() ? Collections.emptySet() : result;
    }

    private static ConfigData createDefaultData() {
        ConfigData data = new ConfigData();
        data.itemBlacklist = new String[]{
                "cyclicmagic:storage_bag"
        };
        data.entityBlacklist = new String[]{
                "minecraft:item_frame",
                "minecraft:painting",
                "minecraft:armor_stand",
                "minecraft:item"
        };
        data.rightClickItems = new String[]{
                "tconstruct:shuriken",
                "tconevo:tool_sceptre",
                "plustic:laser_gun"
        };
        data.autoMineItems = new String[]{
                "minecraft:diamond_pickaxe",
                "minecraft:diamond_axe",
                "minecraft:diamond_shovel"
        };
        return data;
    }

    private static void createDefaultConfig(File configFile) {
        try (Writer writer = Files.newBufferedWriter(configFile.toPath(), StandardCharsets.UTF_8)) {
            GSON.toJson(createDefaultData(), writer);
        } catch (IOException e) {
            LOGGER.error("Failed to create default config", e);
        }
    }

    public static boolean isItemBlacklisted(ResourceLocation id) {
        return id != null && itemBlacklist.contains(id);
    }

    public static boolean isEntityBlacklisted(ResourceLocation id) {
        return id != null && entityBlacklist.contains(id);
    }

    public static boolean isRightClickItem(ResourceLocation id) {
        return id != null && rightClickItems.contains(id);
    }

    public static boolean isAutoMineItem(ResourceLocation id) {
        return id != null && autoMineItems.contains(id);
    }

    private static class ConfigData {
        String[] itemBlacklist;
        String[] entityBlacklist;
        String[] rightClickItems;
        String[] autoMineItems;
    }
}
