package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Grid of live cape previews. */
public class CapeScreen extends GuiScreen {
    private static final int COLUMNS = 8;
    private final GuiScreen parent;

    CapeScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(new Ui.Button(0, width / 2 - 60, height - 28, 120, 20, "Back"));
    }

    private int cardX(int i) {
        return width / 2 - COLUMNS * 26 + (i % COLUMNS) * 52;
    }

    private int cardY(int i) {
        return 30 + (i / COLUMNS) * 66;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xD0000000);
        drawCenteredString(fontRendererObj, "Animated Capes - press F5 to see yours", width / 2, 12, 0xFFFFFF);
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        for (int i = 0; i < Capes.STYLES.length; i++) {
            int x = cardX(i);
            int y = cardY(i);
            if (i == NovaClient.cape) Ui.round(x - 1, y - 1, 50, 64, 7, NovaClient.accentColor());
            boolean over = NovaMenu.inside(mouseX, mouseY, x, y, 48, 62);
            Ui.round(x, y, 48, 62, 6, over ? Ui.cardHover() : Ui.card());
            if (i != Capes.CUSTOM) {
                for (int cx = 0; cx < 10; cx++) {
                    for (int cy = 0; cy < 16; cy++) {
                        int px = x + 14 + cx * 2;
                        int wave = (int) Math.round(Math.sin(time * 3 - cy * 0.4) * cy / 10.0);
                        drawRect(px + wave, y + 6 + cy * 2, px + wave + 2, y + 8 + cy * 2,
                                0xFF000000 | Capes.color(i, cx, cy, time));
                    }
                }
            } else {
                drawCenteredString(fontRendererObj, "PNG", x + 24, y + 18, 0xAAAAAA);
            }
            drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(Shop.capeLocked(i) ? "Locked" : Capes.STYLES[i], 46),
                    x + 24, y + 46, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        for (int i = 0; i < Capes.STYLES.length; i++) {
            if (button == 0 && NovaMenu.inside(x, y, cardX(i), cardY(i), 48, 62)) {
                // Locked capes are bought or won in the wardrobe first
                if (Shop.capeLocked(i)) {
                    mc.displayGuiScreen(new Wardrobe(this));
                    return;
                }
                NovaClient.cape = i;
                NovaClient.saveOption("Cape style", i);
                Capes.reload();
                if (!NovaClient.enabled[15]) NovaClient.toggle(15);
            }
        }
    }

    @Override
    protected void actionPerformed(net.minecraft.client.gui.GuiButton button) {
        mc.displayGuiScreen(parent);
    }
}
