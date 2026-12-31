package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.GuiModList;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Animated replacement for the main menu. */
public class TitleScreen extends GuiScreen {
    private static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Options", "Mods", "Quit"};
    private final long openedAt = Minecraft.getSystemTime();
    private static long introStart;
    private static ResourceLocation custom;
    private static boolean loaded;
    private final float[] hover = new float[BUTTONS.length];

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        float in = Math.min(1F, (Minecraft.getSystemTime() - openedAt) / 700F);
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        ResourceLocation background = background();
        if (background == null) {
            if (NovaClient.titleStyle == 0) Fx.snow(width, height, time);
            else Fx.energy(width, height, time);
        } else {
            GlStateManager.color(1F, 1F, 1F, 1F);
            mc.getTextureManager().bindTexture(background);
            drawModalRectWithCustomSizedTexture(0, 0, 0, 0, width, height, width, height);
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
        intro();
        drawString(fontRendererObj, "SEclient 2.0 - Right Shift in game", 4, height - 11, 0xAAAAAA);
    }

    /** The player's own seclient/background.png, loaded once per launch. */
    private ResourceLocation background() {
        if (loaded) return custom;
        loaded = true;
        File file = new File(Capes.folder(), "background.png");
        try {
            if (!file.isFile() || file.length() > 16_000_000L) return null;
            BufferedImage image = ImageIO.read(file);
            if (image != null && image.getWidth() <= 4096 && image.getHeight() <= 4096) {
                custom = mc.getTextureManager().getDynamicTextureLocation("sebackground", new DynamicTexture(image));
            }
        } catch (IOException e) {
            custom = null;
        }
        return custom;
    }

    /** Plays once per launch: a black screen with a filling bar that fades into the menu. */
    private void intro() {
        if (introStart == 0) introStart = Minecraft.getSystemTime();
        float t = (Minecraft.getSystemTime() - introStart) / 2600F;
        if (t >= 1F) return;
        int alpha = t < 0.75F ? 255 : (int) (255 * (1F - t) * 4);
        // Very low alpha text would render fully opaque, so stop before that
        if (alpha < 8) return;
        drawRect(0, 0, width, height, alpha << 24);
        GlStateManager.enableBlend();
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2F, height / 2F - 24, 0);
        float zoom = 3F + Math.min(1F, t * 2F) * 2F;
        GlStateManager.scale(zoom, zoom, 1F);
        fontRendererObj.drawString("SEclient", -fontRendererObj.getStringWidth("SEclient") / 2, 0,
                (alpha << 24) | 0xFFFFFF);
        GlStateManager.popMatrix();
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        Ui.round(width / 2 - 70, height / 2 + 30, 140, 4, 2, (alpha / 4 << 24) | 0xFFFFFF);
        Ui.round(width / 2 - 70, height / 2 + 30, Math.max(4F, 140 * Math.min(1F, t / 0.7F)), 4, 2,
                (alpha << 24) | accent);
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
