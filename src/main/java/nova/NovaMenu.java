package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Animated menu with HUD and Cosmetics tabs. */
public class NovaMenu extends GuiScreen {
    private static final int[][] TABS = {{0, 1, 2, 3, 4, 5, 6, 7, 8}, {9, 10, 11, 12, 13, 14, 15, 16, 17}};
    private static final String[] TAB_NAMES = {"Modules", "Cosmetics"};
    private static final String[] ACTIONS = {"Get Mods", "Get Packs", "Move HUD", "Friends"};
    private static int tab;

    private final long openedAt = Minecraft.getSystemTime();
    private final float[] knob = new float[NovaClient.NAMES.length];
    private final float[] hover = new float[NovaClient.NAMES.length];
    private long lastFrame = Minecraft.getSystemTime();
    private int left;
    private int top;

    public NovaMenu() {
        for (int i = 0; i < knob.length; i++) knob[i] = NovaClient.enabled[i] ? 1F : 0F;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        float step = Math.min(1F, (now - lastFrame) / 80F);
        lastFrame = now;

        // Ease-out slide when the menu opens
        float t = Math.min(1F, (now - openedAt) / 220F);
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        left = width / 2 - 155;
        top = height / 2 - 102 + (int) ((1F - ease) * 40);

        drawRect(0, 0, width, height, (int) (ease * 140) << 24);
        rounded(left, top, 310, 204, 0xF0121218);
        rounded(left + 8, top + 6, 3, 12, 0xFF7C5CFF);
        fontRendererObj.drawStringWithShadow("Nova Client", left + 16, top + 8, 0xFFFFFF);

        for (int i = 0; i < TAB_NAMES.length; i++) {
            int x = left + 8 + i * 149;
            rounded(x, top + 24, 145, 16, tab == i ? 0xFF7C5CFF : 0xFF22222C);
            drawCenteredString(fontRendererObj, TAB_NAMES[i], x + 72, top + 28, 0xFFFFFF);
        }

        int[] items = TABS[tab];
        for (int n = 0; n < items.length; n++) {
            int i = items[n];
            int x = left + 8 + (n % 2) * 149;
            int y = top + 46 + (n / 2) * 24;
            hover[i] += ((inside(mouseX, mouseY, x, y, 145, 21) ? 1F : 0F) - hover[i]) * step;
            knob[i] += ((NovaClient.enabled[i] ? 1F : 0F) - knob[i]) * step;
            rounded(x, y, 145, 21, mix(0xFF1C1C25, 0xFF2E2E3E, hover[i]));
            String name = i == 6 ? "Blur: " + NovaClient.BLUR_LEVELS[NovaClient.blur] : NovaClient.NAMES[i];
            fontRendererObj.drawString(name, x + 7, y + 7, 0xE8E8F0);
            rounded(x + 115, y + 5, 22, 11, mix(0xFF44444F, 0xFF7C5CFF, knob[i]));
            rounded(x + 117 + (int) (knob[i] * 11), y + 7, 7, 7, 0xFFFFFFFF);
        }
        String hint = tab == 1 ? "F5 to view" : "Right-click Blur: strength";
        fontRendererObj.drawString(hint, left + 302 - fontRendererObj.getStringWidth(hint), top + 8, 0x9999AA);

        for (int i = 0; i < ACTIONS.length; i++) {
            int x = left + 8 + i * 74;
            boolean over = inside(mouseX, mouseY, x, top + 178, 72, 18);
            rounded(x, top + 178, 72, 18, over ? 0xFF7C5CFF : 0xFF22222C);
            drawCenteredString(fontRendererObj, ACTIONS[i], x + 36, top + 183, 0xFFFFFF);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button == 1 && tab == 0 && inside(mouseX, mouseY, left + 8, top + 46 + 3 * 24, 145, 21)) {
            NovaClient.nextBlurLevel();
        }
        if (button != 0) return;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            if (inside(mouseX, mouseY, left + 8 + i * 149, top + 24, 145, 16)) tab = i;
        }
        int[] items = TABS[tab];
        for (int n = 0; n < items.length; n++) {
            if (inside(mouseX, mouseY, left + 8 + (n % 2) * 149, top + 46 + (n / 2) * 24, 145, 21)) {
                NovaClient.toggle(items[n]);
            }
        }
        for (int i = 0; i < ACTIONS.length; i++) {
            if (!inside(mouseX, mouseY, left + 8 + i * 74, top + 178, 72, 18)) continue;
            if (i == 3) mc.displayGuiScreen(new NovaFriends(this));
            else if (i == 2) mc.displayGuiScreen(new NovaHudEditor(this));
            else mc.displayGuiScreen(new NovaStore(this, i == 0));
        }
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Rectangle with the corner pixels cut to look rounded. */
    private static void rounded(int x, int y, int w, int h, int color) {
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
