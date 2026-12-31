package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Sidebar menu with scrolling, animated cards. */
public class NovaMenu extends GuiScreen {
    private static final String[] TABS = {"Mods", "Cosmetics", "Boost", "Settings", "Tools"};
    private static final int ROWS = 7;
    private static int tab;

    private static final class Item {
        final Supplier<String> label;
        final BooleanSupplier state;
        final Runnable click;
        float knob;
        float hover;

        Item(Supplier<String> label, BooleanSupplier state, Runnable click) {
            this.label = label;
            this.state = state;
            this.click = click;
            knob = state != null && state.getAsBoolean() ? 1F : 0F;
        }
    }

    private final List<Item> items = new ArrayList<Item>();
    private final long openedAt = Minecraft.getSystemTime();
    private long lastFrame = openedAt;
    private int scroll;
    private int left;
    private int top;

    @Override
    public void initGui() {
        items.clear();
        if (tab == 0) {
            for (int i : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 32, 33, 34, 35, 36, 37, 38, 39, 40, 24, 25, 26}) module(i);
        } else if (tab == 1) {
            action(() -> "Cape: " + Capes.STYLES[NovaClient.cape], () -> {
                NovaClient.cape = (NovaClient.cape + 1) % Capes.STYLES.length;
                NovaClient.saveOption("Cape style", NovaClient.cape);
                Capes.reload();
            });
            for (int i = 9; i <= 23; i++) module(i);
        } else if (tab == 2) {
            for (int i = 27; i <= 31; i++) module(i);
        } else if (tab == 3) {
            action(() -> "Color: " + NovaClient.COLORS[NovaClient.accent], () -> {
                NovaClient.accent = (NovaClient.accent + 1) % NovaClient.COLORS.length;
                NovaClient.saveOption("Accent", NovaClient.accent);
            });
            action(() -> "Blur: " + NovaClient.BLUR_LEVELS[NovaClient.blur], NovaClient::nextBlurLevel);
            action(() -> "Keys: " + new String[]{"Small", "Normal", "Large"}[NovaClient.keySize], () -> {
                NovaClient.keySize = (NovaClient.keySize + 1) % 3;
                NovaClient.saveOption("Key size", NovaClient.keySize);
            });
            action(() -> "Crosshair: " + Pvp.CROSSHAIRS[Pvp.crosshair], () -> {
                Pvp.crosshair = (Pvp.crosshair + 1) % Pvp.CROSSHAIRS.length;
                NovaClient.saveOption("Crosshair", Pvp.crosshair);
            });
            action(() -> "Profile: " + (NovaClient.profile + 1), NovaClient::nextProfile);
            action(() -> "Particle: " + Pvp.PARTICLES[Pvp.particle], () -> {
                Pvp.particle = (Pvp.particle + 1) % Pvp.PARTICLES.length;
                NovaClient.saveOption("Particle", Pvp.particle);
            });
            option("Tag background", () -> Visuals.tagBackground,
                    () -> NovaClient.saveOption("Tag background", Visuals.tagBackground = !Visuals.tagBackground));
            option("Mouse keys", () -> NovaClient.mouseKeys,
                    () -> NovaClient.saveOption("Mouse keys", NovaClient.mouseKeys = !NovaClient.mouseKeys));
            option("Space key", () -> NovaClient.spaceKey,
                    () -> NovaClient.saveOption("Space key", NovaClient.spaceKey = !NovaClient.spaceKey));
            option("Score numbers", () -> NovaClient.scoreNumbers,
                    () -> NovaClient.saveOption("Score numbers", NovaClient.scoreNumbers = !NovaClient.scoreNumbers));
        } else {
            action(() -> "Move HUD", () -> mc.displayGuiScreen(new NovaHudEditor(this)));
            action(() -> "Waypoints", () -> mc.displayGuiScreen(new WaypointScreen(this)));
            action(() -> "Friends", () -> mc.displayGuiScreen(new NovaFriends(this)));
            action(() -> "Get Mods", () -> mc.displayGuiScreen(new NovaStore(this, true)));
            action(() -> "Get Packs", () -> mc.displayGuiScreen(new NovaStore(this, false)));
        }
        scroll = 0;
    }

    private void module(int i) {
        option(NovaClient.NAMES[i], () -> NovaClient.enabled[i], () -> NovaClient.toggle(i));
    }

    private void option(String name, BooleanSupplier state, Runnable click) {
        items.add(new Item(() -> name, state, click));
    }

    private void action(Supplier<String> label, Runnable click) {
        items.add(new Item(label, null, click));
    }

    private int maxScroll() {
        return Math.max(0, (items.size() + 1) / 2 - ROWS);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, Math.min(maxScroll(), scroll + (wheel < 0 ? 1 : -1)));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        float step = Math.min(1F, (now - lastFrame) / 80F);
        lastFrame = now;
        float t = Math.min(1F, (now - openedAt) / 250F);
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        left = width / 2 - 158;
        top = height / 2 - 100 + (int) ((1F - ease) * 40);
        int accent = NovaClient.accentColor();

        drawRect(0, 0, width, height, (int) (ease * 150) << 24);
        rounded(left, top, 316, 200, 0xF2101016);
        rounded(left, top, 78, 200, 0xFF17171F);
        fontRendererObj.drawStringWithShadow("SE", left + 10, top + 10, accent);
        fontRendererObj.drawStringWithShadow("client", left + 10 + fontRendererObj.getStringWidth("SE"), top + 10,
                0xFFFFFF);
        for (int i = 0; i < TABS.length; i++) {
            int y = top + 28 + i * 22;
            if (tab == i) rounded(left + 6, y, 66, 18, accent);
            else if (inside(mouseX, mouseY, left + 6, y, 66, 18)) rounded(left + 6, y, 66, 18, 0xFF262633);
            fontRendererObj.drawStringWithShadow(TABS[i], left + 13, y + 5, 0xFFFFFF);
        }

        fontRendererObj.drawStringWithShadow(TABS[tab], left + 86, top + 10, 0xFFFFFF);
        if (maxScroll() > 0) {
            fontRendererObj.drawString("Scroll for more", left + 228, top + 10, 0x777788);
            int bar = 154 * ROWS / ((items.size() + 1) / 2);
            rounded(left + 311, top + 28 + (154 - bar) * scroll / maxScroll(), 3, bar, accent);
        }
        for (int n = scroll * 2; n < items.size() && n < (scroll + ROWS) * 2; n++) {
            Item item = items.get(n);
            int x = left + 84 + (n % 2) * 113;
            int y = top + 28 + (n / 2 - scroll) * 22;
            item.hover += ((inside(mouseX, mouseY, x, y, 110, 19) ? 1F : 0F) - item.hover) * step;
            rounded(x, y, 110, 19, mix(0xFF1C1C26, 0xFF30303F, item.hover));
            String label = fontRendererObj.trimStringToWidth(item.label.get(), item.state == null ? 104 : 82);
            fontRendererObj.drawString(label, x + 5, y + 6, 0xE8E8F0);
            if (item.state != null) {
                item.knob += ((item.state.getAsBoolean() ? 1F : 0F) - item.knob) * step;
                rounded(x + 89, y + 5, 18, 9, mix(0xFF44444F, accent, item.knob));
                rounded(x + 90 + (int) (item.knob * 9), y + 6, 7, 7, 0xFFFFFFFF);
            }
        }
        if (tab == 1) {
            fontRendererObj.drawString("F5 to see them", left + 86, top + 187, 0x777788);
        } else if (tab == 2) {
            fontRendererObj.drawString("For more FPS, add OptiFine", left + 86, top + 187, 0x777788);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) return;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, left + 6, top + 28 + i * 22, 66, 18)) {
                tab = i;
                initGui();
                return;
            }
        }
        for (int n = scroll * 2; n < items.size() && n < (scroll + ROWS) * 2; n++) {
            if (inside(mouseX, mouseY, left + 84 + (n % 2) * 113, top + 28 + (n / 2 - scroll) * 22, 110, 19)) {
                items.get(n).click.run();
                return;
            }
        }
    }

    static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Rectangle with the corner pixels cut to look rounded. */
    static void rounded(int x, int y, int w, int h, int color) {
        drawRect(x + 2, y, x + w - 2, y + 1, color);
        drawRect(x + 1, y + 1, x + w - 1, y + 2, color);
        drawRect(x, y + 2, x + w, y + h - 2, color);
        drawRect(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        drawRect(x + 2, y + h - 1, x + w - 2, y + h, color);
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
