package com.example.beautymod;

import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Цвета и визуальные настройки. -1 означает "как в игре". */
public final class Settings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("beautymod.properties");
    private static final Properties P = new Properties();
    static {
        try (var in = Files.newInputStream(FILE)) { P.load(in); } catch (Exception ignored) {}
    }
    public static int get(String key, int def) {
        try { return Integer.parseInt(P.getProperty(key)); } catch (Exception e) { return def; }
    }
    public static void set(String key, int value) {
        P.setProperty(key, String.valueOf(value));
        try (var out = Files.newOutputStream(FILE)) { P.store(out, "beautymod"); } catch (Exception ignored) {}
    }
}
