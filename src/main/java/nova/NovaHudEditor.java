package nova;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Drag HUD elements with the left mouse button. Positions save on close. */
public class NovaHudEditor extends GuiScreen {
    private final GuiScreen parent;
    private int dragging = -1;
    private int offsetX;
    private int offsetY;

    NovaHudEditor(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        for (int i = 0; i < NovaClient.pos.length; i++) {
            int[] p = NovaClient.pos[i];
            int[] s = NovaClient.size[i];
            if (s[0] > 0) drawRect(p[0] - 2, p[1] - 2, p[0] + s[0] + 2, p[1] + s[1] + 2, 0x4455FFFF);
        }
        drawCenteredString(fontRendererObj, "Drag the boxes, then press Esc", width / 2, height / 2, 0xFFFFFF);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        if (button != 0) return;
        for (int i = 0; i < NovaClient.pos.length; i++) {
            int[] p = NovaClient.pos[i];
            int[] s = NovaClient.size[i];
            if (s[0] > 0 && x >= p[0] && x <= p[0] + s[0] && y >= p[1] && y <= p[1] + s[1]) {
                dragging = i;
                offsetX = x - p[0];
                offsetY = y - p[1];
            }
        }
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long time) {
        if (dragging < 0) return;
        int[] s = NovaClient.size[dragging];
        NovaClient.pos[dragging][0] = Math.max(0, Math.min(width - s[0], x - offsetX));
        NovaClient.pos[dragging][1] = Math.max(0, Math.min(height - s[1], y - offsetY));
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        dragging = -1;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) mc.displayGuiScreen(parent);
    }

    @Override
    public void onGuiClosed() {
        NovaClient.savePositions();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
