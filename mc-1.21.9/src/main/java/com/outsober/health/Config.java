package com.outsober.health;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("outsober_health.json");
    private static Config instance = new Config();

    public boolean enabled = true;
    /** 0 = вы и противник, 1 = только вы, 2 = только противник */
    public int mode = 0;
    public int selfColor = 0x55FF55;
    public int enemyColor = 0xFF5555;
    /** Смещение от исходной точки (над шкалой сытости), в пикселях GUI. */
    public int offsetX = 0;
    public int offsetY = 0;

    public static Config get() { return instance; }

    public static void reset() {
        Config d = new Config();
        d.enabled = instance.enabled; // включённость при сбросе не трогаем
        instance = d;
        save();
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) instance = c;
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException ignored) { }
    }
}
