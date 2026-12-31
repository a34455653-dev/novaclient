package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Card for every module: options button and an on/off button, with tabs along the top. */
public class NovaMenu extends GuiScreen {
    private static final String[] TABS = {"Mods", "Cosmetics", "QoL", "Boost", "Settings", "Tools"};
    private static final int[] MODS = {0, 1, 2, 3, 5, 6, 7, 8, 33, 34, 35, 36, 37, 38, 39, 40, 24, 25, 63,
            41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 52, 53, 26, 56};
    private static final int[] COSMETICS = {9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23,
            65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79};
    private static final int[] QOL = {57, 58, 59, 4, 32, 54, 60, 61, 62, 64, 51};
    private static final String[] ABOUT = {
            "Frames per second", "Left and right clicks per second", "Shows the keys you press",
            "Your position in the world", "Sprint without holding the key", "Your delay to the server",
            "Trailing blur when you move", "Armor and durability", "Hold C to zoom in", "Glowing spinning halo",
            "Rainbow cone hat", "Feathered wings that flap", "Golden crown with jewels", "Curved devil horns",
            "Cat ears that twitch", "Waving animated cape", "Gems that orbit you", "Rising sparkles",
            "Red dragon wings", "Classic top hat", "Headphones with music bars", "Ring of fire",
            "A cloud that snows on you", "A small flying companion", "Movable, styled scoreboard",
            "Saved places with beams (B)", "Animated main menu", "Simpler leaves and graphics", "Turns clouds off",
            "Minimal particles", "Turns smooth lighting off", "Skips far away mobs",
            "Sneak without holding the key", "Active potions and time left", "Distance of your last hit",
            "Hits in a row", "Your own crosshair style", "Colored outline on blocks", "Hold V to look around",
            "Styled player names", "Extra particles on hit",
            "The real time", "Which way you face", "Biome you are in", "Game memory in use", "Blocks per second",
            "Arrows you carry", "Healing potions you carry", "Time since launch", "IP of this server",
            "In-game day number", "Time before each message", "Warns under 3 hearts", "Warns at 10% durability",
            "No zoom when sprinting", "15 FPS while tabbed out", "Animated world loading",
            "No camera shake when hit", "Fire stays low on screen", "Mouse without acceleration",
            "See clearly in the dark", "Hides rain and thunder", "Tells where you died", "Countdown above TNT",
            "No pumpkin overlay", "Large flapping wings", "Magic circle at your feet", "Swords that orbit you",
            "Two tilted rings", "Floppy bunny ears", "Burning wings that shed embers", "Floating crystal blades", "A swishing fluffy tail",
            "Two swords on your back", "Notes that float up", "Beating hearts", "Crackling bolts around you",
            "A spiral of stars", "Twin rockets with flames", "A cap that spins"};
    private static final int CARD_W = 92;
    private static final int CARD_H = 76;
    private static ItemStack[] icons;
    private static int tab;

    private static final class Tile {
        final Supplier<String> label;
        final BooleanSupplier state;
        final Runnable click;
        final String about;
        final ItemStack icon;
        final int module;
        float hover;

        Tile(Supplier<String> label, BooleanSupplier state, Runnable click, String about, ItemStack icon, int module) {
            this.label = label;
            this.state = state;
            this.click = click;
            this.about = about;
            this.icon = icon;
            this.module = module;
        }
    }

    private final List<Tile> tiles = new ArrayList<Tile>();
    private final long openedAt = Minecraft.getSystemTime();
    private long lastFrame = openedAt;
    private GuiTextField search;
    private int scroll;
    private int left, top, w, h, rows, columns;
    private boolean dragging;
    private final GuiScreen parent;

    NovaMenu(GuiScreen parent) {
        this.parent = parent;
    }

    private static ItemStack stack(Item item) {
        return new ItemStack(item);
    }

