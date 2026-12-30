package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.client.GuiModList;

import java.io.IOException;

/** Animated replacement for the main menu. */
public class TitleScreen extends GuiScreen {
    private static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Options", "Mods", "Quit"};
    private final long openedAt = Minecraft.getSystemTime();
    private final float[] hover = new float[BUTTONS.length];

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        float in = Math.min(1F, (Minecraft.getSystemTime() - openedAt) / 700F);
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        drawGradientRect(0, 0, width, height, 0xFF07070D, 0xFF1A1030);
        drawGradientRect(0, height / 2, width, height, accent, 0x66000000 | accent);

        // Drifting particles
        for (int i = 0; i < 90; i++) {
            float speed = 6 + (i % 7) * 4;
            int x = (int) ((i * 97 + Math.sin(time * 0.5 + i) * 14 + width) % width);
            int y = height - (int) ((i * 53 + time * speed) % height);
            int alpha = 60 + (int) (60 * (1 + Math.sin(time * 2 + i)));
            drawRect(x, y, x + 1 + i % 2, y + 1 + i % 2, (alpha << 24) | (i % 3 == 0 ? accent : 0xFFFFFF));
        }

        int logoY = height / 4 - 24 + (int) (Math.sin(time * 1.5) * 3) - (int) ((1F - in) * 30);
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2F, logoY, 0);
        GlStateManager.scale(4F, 4F, 1F);
        int w = fontRendererObj.getStringWidth("SEclient");
        fontRendererObj.drawStringWithShadow("SE", -w / 2F, 0, accent);
        fontRendererObj.drawStringWithShadow("client", -w / 2F + fontRendererObj.getStringWidth("SE"), 0, 0xFFFFFF);
        GlStateManager.popMatrix();

        for (int i = 0; i < BUTTONS.length; i++) {
            int y = height / 4 + 30 + i * 24;
            // Buttons slide in one after another
            float slide = Math.max(0F, Math.min(1F, in * 2F - i * 0.2F));
            boolean over = NovaMenu.inside(mouseX, mouseY, width / 2 - 90, y, 180, 20);
            hover[i] += ((over ? 1F : 0F) - hover[i]) * 0.2F;
            int x = width / 2 - 90 - (int) ((1F - slide) * width);
            int grow = (int) (hover[i] * 8);
            NovaMenu.rounded(x - grow, y, 180 + grow * 2, 20, over ? 0xCC000000 | accent : 0x99101018);
            drawCenteredString(fontRendererObj, BUTTONS[i], x + 90, y + 6, 0xFFFFFF);
        }
        drawString(fontRendererObj, "SEclient 2.0 - Right Shift in game", 4, height - 11, 0xAAAAAA);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) return;
        for (int i = 0; i < BUTTONS.length; i++) {
            if (!NovaMenu.inside(mouseX, mouseY, width / 2 - 90, height / 4 + 30 + i * 24, 180, 20)) continue;
            if (i == 0) mc.displayGuiScreen(new GuiSelectWorld(this));
            else if (i == 1) mc.displayGuiScreen(new GuiMultiplayer(this));
            else if (i == 2) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            else if (i == 3) mc.displayGuiScreen(new GuiModList(this));
            else mc.shutdown();
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        // Escape must not close the main menu
    }
}
