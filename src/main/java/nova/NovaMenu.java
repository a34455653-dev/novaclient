package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Sidebar menu with search, descriptions, themes and animated cards. */
public class NovaMenu extends GuiScreen {
    private static final String[] TABS = {"Mods", "Cosmetics", "Boost", "Settings", "Tools"};
    private static final int[] MODS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 32, 33, 34, 35, 36, 37, 38, 39, 40, 24, 25, 26,
            41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 56};
    private static final String[] ABOUT = {
            "Frames per second", "Left and right clicks per second", "Shows the keys you press",
            "Your position in the world", "Sprint without holding the key", "Your delay to the server",
            "Trailing blur when you move", "Armor and durability", "Hold C to zoom in", "Glowing spinning halo",
            "Rainbow cone hat", "Feathered wings that flap", "Golden crown with jewels", "Curved devil horns",
            "Cat ears that twitch", "Waving animated cape", "Gems that orbit you", "Rising sparkles",
            "Red dragon wings", "Classic top hat", "Headphones with music bars", "Ring of fire",
            "A cloud that snows on you", "A small flying companion", "Movable, styled scoreboard",
            "Saved places with beams (B)", "Animated main menu", "Simpler leaves and graphics", "Turns clouds off",
            "Minimal particles", "Turns smooth lighting off", "Skips mobs over 40 blocks away",
            "Sneak without holding the key", "Active potions and time left", "Distance of your last hit",
            "Hits in a row", "Your own crosshair style", "Colored outline on blocks", "Hold V to look around",
            "Styled player names", "Extra particles on hit",
            "The real time", "Which way you face", "Biome you are in", "Game memory in use", "Blocks per second",
            "Arrows you carry", "Healing potions you carry", "Time since launch", "IP of this server",
            "In-game day number", "Time before each message", "Warns under 3 hearts", "Warns at 10% durability",
            "No zoom when sprinting", "15 FPS while tabbed out", "Animated world loading"};
    private static int tab;

    private static final class Item {
        final Supplier<String> label;
        final BooleanSupplier state;
        final Runnable click;
        final String about;
        float knob;
        float hover;

        Item(Supplier<String> label, BooleanSupplier state, Runnable click, String about) {
            this.label = label;
            this.state = state;
            this.click = click;
            this.about = about;
            knob = state != null && state.getAsBoolean() ? 1F : 0F;
        }
    }

    private final List<Item> items = new ArrayList<Item>();
    private final long openedAt = Minecraft.getSystemTime();
    private long lastFrame = openedAt;
    private GuiTextField search;
    private int scroll;
    private int left, top, w, h, rows, cardWidth;
    private float tabY = -1;
    private boolean dragging;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        w = Math.min(width - 12, 410);
        h = Math.min(height - 12, 250);
        rows = Math.max(1, (h - 68) / 30);
        cardWidth = (w - 92 - 22) / 2;
        String text = search == null ? "" : search.getText();
        search = new GuiTextField(0, fontRendererObj, 0, 0, 96, 10);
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
        items.clear();
        scroll = 0;
        String query = search.getText().trim().toLowerCase();
        if (!query.isEmpty()) {
            for (int i = 0; i < NovaClient.NAMES.length; i++) {
                if ((NovaClient.NAMES[i] + " " + ABOUT[i]).toLowerCase().contains(query)) module(i);
            }
        } else if (tab == 0) {
            for (int i : MODS) module(i);
        } else if (tab == 1) {
            action(() -> "Cape: " + Capes.STYLES[NovaClient.cape], "See all animated capes",
                    () -> mc.displayGuiScreen(new CapeScreen(this)));
            for (int i = 9; i <= 23; i++) module(i);
        } else if (tab == 2) {
            for (int i = 27; i <= 31; i++) module(i);
            module(55);
            String[] video = Extras.videoLabels();
            for (int i = 0; i < video.length; i++) {
                final int index = i;
                action(() -> Extras.videoLabels()[index], "Video setting", () -> Extras.changeVideo(index));
            }
        } else if (tab == 3) {
            action(() -> "Theme: " + Ui.THEMES[Ui.theme], "Background style of the client", () -> {
                Ui.theme = (Ui.theme + 1) % Ui.THEMES.length;
                NovaClient.saveOption("Theme", Ui.theme);
            });
            action(() -> "Profile: " + (NovaClient.profile + 1), "Three saved setups", NovaClient::nextProfile);
            action(() -> "Blur: " + NovaClient.BLUR_LEVELS[NovaClient.blur], "Motion blur strength",
                    NovaClient::nextBlurLevel);
            action(() -> "Keys: " + new String[]{"Small", "Normal", "Large"}[NovaClient.keySize],
                    "Keystrokes size", () -> {
                        NovaClient.keySize = (NovaClient.keySize + 1) % 3;
                        NovaClient.saveOption("Key size", NovaClient.keySize);
                    });
            action(() -> "Crosshair: " + Pvp.CROSSHAIRS[Pvp.crosshair], "Custom crosshair shape", () -> {
                Pvp.crosshair = (Pvp.crosshair + 1) % Pvp.CROSSHAIRS.length;
                NovaClient.saveOption("Crosshair", Pvp.crosshair);
            });
            action(() -> "Particle: " + Pvp.PARTICLES[Pvp.particle], "Type of hit particle", () -> {
                Pvp.particle = (Pvp.particle + 1) % Pvp.PARTICLES.length;
                NovaClient.saveOption("Particle", Pvp.particle);
            });
            option("Tag background", "Box behind custom nametags", () -> Visuals.tagBackground,
                    () -> NovaClient.saveOption("Tag background", Visuals.tagBackground = !Visuals.tagBackground));
            option("Mouse keys", "LMB and RMB in keystrokes", () -> NovaClient.mouseKeys,
                    () -> NovaClient.saveOption("Mouse keys", NovaClient.mouseKeys = !NovaClient.mouseKeys));
            option("Space key", "Jump bar in keystrokes", () -> NovaClient.spaceKey,
                    () -> NovaClient.saveOption("Space key", NovaClient.spaceKey = !NovaClient.spaceKey));
            option("Score numbers", "Red numbers on the scoreboard", () -> NovaClient.scoreNumbers,
                    () -> NovaClient.saveOption("Score numbers", NovaClient.scoreNumbers = !NovaClient.scoreNumbers));
        } else {
            action(() -> "Move HUD", "Drag things around the screen",
                    () -> mc.displayGuiScreen(new NovaHudEditor(this)));
            action(() -> "Waypoints", "Add and remove saved places",
                    () -> mc.displayGuiScreen(new WaypointScreen(this)));
            action(() -> "Keybinds", "Change any key, including SEclient's",
                    () -> mc.displayGuiScreen(new GuiControls(this, mc.gameSettings)));
            action(() -> "Resource Packs", "Enable and order your packs",
                    () -> mc.displayGuiScreen(new GuiScreenResourcePacks(this)));
            action(() -> "Mods Folder", "Add or remove mod files",
                    () -> OpenGlHelper.openFile(new File(NovaClient.gameDir, "mods")));
            action(() -> "Client Folder", "Put background.png or cape.png here",
                    () -> OpenGlHelper.openFile(Capes.folder()));
            action(() -> "Friends", "Message players on this server",
                    () -> mc.displayGuiScreen(new NovaFriends(this)));
            action(() -> "Get Mods", "Download 1.8.9 mods", () -> mc.displayGuiScreen(new NovaStore(this, true)));
            action(() -> "Get Packs", "Download texture packs",
                    () -> mc.displayGuiScreen(new NovaStore(this, false)));
        }
    }

    private void module(int i) {
        option(NovaClient.NAMES[i], ABOUT[i], () -> NovaClient.enabled[i], () -> NovaClient.toggle(i));
    }

    private void option(String name, String about, BooleanSupplier state, Runnable click) {
        items.add(new Item(() -> name, state, click, about));
    }

    private void action(Supplier<String> label, String about, Runnable click) {
        items.add(new Item(label, null, click, about));
    }

    private int maxScroll() {
        return Math.max(0, (items.size() + 1) / 2 - rows);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, Math.min(maxScroll(), scroll + (wheel < 0 ? 1 : -1)));
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (search.textboxKeyTyped(c, key)) build();
        else super.keyTyped(c, key);
    }

    /** Puts the middle of the scrollbar thumb under the mouse. */
    private void dragTo(int mouseY) {
        float area = rows * 30 - 4;
        float bar = area * rows / ((items.size() + 1) / 2);
        float part = (mouseY - top - 34 - bar / 2) / (area - bar);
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

    private int cardX(int n) {
        return left + 98 + (n % 2) * (cardWidth + 6);
    }

    private int cardY(int n) {
        return top + 34 + (n / 2 - scroll) * 30;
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

        drawRect(0, 0, width, height, (int) (ease * 150) << 24);
        Ui.round(left, top, w, h, 12, Ui.bg());
        Ui.round(left + 4, top + 4, 86, h - 8, 9, Ui.side());

        Ui.round(left + 12, top + 12, 16, 16, 5, accent);
        fontRendererObj.drawStringWithShadow("SE", left + 14, top + 16, 0xFFFFFF);
        fontRendererObj.drawStringWithShadow("client", left + 33, top + 16, 0xFFFFFF);

        float target = top + 38 + tab * 22;
        tabY = tabY < 0 ? target : tabY + (target - tabY) * step;
        Ui.round(left + 10, tabY, 74, 18, 6, accent);
        for (int i = 0; i < TABS.length; i++) {
            int y = top + 38 + i * 22;
            if (tab != i && inside(mouseX, mouseY, left + 10, y, 74, 18)) Ui.round(left + 10, y, 74, 18, 6, Ui.cardHover());
            fontRendererObj.drawStringWithShadow(TABS[i], left + 18, y + 5, 0xFFFFFF);
        }

        boolean searching = !search.getText().trim().isEmpty();
        fontRendererObj.drawStringWithShadow(searching ? "Results" : TABS[tab], left + 98, top + 14, 0xFFFFFF);
        Ui.round(left + w - 118, top + 8, 110, 18, 9, Ui.card());
        search.xPosition = left + w - 108;
        search.yPosition = top + 13;
        search.drawTextBox();
        if (search.getText().isEmpty()) {
            fontRendererObj.drawString("Type to search", left + w - 101, top + 13, 0x666677);
        }

        String about = "";
        for (int n = scroll * 2; n < items.size() && n < (scroll + rows) * 2; n++) {
            Item item = items.get(n);
            int x = cardX(n);
            int y = cardY(n);
            boolean over = inside(mouseX, mouseY, x, y, cardWidth, 26);
            if (over) about = item.about;
            item.hover += ((over ? 1F : 0F) - item.hover) * step;
            boolean on = item.state != null && item.state.getAsBoolean();
            Ui.round(x, y, cardWidth, 26, 7, mix(Ui.card(), Ui.cardHover(), item.hover));
            if (on) Ui.round(x + 2, y + 7, 2, 12, 1, accent);
            String label = fontRendererObj.trimStringToWidth(item.label.get(),
                    cardWidth - (item.state == null ? 14 : 34));
            fontRendererObj.drawStringWithShadow(label, x + 7, y + 9, 0xF0F0F8);
            if (item.state != null) {
                item.knob += ((on ? 1F : 0F) - item.knob) * step;
                Ui.round(x + cardWidth - 25, y + 8, 19, 10, 5, mix(0xFF4A4A57, accent, item.knob));
                Ui.round(x + cardWidth - 24 + item.knob * 9, y + 9, 8, 8, 4, 0xFFFFFFFF);
            } else {
                fontRendererObj.drawString(">", x + cardWidth - 11, y + 9, accent);
            }
        }
        if (items.isEmpty()) drawCenteredString(fontRendererObj, "Nothing found", left + (w + 90) / 2, top + 60, 0x888899);
        if (maxScroll() > 0) {
            float area = rows * 30 - 4;
            float bar = area * rows / ((items.size() + 1) / 2);
            Ui.round(left + w - 9, top + 34, 5, area, 2.5F, Ui.card());
            Ui.round(left + w - 9, top + 34 + (area - bar) * scroll / maxScroll(), 5, bar, 2.5F, accent);
        }

        if (tab == 3 && !searching) {
            for (int i = 0; i < NovaClient.COLORS.length; i++) {
                int x = left + 98 + i * 18;
                int color = i == 6 ? java.awt.Color.HSBtoRGB((now % 3000L) / 3000F, 0.7F, 1F) : swatch(i);
                if (NovaClient.accent == i) Ui.round(x - 2, top + h - 22, 16, 16, 8, 0xFFFFFFFF);
                Ui.round(x, top + h - 20, 12, 12, 6, color);
            }
            if (!about.isEmpty()) {
                fontRendererObj.drawString(fontRendererObj.trimStringToWidth(about, w - 240), left + 230,
                        top + h - 18, 0x9999AA);
            }
        } else {
            String hint = about.isEmpty() ? (tab == 1 ? "Press F5 to see cosmetics" : "") : about;
            fontRendererObj.drawString(hint, left + 98, top + h - 18, 0x9999AA);
        }
    }

    private static int swatch(int i) {
        int[] values = {0x7C5CFF, 0x2D8CFF, 0xFF4455, 0x2ECC71, 0xFF66C4, 0xF5B301};
        return 0xFF000000 | values[i];
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) return;
        if (maxScroll() > 0 && inside(mouseX, mouseY, left + w - 12, top + 34, 11, rows * 30 - 4)) {
            dragging = true;
            dragTo(mouseY);
            return;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, left + 10, top + 38 + i * 22, 74, 18)) {
                tab = i;
                search.setText("");
                build();
                return;
            }
        }
        if (tab == 3 && search.getText().trim().isEmpty()) {
            for (int i = 0; i < NovaClient.COLORS.length; i++) {
                if (inside(mouseX, mouseY, left + 98 + i * 18, top + h - 20, 12, 12)) {
                    NovaClient.accent = i;
                    NovaClient.saveOption("Accent", i);
                    return;
                }
            }
        }
        for (int n = scroll * 2; n < items.size() && n < (scroll + rows) * 2; n++) {
            if (inside(mouseX, mouseY, cardX(n), cardY(n), cardWidth, 26)) {
                items.get(n).click.run();
                return;
            }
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