    private static ItemStack[] icons() {
        Item[] items = {Items.clock, Items.stick, Items.comparator, Items.compass, Items.leather_boots,
                Items.repeater, Items.feather, Items.diamond_chestplate, Items.ender_eye, Items.glowstone_dust,
                Items.cake, Items.feather, Items.golden_helmet, Items.blaze_rod, Items.fish, Items.banner,
                Items.emerald, Items.nether_star, Items.blaze_powder, Items.leather_helmet, Items.record_13,
                Items.fire_charge, Items.snowball, Items.ender_pearl, Items.sign, Items.map, Items.painting,
                Item.getItemFromBlock(Blocks.leaves), Items.ghast_tear, Items.gunpowder,
                Item.getItemFromBlock(Blocks.stone), Items.spawn_egg, Items.leather_leggings, Items.potionitem,
                Items.bow, Items.golden_sword, Items.iron_sword, Item.getItemFromBlock(Blocks.glass), Items.spider_eye,
                Items.name_tag, Items.redstone, Items.clock, Items.compass, Item.getItemFromBlock(Blocks.sapling),
                Items.comparator, Items.sugar, Items.arrow, Items.potionitem, Items.bed, Items.writable_book,
                Item.getItemFromBlock(Blocks.daylight_detector), Items.paper, Items.golden_apple, Items.iron_pickaxe,
                Items.fishing_rod, Items.cooked_beef, Items.filled_map, Items.shears, Items.flint_and_steel,
                Items.string, Items.glowstone_dust, Items.water_bucket, Items.bone,
                Item.getItemFromBlock(Blocks.tnt), Item.getItemFromBlock(Blocks.pumpkin), Items.dye,
                Items.enchanted_book, Items.diamond_sword, Items.gold_ingot, Items.rabbit_foot, Items.blaze_powder,
                Items.prismarine_shard, Items.rabbit_hide, Items.iron_sword, Items.record_cat, Items.apple,
                Items.glowstone_dust, Items.ender_eye, Items.fireworks, Items.iron_helmet};
        ItemStack[] out = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) out[i] = stack(items[i]);
        return out;
    }

    @Override
    public void initGui() {
        if (icons == null) icons = icons();
        Keyboard.enableRepeatEvents(true);
        w = Math.min(width - 12, 430);
        h = Math.min(height - 12, 256);
        rows = Math.max(1, (h - 60) / (CARD_H + 6));
        columns = Math.max(1, (w - 20) / (CARD_W + 6));
        String text = search == null ? "" : search.getText();
        search = new GuiTextField(0, fontRendererObj, 0, 0, 80, 10);
        search.setEnableBackgroundDrawing(false);
        search.setText(text);
        search.setFocused(true);
        build();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private void build() {
        tiles.clear();
        scroll = 0;
        String query = search.getText().trim().toLowerCase();
        if (!query.isEmpty()) {
            for (int i = 0; i < NovaClient.NAMES.length; i++) {
                if ((NovaClient.NAMES[i] + " " + ABOUT[i]).toLowerCase().contains(query)) module(i);
            }
        } else if (tab == 0) {
            for (int i : MODS) module(i);
        } else if (tab == 1) {
            action(Items.skull, () -> "Skins & Sync", "Your skin and what your friends see",
                    () -> mc.displayGuiScreen(new SyncScreen(this)));
            action(Items.banner, () -> "Capes", "See all animated capes",
                    () -> mc.displayGuiScreen(new CapeScreen(this)));
            for (int i : COSMETICS) module(i);
        } else if (tab == 2) {
            for (int i : QOL) module(i);
        } else if (tab == 3) {
            for (int i = 27; i <= 31; i++) module(i);
            module(55);
            String[] video = Extras.videoLabels();
            for (int i = 0; i < video.length; i++) {
                final int index = i;
                action(Items.redstone, () -> Extras.videoLabels()[index], "Video setting",
                        () -> Extras.changeVideo(index));
            }
        } else if (tab == 4) {
            action(Items.painting, () -> "Theme: " + Ui.THEMES[Ui.theme], "Background style of the client", () -> {
                Ui.theme = (Ui.theme + 1) % Ui.THEMES.length;
                NovaClient.saveOption("Theme", Ui.theme);
            });
            action(Items.snowball, () -> "Title: " + NovaClient.TITLES[NovaClient.titleStyle], "Start screen animation",
                    () -> {
                        NovaClient.titleStyle = (NovaClient.titleStyle + 1) % NovaClient.TITLES.length;
                        NovaClient.saveOption("Start screen", NovaClient.titleStyle);
                    });
            action(Items.book, () -> "Profile: " + (NovaClient.profile + 1), "Three saved setups",
                    NovaClient::nextProfile);
            action(Items.feather, () -> "Blur: " + NovaClient.BLUR_LEVELS[NovaClient.blur], "Motion blur strength",
                    NovaClient::nextBlurLevel);
            action(Items.comparator, () -> "Keys: " + new String[]{"Small", "Normal", "Large"}[NovaClient.keySize],
                    "Keystrokes size", () -> {
                        NovaClient.keySize = (NovaClient.keySize + 1) % 3;
                        NovaClient.saveOption("Key size", NovaClient.keySize);
                    });
            action(Items.iron_sword, () -> "Aim: " + Pvp.CROSSHAIRS[Pvp.crosshair], "Custom crosshair shape", () -> {
                Pvp.crosshair = (Pvp.crosshair + 1) % Pvp.CROSSHAIRS.length;
                NovaClient.saveOption("Crosshair", Pvp.crosshair);
            });
            action(Items.redstone, () -> Pvp.PARTICLES[Pvp.particle], "Type of hit particle", () -> {
                Pvp.particle = (Pvp.particle + 1) % Pvp.PARTICLES.length;
                NovaClient.saveOption("Particle", Pvp.particle);
            });
            option(Items.name_tag, "Tag box", "Box behind custom nametags", () -> Visuals.tagBackground,
                    () -> NovaClient.saveOption("Tag background", Visuals.tagBackground = !Visuals.tagBackground));
            option(Items.stick, "Mouse keys", "LMB and RMB in keystrokes", () -> NovaClient.mouseKeys,
                    () -> NovaClient.saveOption("Mouse keys", NovaClient.mouseKeys = !NovaClient.mouseKeys));
            option(Items.paper, "Space key", "Jump bar in keystrokes", () -> NovaClient.spaceKey,
                    () -> NovaClient.saveOption("Space key", NovaClient.spaceKey = !NovaClient.spaceKey));
            option(Items.sign, "Score numbers", "Red numbers on the scoreboard", () -> NovaClient.scoreNumbers,
                    () -> NovaClient.saveOption("Score numbers", NovaClient.scoreNumbers = !NovaClient.scoreNumbers));
        } else {
            // These need a world to be loaded
            if (mc.theWorld != null) {
                action(Items.painting, () -> "Move HUD", "Drag things around the screen",
                        () -> mc.displayGuiScreen(new NovaHudEditor(this)));
                action(Items.map, () -> "Waypoints", "Add and remove saved places",
                        () -> mc.displayGuiScreen(new WaypointScreen(this)));
                action(Items.name_tag, () -> "Friends", "Message players on this server",
                        () -> mc.displayGuiScreen(new NovaFriends(this)));
            }
            action(Items.comparator, () -> "Keybinds", "Change any key",
                    () -> mc.displayGuiScreen(new GuiControls(this, mc.gameSettings)));
            action(Items.painting, () -> "Resource Packs", "Enable and order your packs",
                    () -> mc.displayGuiScreen(new GuiScreenResourcePacks(this)));
            action(Items.book, () -> "Mods Folder", "Add or remove mod files",
                    () -> Sys.openURL(new File(NovaClient.gameDir, "mods").toURI().toString()));
            action(Items.book, () -> "Client Folder", "Put background.png or cape.png here",
                    () -> Sys.openURL(Capes.folder().toURI().toString()));
            action(Items.emerald, () -> "Get Mods", "Download 1.8.9 mods",
                    () -> mc.displayGuiScreen(new NovaStore(this, true)));
            action(Items.emerald, () -> "Get Packs", "Download texture packs",
                    () -> mc.displayGuiScreen(new NovaStore(this, false)));
            action(Items.nether_star, () -> "Get OptiFine", "Opens optifine.net: pick 1.8.9, put it in mods",
                    () -> Sys.openURL("https://optifine.net/downloads"));
        }
    }

    private void module(int i) {
        tiles.add(new Tile(() -> NovaClient.NAMES[i], () -> NovaClient.enabled[i], () -> NovaClient.toggle(i),
                ABOUT[i], icons[i], i));
    }

    private void option(Item icon, String name, String about, BooleanSupplier state, Runnable click) {
        tiles.add(new Tile(() -> name, state, click, about, stack(icon), -1));
    }

    private void action(Item icon, Supplier<String> label, String about, Runnable click) {
        tiles.add(new Tile(label, null, click, about, stack(icon), -1));
    }

    private int totalRows() {
        return (tiles.size() + columns - 1) / columns;
    }

    private int maxScroll() {
        return Math.max(0, totalRows() - rows);
    }

    private int cardX(int n) {
        int used = columns * (CARD_W + 6) - 6;
        return left + (w - used) / 2 - 3 + (n % columns) * (CARD_W + 6);
    }

    private int cardY(int n) {
        return top + 48 + (n / columns - scroll) * (CARD_H + 6);
    }

    private int tabWidth() {
        return (w - 16) / TABS.length;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, Math.min(maxScroll(), scroll + (wheel < 0 ? 1 : -1)));
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE && parent != null) mc.displayGuiScreen(parent);
        else if (search.textboxKeyTyped(c, key)) build();
        else super.keyTyped(c, key);
    }

    private static boolean styleable(int module) {
        return module >= 0;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        float step = Math.min(1F, (now - lastFrame) / 80F);
        lastFrame = now;
        float t = Math.min(1F, (now - openedAt) / 250F);
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        left = (width - w) / 2;
        top = (height - h) / 2 + (int) ((1F - ease) * 30);
        int accent = NovaClient.accentColor();

        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, (int) (ease * 150) << 24);
        Ui.round(left, top, w, h, 10, Ui.bg());
        fontRendererObj.drawStringWithShadow("SE", left + 10, top + 9, accent);
        fontRendererObj.drawStringWithShadow("client", left + 10 + fontRendererObj.getStringWidth("SE"), top + 9,
                0xFFFFFF);
        if (mc.theWorld != null) button(mouseX, mouseY, left + w - 172, top + 5, 62, 16, "EDIT HUD", Ui.card());
        Ui.round(left + w - 104, top + 5, 96, 16, 8, Ui.card());
        search.xPosition = left + w - 95;
        search.yPosition = top + 9;
        search.drawTextBox();
        if (search.getText().isEmpty()) fontRendererObj.drawString("Search", left + w - 88, top + 9, 0x666677);

        boolean searching = !search.getText().trim().isEmpty();
        Ui.round(left + 8, top + 25, tabWidth() * TABS.length, 17, 5, Ui.side());
        for (int i = 0; i < TABS.length; i++) {
            int x = left + 8 + i * tabWidth();
            boolean selected = tab == i && !searching;
            if (selected) Ui.round(x, top + 25, tabWidth(), 17, 5, accent);
            else if (inside(mouseX, mouseY, x, top + 25, tabWidth(), 17)) {
                Ui.round(x, top + 25, tabWidth(), 17, 5, Ui.cardHover());
            }
            drawCenteredString(fontRendererObj, TABS[i].toUpperCase(), x + tabWidth() / 2, top + 30, 0xFFFFFF);
        }

        String about = "";
        for (int n = scroll * columns; n < tiles.size() && n < (scroll + rows) * columns; n++) {
            Tile tile = tiles.get(n);
            int x = cardX(n);
            int y = cardY(n);
            boolean over = inside(mouseX, mouseY, x, y, CARD_W, CARD_H);
            if (over) about = tile.about;
            tile.hover += ((over ? 1F : 0F) - tile.hover) * step;
            Ui.round(x, y, CARD_W, CARD_H, 6, mix(Ui.card(), Ui.cardHover(), tile.hover));

            GlStateManager.pushMatrix();
            GlStateManager.translate(x + CARD_W / 2F - 12, y + 7 - tile.hover * 2, 0);
            GlStateManager.scale(1.5F, 1.5F, 1F);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(tile.icon, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
            GlStateManager.popMatrix();

            label(tile.label.get(), x + CARD_W / 2, y + 35);
            if (styleable(tile.module)) button(mouseX, mouseY, x + 5, y + 46, CARD_W - 10, 12, "OPTIONS", Ui.side());
            if (tile.state == null) {
                button(mouseX, mouseY, x + 5, y + 60, CARD_W - 10, 13, "OPEN", accent);
            } else {
                boolean on = tile.state.getAsBoolean();
                button(mouseX, mouseY, x + 5, y + 60, CARD_W - 10, 13, on ? "ENABLED" : "DISABLED",
                        on ? 0xFF2E9E57 : 0xFFA8323E);
            }
        }
        if (tiles.isEmpty()) drawCenteredString(fontRendererObj, "Nothing found", left + w / 2, top + 80, 0x888899);
        if (maxScroll() > 0) {
            float area = rows * (CARD_H + 6) - 6;
            float bar = area * rows / totalRows();
            Ui.round(left + w - 7, top + 48, 4, area, 2F, Ui.card());
            Ui.round(left + w - 7, top + 48 + (area - bar) * scroll / maxScroll(), 4, bar, 2F, accent);
        }
        if (tab == 4 && !searching) {
            for (int i = 0; i < NovaClient.COLORS.length; i++) {
                int x = left + 10 + i * 17;
                int color = i == 6 ? java.awt.Color.HSBtoRGB((now % 3000L) / 3000F, 0.7F, 1F) : swatch(i);
                if (NovaClient.accent == i) Ui.round(x - 2, top + h - 14, 14, 14, 7, 0xFFFFFFFF);
                Ui.round(x, top + h - 12, 10, 10, 5, color);
            }
        } else {
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(about, w - 20), left + 10, top + h - 11,
                    0x9999AA);
        }
    }

    /** A flat button with small centred text; lightens under the mouse. */
    private void button(int mouseX, int mouseY, int x, int y, int bw, int bh, String text, int color) {
        Ui.round(x, y, bw, bh, 3, inside(mouseX, mouseY, x, y, bw, bh) ? mix(color, 0xFFFFFFFF, 0.18F) : color);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + bw / 2F, y + bh / 2F - 3, 0);
        GlStateManager.scale(0.75F, 0.75F, 1F);
        drawCenteredString(fontRendererObj, text, 0, 0, 0xFFFFFF);
        GlStateManager.popMatrix();
    }

    private void label(String text, int centre, int y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(centre, y, 0);
        GlStateManager.scale(0.85F, 0.85F, 1F);
        int max = (int) ((CARD_W - 6) / 0.85F);
        drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(text, max), 0, 0, 0xF0F0F8);
        GlStateManager.popMatrix();
    }

    private static int swatch(int i) {
        int[] values = {0x7C5CFF, 0x2D8CFF, 0xFF4455, 0x2ECC71, 0xFF66C4, 0xF5B301};
        return 0xFF000000 | values[i];
    }

    /** Puts the middle of the scrollbar thumb under the mouse. */
    private void dragTo(int mouseY) {
        float area = rows * (CARD_H + 6) - 6;
        float bar = area * rows / totalRows();
        float part = (mouseY - top - 48 - bar / 2) / (area - bar);
        scroll = Math.round(Math.max(0F, Math.min(1F, part)) * maxScroll());
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragging && maxScroll() > 0) dragTo(mouseY);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0 && button != 1) return;
        if (maxScroll() > 0 && inside(mouseX, mouseY, left + w - 10, top + 48, 10, rows * (CARD_H + 6))) {
            dragging = true;
            dragTo(mouseY);
            return;
        }
        if (mc.theWorld != null && inside(mouseX, mouseY, left + w - 172, top + 5, 62, 16)) {
            mc.displayGuiScreen(new NovaHudEditor(this));
            return;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, left + 8 + i * tabWidth(), top + 25, tabWidth(), 17)) {
                tab = i;
                search.setText("");
                build();
                return;
            }
        }
        if (tab == 4 && search.getText().trim().isEmpty()) {
            for (int i = 0; i < NovaClient.COLORS.length; i++) {
                if (inside(mouseX, mouseY, left + 10 + i * 17, top + h - 12, 10, 10)) {
                    NovaClient.accent = i;
                    NovaClient.saveOption("Accent", i);
                    return;
                }
            }
        }
        for (int n = scroll * columns; n < tiles.size() && n < (scroll + rows) * columns; n++) {
            int x = cardX(n);
            int y = cardY(n);
            if (!inside(mouseX, mouseY, x, y, CARD_W, CARD_H)) continue;
            Tile tile = tiles.get(n);
            boolean options = inside(mouseX, mouseY, x + 5, y + 46, CARD_W - 10, 12);
            if (styleable(tile.module) && (button == 1 || options)) {
                mc.displayGuiScreen(new StyleScreen(this, tile.module));
            } else if (button == 0) {
                tile.click.run();
            }
            return;
        }
    }

    static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static void rounded(int x, int y, int w, int h, int color) {
        Ui.round(x, y, w, h, 7, color);
    }

    private static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (a >> shift) & 0xFF;
            int to = (b >> shift) & 0xFF;
            out |= (int) (from + (to - from) * t) << shift;
        }
        return out;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
