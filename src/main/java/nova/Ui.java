package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Shared look: themes, smooth rounded shapes and buttons. */
final class Ui {
    static final String[] THEMES = {"Dark", "Midnight", "OLED", "Crimson", "Forest", "Grape"};
    // background, sidebar, card, hovered card
    private static final int[][] PALETTES = {
            {0xF4121218, 0xFF191921, 0xFF20202A, 0xFF2D2D3B},
            {0xF40C1220, 0xFF111A2C, 0xFF172238, 0xFF22314F},
            {0xF8000000, 0xFF08080A, 0xFF111114, 0xFF1D1D22},
            {0xF4180A0E, 0xFF241016, 0xFF2F151D, 0xFF46202C},
            {0xF40A140E, 0xFF0F1F16, 0xFF142A1E, 0xFF1F402E},
            {0xF4130C1E, 0xFF1C122C, 0xFF26193B, 0xFF39275A}};
    static int theme;

    static int bg() {
        return PALETTES[theme][0];
    }

    static int side() {
        return PALETTES[theme][1];
    }

    static int card() {
        return PALETTES[theme][2];
    }

    static int cardHover() {
        return PALETTES[theme][3];
    }

    static void round(float x, float y, float w, float h, float r, int color) {
        r = Math.min(r, Math.min(w, h) / 2F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.color(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F,
                ((color >>> 24) & 255) / 255F);
        shape(GL11.GL_POLYGON, x, y, w, h, r);
        // A smoothed outline softens the jagged edge
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(1F);
        shape(GL11.GL_LINE_LOOP, x, y, w, h, r);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    static void outline(float x, float y, float w, float h, float r, int color) {
        r = Math.min(r, Math.min(w, h) / 2F);
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.color(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F,
                ((color >>> 24) & 255) / 255F);
        GL11.glLineWidth(2F);
        shape(GL11.GL_LINE_LOOP, x, y, w, h, r);
        GL11.glLineWidth(1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private static void shape(int mode, float x, float y, float w, float h, float r) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(mode, DefaultVertexFormats.POSITION);
        float[][] corners = {{x + w - r, y + r, -90}, {x + w - r, y + h - r, 0},
                {x + r, y + h - r, 90}, {x + r, y + r, 180}};
        for (float[] c : corners) {
            for (int i = 0; i <= 8; i++) {
                double a = Math.toRadians(c[2] + i * 90 / 8.0);
                wr.pos(c[0] + Math.cos(a) * r, c[1] + Math.sin(a) * r, 0).endVertex();
            }
        }
        Tessellator.getInstance().draw();
    }

    /** Drop-in replacement for the stone vanilla button. */
    static class Button extends GuiButton {
        private float glow;

        Button(int id, int x, int y, String text) {
            super(id, x, y, text);
        }

        Button(int id, int x, int y, int w, int h, String text) {
            super(id, x, y, w, h, text);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            hovered = NovaMenu.inside(mouseX, mouseY, xPosition, yPosition, width, height);
            glow += ((hovered ? 1F : 0F) - glow) * 0.25F;
            round(xPosition, yPosition, width, height, 6, cardHover());
            int accent = NovaClient.accentColor() & 0xFFFFFF;
            round(xPosition, yPosition, width, height, 6, ((int) (glow * 245) << 24) | accent);
            float size = Math.min(9.5F, height * 0.52F);
            Type.REGULAR.centered(Type.REGULAR.trim(displayString, size, width - 6), xPosition + width / 2F,
                    yPosition + (height - size * 0.7F) / 2F, size, 0xFFFFFFFF);
        }
    }
}
