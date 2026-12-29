package com.example.beautymod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;

/** Свои PNG складываются в небольшой ресурс-пак, который мод включает сам. */
public final class CustomSkins {
    private static final Path PACK = FabricLoader.getInstance().getGameDir()
            .resolve("resourcepacks/beautymod_custom");
    private static final Path TEXTURES = PACK.resolve("assets/minecraft/textures");

    private static Path file(Item item) {
        return TEXTURES.resolve("item/" + BuiltInRegistries.ITEM.getKey(item).getPath() + ".png");
    }

    public static void add(Item target, Path png) throws IOException {
        String name = png.getFileName().toString().toLowerCase();
        boolean armor = name.endsWith("_layer_1.png") || name.endsWith("_layer_2.png");
        Path to = armor ? TEXTURES.resolve("models/armor/" + name) : file(target);
        Files.createDirectories(to.getParent());
        Files.copy(png, to, StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(PACK.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":34,\"description\":\"Beauty Mod: свои скины\"}}");
        apply();
    }

    public static void remove(Item item) {
        try {
            if (Files.deleteIfExists(file(item))) apply();
        } catch (IOException e) {
            System.err.println("[beautymod] " + e);
        }
    }

    private static void apply() {
        Minecraft mc = Minecraft.getInstance();
        var repo = mc.getResourcePackRepository();
        repo.reload();
        var ids = new ArrayList<>(repo.getSelectedIds());
        if (ids.contains("file/beautymod_custom")) mc.reloadResourcePacks();
        else {
            ids.add("file/beautymod_custom");
            repo.setSelected(ids);
            mc.options.updateResourcePacks(repo);
        }
    }
}
