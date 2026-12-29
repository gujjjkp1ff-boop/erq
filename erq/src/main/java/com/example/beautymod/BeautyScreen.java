package com.example.beautymod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BeautyScreen extends Screen {
    private static final int BG = 0xE81C1B22, SIDE = 0xF0141319, ROW = 0xFF2C2A36, HOVER = 0xFF3E3B4D,
            TEXT = 0xFFF5F3FA, DIM = 0xFF9D99AD;
    private static final String[] TABS = {"Тотем", "Мечи", "Булава", "Броня", "PvP",
            "Мир", "Цвет меню", "Мои паки", "Каталог"};
    private static final int WORLD = 5, COLOR = 6, PACKS = 7, CATALOG = 8;
    // Что меняем в каждой категории
    private static final Item[][] TARGETS = {
            {Items.TOTEM_OF_UNDYING},
            {Items.NETHERITE_SWORD, Items.DIAMOND_SWORD, Items.IRON_SWORD, Items.GOLDEN_SWORD},
            {Items.MACE},
            {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS,
                    Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
            {Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.BOW, Items.CROSSBOW, Items.END_CRYSTAL}};
    // Варианты внешнего вида
    private static final Item[][] LOOKS = {
            {Items.POPPY, Items.RED_MUSHROOM, Items.NETHER_STAR, Items.HEART_OF_THE_SEA, Items.AMETHYST_SHARD, Items.BLAZE_ROD, Items.ECHO_SHARD},
            {Items.NETHERITE_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD, Items.IRON_SWORD, Items.BLAZE_ROD, Items.END_ROD, Items.BONE},
            {Items.NETHERITE_AXE, Items.BREEZE_ROD, Items.BLAZE_ROD, Items.END_ROD},
            {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS, Items.TURTLE_HELMET, Items.CARVED_PUMPKIN, Items.ELYTRA},
            {Items.APPLE, Items.GOLDEN_CARROT, Items.ENDER_EYE, Items.HEART_OF_THE_SEA, Items.NETHER_STAR, Items.FIRE_CHARGE}};

    private record Click(int x, int y, int w, int h, Runnable action) {}
    private final List<Click> clicks = new ArrayList<>();

    private int tab, target, scroll, maxScroll, left, top, w, h, cx, cw, areaTop, areaBottom;
    private boolean clipping;
    private EditBox search;
    private String query = "", status = "";
    private List<Modrinth.Pack> catalog;

    public BeautyScreen() { super(Component.literal("Beauty")); }

    private static int accent() { return 0xFF000000 | Settings.get("accent", 0x6FE0B7); }

    @Override
    protected void init() {
        w = Math.min(460, width - 10);
        h = Math.min(270, height - 10);
        left = (width - w) / 2;
        top = (height - h) / 2;
        cx = left + 86;
        cw = w - 86 - 106;
        if (tab >= PACKS) {
            search = new EditBox(font, cx, top + 10, cw, 16, Component.literal("Поиск"));
            search.setValue(query);
            search.setHint(Component.literal(tab == CATALOG ? "Поиск, затем Enter" : "Поиск"));
            search.setResponder(t -> query = t);
            addRenderableWidget(search);
        }
        minecraft.getResourcePackRepository().reload();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        // без размытия, чтобы было видно изменения в мире
        g.fill(left, top, left + w, top + h, BG);
        g.fill(left, top, left + 80, top + h, SIDE);
        g.fill(left, top, left + w, top + 2, accent());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        clicks.clear();
        clipping = false;
        g.drawString(font, "Beauty skins", left + 8, top + 10, accent(), false);
        int step = Math.min(22, (h - 30) / TABS.length);
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            button(g, left + 4, top + 26 + i * step, 72, step - 3, TABS[i], i == tab, mx, my, () -> open(n));
        }
        areaTop = top + (tab >= PACKS ? 32 : 10);
        areaBottom = top + h - 18;
        if (tab < WORLD) skins(g, mx, my);
        clipping = true;
        g.enableScissor(cx, areaTop, cx + cw, areaBottom);
        if (tab < WORLD) grid(g, mx, my);
        else if (tab == WORLD) world(g, mx, my);
        else if (tab == COLOR) picker(g, areaTop, "Цвет меню", "accent", mx, my);
        else if (tab == PACKS) packs(g, areaTop, areaBottom, mx, my);
        else catalog(g, areaTop, areaBottom, mx, my);
        g.disableScissor();
        clipping = false;
        preview(g, mx, my);
        String hint = !status.isEmpty() ? status : !Modrinth.starterStatus.isEmpty() ? Modrinth.starterStatus
                : tab < WORLD ? "Свой скин: перетащи PNG в окно" : "";
        g.drawString(font, font.plainSubstrByWidth(hint, cw), cx, top + h - 12, DIM, false);
    }

    private void click(int x, int y, int bw, int bh, Runnable action) {
        if (clipping) {
            int y2 = Math.min(y + bh, areaBottom);
            y = Math.max(y, areaTop);
            bh = y2 - y;
        }
        if (bh > 0) clicks.add(new Click(x, y, bw, bh, action));
    }

    private void button(GuiGraphics g, int x, int y, int bw, int bh, String label, boolean on,
                        int mx, int my, Runnable action) {
        boolean hover = inside(x, y, bw, bh, mx, my);
        g.fill(x, y, x + bw, y + bh, on ? accent() : hover ? HOVER : ROW);
        String text = font.plainSubstrByWidth(label, bw - 4);
        g.drawString(font, text, x + (bw - font.width(text)) / 2, y + (bh - 8) / 2, on ? 0xFF121117 : TEXT, false);
        click(x, y, bw, bh, action);
    }

    /** Ряд вещей, скин которых меняем. */
    private void skins(GuiGraphics g, int mx, int my) {
        Item[] list = TARGETS[tab];
        int cols = Math.max(1, cw / 24);
        for (int i = 0; i < list.length; i++) {
            int n = i, x = cx + i % cols * 24, y = top + 10 + i / cols * 24;
            button(g, x, y, 22, 22, "", i == target, mx, my, () -> { target = n; scroll = 0; });
            g.renderItem(new ItemStack(list[i]), x + 3, y + 3);
        }
        areaTop = top + 16 + (list.length + cols - 1) / cols * 24;
    }

    private void grid(GuiGraphics g, int mx, int my) {
        Item base = TARGETS[tab][target];
        List<Item> looks = new ArrayList<>(List.of(base));
        for (Item item : LOOKS[tab]) if (item != base) looks.add(item);
        int cols = Math.max(1, cw / 52);
        Item current = ItemSwaps.visual(new ItemStack(base)).getItem();
        maxScroll = Math.max(0, (looks.size() + cols - 1) / cols * 56 - (areaBottom - areaTop));
        for (int i = 0; i < looks.size(); i++) {
            Item look = looks.get(i);
            int x = cx + i % cols * 52, y = areaTop + i / cols * 56 - scroll;
            boolean on = look == current;
            g.fill(x, y, x + 48, y + 52, on ? accent() : inside(x, y, 48, 52, mx, my) ? HOVER : ROW);
            g.fill(x + 1, y + 1, x + 47, y + 51, inside(x, y, 48, 52, mx, my) ? HOVER : ROW);
            // карточка "Стандарт" показывает свой текущий PNG, если он есть
            g.pose().pushPose();
            g.pose().translate(x + 8, y + 4, 0);
            g.pose().scale(2, 2, 1);
            g.renderItem(new ItemStack(look), 0, 0);
            g.pose().popPose();
            String name = i == 0 ? "Стандарт" : look.getDescription().getString();
            g.drawString(font, font.plainSubstrByWidth(name, 44), x + 3, y + 40, TEXT, false);
            click(x, y, 48, 52, () -> {
                if (look == base) CustomSkins.remove(base);
                ItemSwaps.set(base, look);
            });
        }
    }

    private void world(GuiGraphics g, int mx, int my) {
        maxScroll = Math.max(0, 176 - (areaBottom - areaTop));
        int y = areaTop - scroll;
        picker(g, y, "Цвет неба", "sky", mx, my);
        picker(g, y + 52, "Цвет облаков", "cloud", mx, my);
        var clouds = minecraft.options.cloudStatus();
        button(g, cx, y + 108, cw, 20, "Облака: " + clouds.get().name(), false, mx, my, () -> {
            var all = clouds.get().getClass().getEnumConstants();
            clouds.set(all[(clouds.get().ordinal() + 1) % all.length]);
            minecraft.options.save();
        });
        boolean hide = Settings.get("hideFire", 0) == 1;
        button(g, cx, y + 132, cw, 20, hide ? "Огонь на экране: скрыт" : "Огонь на экране: обычный",
                hide, mx, my, () -> Settings.set("hideFire", hide ? 0 : 1));
    }

    private void picker(GuiGraphics g, int y, String title, String key, int mx, int my) {
        g.drawString(font, title, cx, y + 4, TEXT, false);
        button(g, cx + cw - 50, y, 50, 14, "Сброс", false, mx, my,
                () -> Settings.set(key, key.equals("accent") ? 0x6FE0B7 : -1));
        for (int i = 0; i < cw; i++) {
            int rgb = Mth.hsvToRgb(i / (float) cw, 0.55f, 0.95f) & 0xFFFFFF;
            g.fill(cx + i, y + 20, cx + i + 1, y + 40, 0xFF000000 | rgb);
            click(cx + i, y + 20, 1, 20, () -> Settings.set(key, rgb));
        }
    }

    private void preview(GuiGraphics g, int mx, int my) {
        int x = left + w - 100;
        g.fill(x, top + 10, x + 94, top + h - 36, ROW);
        if (minecraft.player != null)
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, top + 14, x + 94, top + h - 40,
                    Math.min(60, h / 4), 0.06f, mx, my, minecraft.player);
        button(g, x, top + h - 30, 94, 22, "Готово", true, mx, my, this::onClose);
    }

    private void packs(GuiGraphics g, int y, int bottom, int mx, int my) {
        var repo = minecraft.getResourcePackRepository();
        List<Pack> list = repo.getAvailablePacks().stream()
                .filter(p -> !p.isRequired() && matches(p.getTitle().getString())).toList();
        maxScroll = Math.max(0, list.size() * 29 + 24 - (bottom - y));
        button(g, cx, y - scroll, cw, 20, "Открыть папку паков", false, mx, my,
                () -> Util.getPlatform().openFile(packDir().toFile()));
        int ry = y + 24 - scroll;
        for (Pack p : list) {
            boolean on = repo.getSelectedIds().contains(p.getId());
            row(g, ry, p.getTitle().getString(), on ? "Включён" : "Выключен");
            button(g, cx + cw - 62, ry + 4, 58, 18, on ? "Убрать" : "Включить", on, mx, my, () -> toggle(p.getId()));
            ry += 29;
        }
    }

    private void row(GuiGraphics g, int y, String title, String sub) {
        g.fill(cx, y, cx + cw, y + 26, ROW);
        g.drawString(font, font.plainSubstrByWidth(title, cw - 72), cx + 5, y + 4, TEXT, false);
        g.drawString(font, font.plainSubstrByWidth(sub, cw - 72), cx + 5, y + 15, DIM, false);
    }

    private void toggle(String id) {
        var repo = minecraft.getResourcePackRepository();
        List<String> ids = new ArrayList<>(repo.getSelectedIds());
        if (!ids.remove(id)) ids.add(id); // последний в списке = высший приоритет
        repo.setSelected(ids);
        minecraft.options.updateResourcePacks(repo);
    }

    private void catalog(GuiGraphics g, int y, int bottom, int mx, int my) {
        if (catalog == null) return;
        maxScroll = Math.max(0, catalog.size() * 29 - (bottom - y));
        int ry = y - scroll;
        for (Modrinth.Pack p : catalog) {
            row(g, ry, p.title(), p.author());
            button(g, cx + cw - 62, ry + 4, 58, 18, "Скачать", false, mx, my, () -> download(p));
            ry += 29;
        }
    }

    private void find() {
        status = "Загружаю каталог...";
        scroll = 0;
        Modrinth.search(query).whenComplete((list, error) -> minecraft.execute(() -> {
            if (error != null) status = "Нет связи с Modrinth. Проверь интернет и нажми Enter";
            else {
                catalog = list;
                status = list.isEmpty() ? "Ничего не найдено" : "Паки с modrinth.com";
            }
        }));
    }

    private void download(Modrinth.Pack p) {
        status = "Скачиваю: " + p.title();
        Modrinth.download(p).whenComplete((name, error) -> minecraft.execute(() -> {
            if (error != null) status = "Не удалось скачать. Попробуй ещё раз";
            else {
                minecraft.getResourcePackRepository().reload();
                status = "Готово! Включи пак во вкладке «Мои паки»";
            }
        }));
    }

    private static Path packDir() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
    }

    @Override
    public void onFilesDrop(List<Path> paths) {
        for (Path p : paths) {
            String name = p.getFileName().toString();
            try {
                if (name.toLowerCase().endsWith(".png") && tab < WORLD) {
                    Item base = TARGETS[tab][target];
                    ItemSwaps.set(base, base);
                    CustomSkins.add(base, p);
                    status = "Скин добавлен";
                } else if (name.toLowerCase().endsWith(".zip")) {
                    Files.createDirectories(packDir());
                    Files.copy(p, packDir().resolve(name));
                    minecraft.getResourcePackRepository().reload();
                    status = "Пак добавлен";
                } else status = "PNG кидай на вкладке вещи, паки в .zip";
            } catch (Exception e) {
                status = "Не удалось добавить файл";
            }
        }
    }

    private void open(int n) {
        tab = n; target = 0; scroll = 0; maxScroll = 0; query = ""; status = "";
        rebuildWidgets();
        if (n == CATALOG) find();
    }

    private boolean matches(String s) { return s.toLowerCase().contains(query.toLowerCase()); }
    private static boolean inside(int x, int y, int bw, int bh, double mx, double my) {
        return mx >= x && mx < x + bw && my >= y && my < y + bh;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (Click c : clicks) {
            if (b == 0 && inside(c.x, c.y, c.w, c.h, mx, my)) {
                c.action.run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (sy * 24)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; }
        if (tab == CATALOG && key == GLFW.GLFW_KEY_ENTER) { find(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
