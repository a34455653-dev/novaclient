package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

/** Live previews of every start screen theme. */
public class ThemeScreen extends GuiScreen {
    private static final int COLUMNS = 5;
    private final GuiScreen parent;
    private int cardW;
    private int cardH;

    ThemeScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        cardW = (width - 20 - (COLUMNS - 1) * 6) / COLUMNS;
        cardH = cardW * 3 / 4;
        buttonList.clear();
        buttonList.add(new Ui.Button(0, width / 2 - 60, height - 26, 120, 20, "Done"));
    }

    private int cardX(int i) {
        return 10 + (i % COLUMNS) * (cardW + 6);
    }

    private int cardY(int i) {
        return 28 + (i / COLUMNS) * (cardH + 18);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xD0000000);
        drawCenteredString(fontRendererObj, "Start Screen Themes", width / 2, 12, NovaClient.accentColor());
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        int factor = new ScaledResolution(mc).getScaleFactor();
        for (int i = 0; i < Themes.NAMES.length; i++) {
            int x = cardX(i);
            int y = cardY(i);
            boolean over = NovaMenu.inside(mouseX, mouseY, x, y, cardW, cardH);
            if (i == NovaClient.titleStyle || over) {
                Ui.round(x - 2, y - 2, cardW + 4, cardH + 4, 4,
                        i == NovaClient.titleStyle ? NovaClient.accentColor() : 0xAAFFFFFF);
            }
            // The scene is drawn small and clipped to its card
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(x * factor, mc.displayHeight - (y + cardH) * factor, cardW * factor, cardH * factor);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(0.5F, 0.5F, 1F);
            Themes.draw(i, cardW * 2, cardH * 2, time);
            GlStateManager.popMatrix();
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            drawCenteredString(fontRendererObj, Themes.NAMES[i], x + cardW / 2, y + cardH + 4, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        for (int i = 0; i < Themes.NAMES.length; i++) {
            if (button == 0 && NovaMenu.inside(x, y, cardX(i), cardY(i), cardW, cardH)) {
                NovaClient.titleStyle = i;
                NovaClient.saveOption("Start screen", i);
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        mc.displayGuiScreen(parent);
    }
}
