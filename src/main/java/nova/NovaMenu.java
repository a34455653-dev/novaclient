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

/** Mod menu: icon bar on top, filter tabs, and a card per module with a heart, a gear and an on/off button. */
public class NovaMenu extends GuiScreen {
    private static final int[] MODS = {0, 1, 2, 3, 5, 6, 7, 8, 33, 34, 35, 36, 37, 38, 39, 40, 24, 25, 63,
            41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 52, 53, 26, 56};
    private static final int[] COSMETICS = {9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23,
            65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 81, 82, 83, 84, 85, 86, 87, 88, 89, 90, 91, 92, 93, 94};
    private static final int[] QOL = {80, 57, 58, 59, 4, 32, 54, 60, 61, 62, 64, 51};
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
            "A spiral of stars", "Twin rockets with flames", "A cap that spins",
            "Off: the mouse wheel cannot change slots", "Golden energy flames", "Circling snowflakes and ice",
            "Dark swirling smoke", "Spinning rainbow ribbons", "Falling cherry petals", "Headband with fluttering tails",
            "Cloth mask over your mouth", "Metal arm with glowing joints", "Red energy around your hands",
            "Orbiting planets above your head", "Space ripples where you hit (only you)",
            "Lightning where you kill (only you)", "A soul rises where you kill (only you)",
            "Confetti where you kill (only you)"};
    private static final String[][] FILTERS = {{"All", "HUD", "PvP", "Visual"}, {"Profile 1", "Profile 2", "Profile 3"},
            {"QoL", "Boost", "Client", "Tools"}};
    private static final int[] PVP = {4, 8, 32, 34, 35, 36, 37, 38, 40, 52, 53};
    private static final int CARD_H = 64;
    private static ItemStack[] icons;
    private static int tab;
    private static int filter;
    private static boolean favouritesOnly;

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
    private int left, top, w, h, rows, columns, cardW;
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
                Items.glowstone_dust, Items.ender_eye, Items.fireworks, Items.iron_helmet, Items.lead, Items.glowstone_dust, Items.snowball, Items.coal, Items.dye, Items.cake,
                Items.banner, Items.leather_helmet, Items.iron_ingot, Items.blaze_powder, Items.nether_star,
                Items.ender_pearl, Items.blaze_rod, Items.ghast_tear, Items.firework_charge};
        ItemStack[] out = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) out[i] = stack(items[i]);
        return out;
    }

    /** Makes the next opened menu start on the cosmetics page. */
    static void showCosmetics() {
        tab = 1;
    }

    @Override
    public void initGui() {
        if (icons == null) icons = icons();
        Keyboard.enableRepeatEvents(true);
        layout();
        String text = search == null ? "" : search.getText();
        search = new GuiTextField(0, fontRendererObj, 0, 0, 80, 10);
        search.setEnableBackgroundDrawing(false);
        search.setText(text);
        search.setFocused(true);
        build();
    }

    private float zoom() {
        return NovaClient.MENU_SCALES[NovaClient.menuSize];
    }

    /** The menu is laid out in its own units and then drawn at the chosen size. */
    private void layout() {
        w = Math.min((int) (width / zoom()) - 12, 452);
        h = Math.min((int) (height / zoom()) - 8, 280);
        left = ((int) (width / zoom()) - w) / 2;
        top = ((int) (height / zoom()) - h) / 2;
        columns = Math.max(2, Math.min(4, (w - 16) / 96));
        cardW = (w - 20 - (columns - 1) * 6) / columns;
        rows = Math.max(1, (h - 66 + 6) / (CARD_H + 6));
    }

    private void resize(int step) {
        NovaClient.menuSize = Math.max(0, Math.min(NovaClient.MENU_SCALES.length - 1, NovaClient.menuSize + step));
        NovaClient.saveOption("Menu size", NovaClient.menuSize);
        layout();
        scroll = Math.min(scroll, maxScroll());
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private void build() {
        tiles.clear();
        scroll = 0;
        filter = tab == 1 ? NovaClient.profile : Math.min(filter, FILTERS[tab].length - 1);
        String query = search.getText().trim().toLowerCase();
        if (!query.isEmpty()) {
            for (int i = 0; i < NovaClient.NAMES.length; i++) {
                if ((NovaClient.NAMES[i] + " " + ABOUT[i]).toLowerCase().contains(query)) module(i);
            }
        } else if (tab == 0) {
            for (int i : MODS) {
                boolean hud = Style.isHud(i);
                boolean pvp = contains(PVP, i);
                if (filter == 0 || (filter == 1 && hud) || (filter == 2 && pvp) || (filter == 3 && !hud && !pvp)) {
                    module(i);
                }
            }
        } else if (tab == 1) {
            if (!favouritesOnly) {
                action(Items.skull, () -> "Skins & Sync", "Your skin and what your friends see",
                        () -> mc.displayGuiScreen(new SyncScreen(this)));
                action(Items.banner, () -> "Capes", "See all animated capes",
                        () -> mc.displayGuiScreen(new CapeScreen(this)));
            }
            for (int i : COSMETICS) module(i);
        } else {
            settings();
        }
        if (tab < 2) {
            // Hearted modules come first
            java.util.Collections.sort(tiles, new java.util.Comparator<Tile>() {
                @Override
                public int compare(Tile a, Tile b) {
                    return (favourite(b) ? 1 : 0) - (favourite(a) ? 1 : 0);
                }
            });
        }
    }

    private static boolean contains(int[] values, int value) {
        for (int v : values) {
            if (v == value) return true;
        }
        return false;
    }

    private static boolean favourite(Tile tile) {
        return tile.module >= 0 && NovaClient.favourites.contains(NovaClient.NAMES[tile.module]);
    }

    private void settings() {
                if (filter == 0) {
            for (int i : QOL) module(i);
        } else if (filter == 1) {
            for (int i = 27; i <= 31; i++) module(i);
            module(55);
            String[] video = Extras.videoLabels();
            for (int i = 0; i < video.length; i++) {
                final int index = i;
                action(Items.redstone, () -> Extras.videoLabels()[index], "Video setting",
                        () -> Extras.changeVideo(index));
            }
        } else if (filter == 2) {
            action(Items.painting, () -> "Start Themes", "Pick an animated start screen",
                    () -> mc.displayGuiScreen(new ThemeScreen(this)));
            action(Items.dye, () -> "Menu: " + Ui.THEMES[Ui.theme], "Colors of this menu", () -> {
                Ui.theme = (Ui.theme + 1) % Ui.THEMES.length;
                NovaClient.saveOption("Theme", Ui.theme);
            });
            action(Items.map, () -> "Size: " + (int) (zoom() * 100) + "%", "Size of this menu", () -> {
                resize(NovaClient.menuSize == NovaClient.MENU_SCALES.length - 1 ? -NovaClient.menuSize : 1);
            });
            action(Items.book, () -> "Profile " + (NovaClient.profile + 1), "Three saved setups",
                    NovaClient::nextProfile);
            action(Items.skull, () -> "Skins & Sync", "Skin, group code and friends",
                    () -> mc.displayGuiScreen(new SyncScreen(this)));
            action(Items.sign, () -> "Menus: " + (NovaClient.customMenus ? "SEclient" : "Vanilla"),
                    "Pause and options screens", () -> NovaClient.saveOption("Custom menus",
                            NovaClient.customMenus = !NovaClient.customMenus));
            // These need a world to be loaded
            if (mc.theWorld != null) {
                action(Items.painting, () -> "Move HUD", "Drag things around the screen",
                        () -> mc.displayGuiScreen(new NovaHudEditor(this)));
            }
        } else {
            if (mc.theWorld != null) {
                action(Items.name_tag, () -> "Friends", "Chat with friends and open your world",
                        () -> mc.displayGuiScreen(new NovaFriends(this)));
                action(Items.map, () -> "Waypoints", "Add and remove saved places",
                        () -> mc.displayGuiScreen(new WaypointScreen(this)));
            }
            action(Items.comparator, () -> "Keybinds", "Change any key",
                    () -> mc.displayGuiScreen(new GuiControls(this, mc.gameSettings)));
            action(Items.painting, () -> "Resource Packs", "Enable and order your packs",
                    () -> mc.displayGuiScreen(new GuiScreenResourcePacks(this)));
            action(Items.book, () -> "Mods Folder", "Add or remove mod files",
                    () -> Sys.openURL(new File(NovaClient.gameDir, "mods").toURI().toString()));
            action(Items.book, () -> "Client Folder", "Put background.png, cape.png or skin.png here",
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
        if (favouritesOnly && !NovaClient.favourites.contains(NovaClient.NAMES[i])) return;
        tiles.add(new Tile(() -> NovaClient.NAMES[i], () -> NovaClient.enabled[i], () -> NovaClient.toggle(i),
                ABOUT[i], icons[i], i));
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
        return left + 8 + (n % columns) * (cardW + 6);
    }

    private int cardY(int n) {
        return top + 55 + (n / columns - scroll) * (CARD_H + 6);
    }

    /** Icons along the top bar; the ones that need a world are left out on the start screen. */
    private List<Object[]> bar() {
        List<Object[]> items = new ArrayList<Object[]>();
        items.add(new Object[]{Items.comparator, "Settings", (Runnable) () -> open(2)});
        items.add(new Object[]{Items.golden_helmet, "Cosmetics", (Runnable) () -> open(1)});
        items.add(new Object[]{Items.emerald, "Wardrobe",
                (Runnable) () -> mc.displayGuiScreen(new Wardrobe(this))});
        if (mc.theWorld != null) {
            items.add(new Object[]{Items.name_tag, "Friends",
                    (Runnable) () -> mc.displayGuiScreen(new NovaFriends(this))});
            items.add(new Object[]{Items.map, "Edit HUD",
                    (Runnable) () -> mc.displayGuiScreen(new NovaHudEditor(this))});
        }
        items.add(new Object[]{Items.painting, "Themes",
                (Runnable) () -> mc.displayGuiScreen(new ThemeScreen(this))});
        return items;
    }

    private int filterX(int i) {
        return left + 10 + i * 46;
    }

    private int searchX() {
        return left + w - 8 - searchWidth();
    }

    private int searchWidth() {
        return Math.max(50, Math.min(120, w - FILTERS[tab].length * 46 - 44));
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

    @Override
    public void drawScreen(int realX, int realY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        float step = Math.min(1F, (now - lastFrame) / 80F);
        lastFrame = now;
        float t = Math.min(1F, (now - openedAt) / 260F);
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        layout();
        int mouseX = (int) (realX / zoom());
        int mouseY = (int) (realY / zoom());
        int accent = NovaClient.accentColor();

        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, (int) (ease * 130) << 24);
        GlStateManager.pushMatrix();
        GlStateManager.scale(zoom(), zoom(), 1F);
        GlStateManager.translate(0, (1F - ease) * 24, 0);

        // Top bar
        Ui.round(left, top, 80, 24, 5, tab == 0 ? accent : Ui.card());
        drawGrid(left + 8, top + 8);
        fontRendererObj.drawStringWithShadow("MOD MENU", left + 22, top + 8, 0xFFFFFF);
        List<Object[]> items = bar();
        for (int i = 0; i < items.size(); i++) {
            int x = left + 86 + i * 30;
            String name = (String) items.get(i)[1];
            boolean selected = (tab == 2 && name.equals("Settings")) || (tab == 1 && name.equals("Cosmetics"));
            boolean over = inside(mouseX, mouseY, x, top, 26, 24);
            Ui.round(x, top, 26, 24, 5, selected ? accent : over ? Ui.cardHover() : Ui.card());
            item(stack((Item) items.get(i)[0]), x + 13, top + 12, 1F);
            if (over) fontRendererObj.drawStringWithShadow(name, x, top - 10, 0xFFFFFF);
        }
        flat(mouseX, mouseY, left + w - 40, top + 3, 18, 18, "-", Ui.card());
        flat(mouseX, mouseY, left + w - 19, top + 3, 18, 18, "+", Ui.card());

        // Main panel
        Ui.round(left, top + 28, w, h - 28, 7, Ui.bg());
        boolean searching = !search.getText().trim().isEmpty();
        for (int i = 0; i < FILTERS[tab].length; i++) {
            flat(mouseX, mouseY, filterX(i), top + 34, 42, 15, FILTERS[tab][i],
                    filter == i && !searching ? accent : Ui.card());
        }
        int sw = searchWidth();
        Ui.round(searchX(), top + 34, sw, 15, 4, Ui.card());
        search.width = sw - 10;
        search.xPosition = searchX() + 6;
        search.yPosition = top + 38;
        search.drawTextBox();
        if (search.getText().isEmpty()) fontRendererObj.drawString("Search", searchX() + 12, top + 38, 0x666677);
        if (tab < 2) {
            Ui.round(searchX() - 20, top + 34, 16, 15, 4, favouritesOnly ? accent : Ui.card());
            heart(searchX() - 15, top + 39, 0xFFFFFFFF);
        }

        String about = "";
        for (int n = scroll * columns; n < tiles.size() && n < (scroll + rows) * columns; n++) {
            Tile tile = tiles.get(n);
            int x = cardX(n);
            int y = cardY(n);
            boolean over = inside(mouseX, mouseY, x, y, cardW, CARD_H);
            if (over) about = tile.about;
            tile.hover += ((over ? 1F : 0F) - tile.hover) * step;
            card(tile, x, y, mouseX, mouseY, accent);
        }
        if (tiles.isEmpty()) drawCenteredString(fontRendererObj, "Nothing here", left + w / 2, top + 90, 0x888899);
        if (maxScroll() > 0) {
            float area = rows * (CARD_H + 6) - 6;
            float bar = area * rows / totalRows();
            Ui.round(left + w - 6, top + 55, 3, area, 1.5F, Ui.card());
            Ui.round(left + w - 6, top + 55 + (area - bar) * scroll / maxScroll(), 3, bar, 1.5F, accent);
        }
        if (tab == 2 && filter == 2 && !searching) {
            for (int i = 0; i < NovaClient.COLORS.length; i++) {
                int x = left + 10 + i * 15;
                int color = i == 6 ? java.awt.Color.HSBtoRGB((now % 3000L) / 3000F, 0.7F, 1F) : swatch(i);
                if (NovaClient.accent == i) Ui.round(x - 2, top + h - 12, 12, 12, 6, 0xFFFFFFFF);
                Ui.round(x, top + h - 10, 8, 8, 4, color);
            }
        } else {
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(about, w - 16), left + 9, top + h - 10,
                    0x9999AA);
        }
        GlStateManager.popMatrix();
    }

    private void card(Tile tile, int x, int y, int mouseX, int mouseY, int accent) {
        boolean on = tile.state != null && tile.state.getAsBoolean();
        Ui.round(x, y, cardW, CARD_H, 5, mix(Ui.card(), Ui.cardHover(), tile.hover));
        Ui.outline(x, y, cardW, CARD_H, 5, mix(0xFF2A2A34, accent, tile.hover));
        boolean grey = tile.state != null && !on;
        fontRendererObj.drawString(fontRendererObj.trimStringToWidth(tile.label.get(), cardW - 22), x + 6, y + 6,
                grey ? 0x9A9AA6 : 0xFFFFFF);
        if (tile.module >= 0) {
            Ui.round(x + cardW - 15, y + 3, 12, 12, 3, Ui.side());
            heart(x + cardW - 12, y + 7, favourite(tile) ? 0xFFFF4466 : 0xFF6A6A76);
        }
        item(tile.icon, x + cardW / 2F, y + 30 - tile.hover * 2, 1.6F);
        int by = y + CARD_H - 19;
        if (tile.module >= 0) {
            Ui.round(x + 5, by, 16, 14, 3,
                    inside(mouseX, mouseY, x + 5, by, 16, 14) ? Ui.cardHover() : Ui.side());
            gear(x + 13, by + 7, Ui.side());
            boolean locked = Shop.locked(tile.module);
            flat(mouseX, mouseY, x + 25, by, cardW - 30, 14, locked ? "Locked" : on ? "Enabled" : "Disabled",
                    locked ? 0xFF6A5210 : on ? 0xFF1F7A3A : Ui.side());
        } else {
            flat(mouseX, mouseY, x + 5, by, cardW - 10, 14, "Open", Ui.side());
        }
    }

    private void item(ItemStack stack, float cx, float cy, float size) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0);
        GlStateManager.scale(size, size, 1F);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, -8, -8);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.popMatrix();
    }

    private static void drawGrid(int x, int y) {
        for (int i = 0; i < 4; i++) drawRect(x + i % 2 * 5, y + i / 2 * 5, x + i % 2 * 5 + 3, y + i / 2 * 5 + 3, -1);
    }

    private static void heart(int x, int y, int color) {
        drawRect(x, y, x + 2, y + 1, color);
        drawRect(x + 3, y, x + 5, y + 1, color);
        drawRect(x - 1, y + 1, x + 6, y + 3, color);
        drawRect(x, y + 3, x + 5, y + 4, color);
        drawRect(x + 1, y + 4, x + 4, y + 5, color);
        drawRect(x + 2, y + 5, x + 3, y + 6, color);
    }

    private static void gear(int x, int y, int hole) {
        for (int i = 0; i < 8; i++) {
            float dx = (float) Math.cos(i * Math.PI / 4) * 4;
            float dy = (float) Math.sin(i * Math.PI / 4) * 4;
            Ui.round(x + dx - 1, y + dy - 1, 2, 2, 0.5F, 0xFFD0D0DA);
        }
        Ui.round(x - 3.5F, y - 3.5F, 7, 7, 3.5F, 0xFFD0D0DA);
        Ui.round(x - 1.5F, y - 1.5F, 3, 3, 1.5F, hole);
    }

    /** A flat button with small centred text; lightens under the mouse. */
    private void flat(int mouseX, int mouseY, int x, int y, int bw, int bh, String text, int color) {
        Ui.round(x, y, bw, bh, 3, inside(mouseX, mouseY, x, y, bw, bh) ? mix(color, 0xFFFFFFFF, 0.15F) : color);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + bw / 2F, y + bh / 2F - 3, 0);
        GlStateManager.scale(0.75F, 0.75F, 1F);
        drawCenteredString(fontRendererObj, text, 0, 0, 0xFFFFFF);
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
        float part = (mouseY - top - 55 - bar / 2) / (area - bar);
        scroll = Math.round(Math.max(0F, Math.min(1F, part)) * maxScroll());
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragging && maxScroll() > 0) dragTo((int) (mouseY / zoom()));
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
    }

    private void open(int page) {
        tab = page;
        filter = 0;
        search.setText("");
        build();
    }

    @Override
    protected void mouseClicked(int realX, int realY, int button) throws IOException {
        if (button != 0 && button != 1) return;
        int mouseX = (int) (realX / zoom());
        int mouseY = (int) (realY / zoom());
        if (maxScroll() > 0 && inside(mouseX, mouseY, left + w - 8, top + 55, 8, rows * (CARD_H + 6))) {
            dragging = true;
            dragTo(mouseY);
            return;
        }
        if (inside(mouseX, mouseY, left, top, 80, 24)) {
            open(0);
            return;
        }
        List<Object[]> items = bar();
        for (int i = 0; i < items.size(); i++) {
            if (inside(mouseX, mouseY, left + 86 + i * 30, top, 26, 24)) {
                ((Runnable) items.get(i)[2]).run();
                return;
            }
        }
        if (inside(mouseX, mouseY, left + w - 40, top + 3, 18, 18)) {
            resize(-1);
            return;
        }
        if (inside(mouseX, mouseY, left + w - 19, top + 3, 18, 18)) {
            resize(1);
            return;
        }
        for (int i = 0; i < FILTERS[tab].length; i++) {
            if (inside(mouseX, mouseY, filterX(i), top + 34, 42, 15)) {
                filter = i;
                if (tab == 1) NovaClient.switchProfile(i);
                search.setText("");
                build();
                return;
            }
        }
        if (tab < 2 && inside(mouseX, mouseY, searchX() - 20, top + 34, 16, 15)) {
            favouritesOnly = !favouritesOnly;
            build();
            return;
        }
        if (tab == 2 && filter == 2 && search.getText().trim().isEmpty()) {
            for (int i = 0; i < NovaClient.COLORS.length; i++) {
                if (inside(mouseX, mouseY, left + 10 + i * 15, top + h - 10, 8, 8)) {
                    NovaClient.accent = i;
                    NovaClient.saveOption("Accent", i);
                    return;
                }
            }
        }
        for (int n = scroll * columns; n < tiles.size() && n < (scroll + rows) * columns; n++) {
            int x = cardX(n);
            int y = cardY(n);
            if (!inside(mouseX, mouseY, x, y, cardW, CARD_H)) continue;
            Tile tile = tiles.get(n);
            if (tile.module < 0) {
                tile.click.run();
            } else if (inside(mouseX, mouseY, x + cardW - 15, y + 3, 12, 12)) {
                NovaClient.toggleFavourite(NovaClient.NAMES[tile.module]);
                build();
            } else if (button == 1 || inside(mouseX, mouseY, x + 5, y + CARD_H - 19, 16, 14)) {
                mc.displayGuiScreen(new StyleScreen(this, tile.module));
            } else if (Shop.locked(tile.module)) {
                mc.displayGuiScreen(new Wardrobe(this));
            } else {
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
