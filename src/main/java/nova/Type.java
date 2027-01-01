package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Smooth text and icons drawn from bundled fonts; plain Minecraft text if a font cannot be loaded. */
final class Type {
    static final Type REGULAR = new Type("regular.ttf", 36, null);
    static final Type BOLD = new Type("bold.ttf", 44, null);
    private static final Type ICONS = new Type("icons.ttf", 48, Icons.MODULES);

    private static final int ATLAS = 1024;
    private static final int PAD = 4;

    private final String file;
    private final int pixels;
    private final char[] icons;
    private final Map<Character, int[]> glyphs = new HashMap<Character, int[]>();
    private DynamicTexture texture;
    private int ascent;
    private int line;
    private boolean failed;

    private Type(String file, int pixels, char[] icons) {
        this.file = file;
        this.pixels = pixels;
        this.icons = icons;
    }

    private boolean ready() {
        if (texture != null) return true;
        if (failed) return false;
        InputStream in = Type.class.getResourceAsStream("/assets/novaclient/fonts/" + file);
        try {
            if (in == null) throw new IOException("missing " + file);
            Font font = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) pixels);
            BufferedImage image = new BufferedImage(ATLAS, ATLAS, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setFont(font);
            g.setColor(java.awt.Color.WHITE);
            FontMetrics metrics = g.getFontMetrics();
            ascent = icons == null ? metrics.getAscent() : pixels;
            line = icons == null ? metrics.getAscent() + metrics.getDescent() : pixels * 5 / 4;
            StringBuilder chars = new StringBuilder();
            if (icons == null) {
                for (char c = 32; c < 256; c++) chars.append(c);
            } else {
                // Every icon in the file
                for (char c = 0xE000; c < 0xF900; c++) {
                    if (font.canDisplay(c)) chars.append(c);
                }
            }
            int x = PAD;
            int y = PAD;
            for (int i = 0; i < chars.length(); i++) {
                char c = chars.charAt(i);
                int advance = metrics.charWidth(c);
                if (x + advance + PAD * 2 > ATLAS) {
                    x = PAD;
                    y += line + PAD * 2;
                }
                if (y + line + PAD > ATLAS) break;
                g.drawString(String.valueOf(c), x, y + ascent);
                glyphs.put(c, new int[]{x, y, advance});
                x += advance + PAD * 2;
            }
            g.dispose();
            texture = new DynamicTexture(image);
            GlStateManager.bindTexture(texture.getGlTextureId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            return true;
        } catch (IOException e) {
            failed = true;
        } catch (FontFormatException e) {
            failed = true;
        } catch (RuntimeException e) {
            failed = true;
        } finally {
            try {
                if (in != null) in.close();
            } catch (IOException ignored) {
                // Nothing to do
            }
        }
        return false;
    }

    /** Width in screen units of text whose line is about as tall as Minecraft's when size is 10. */
    float width(String text, float size) {
        if (!ready()) return Minecraft.getMinecraft().fontRendererObj.getStringWidth(text) * size / 10F;
        float total = 0;
        for (int i = 0; i < text.length(); i++) {
            int[] glyph = glyphs.get(text.charAt(i));
            if (glyph != null) total += glyph[2];
        }
        return total * size / pixels;
    }

    /** Draws with the top of the capital letters at y, like Minecraft text. */
    void draw(String text, float x, float y, float size, int color) {
        if (!ready()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(size / 10F, size / 10F, 1F);
            Minecraft.getMinecraft().fontRendererObj.drawString(text, 0, 0, color);
            GlStateManager.popMatrix();
            return;
        }
        float scale = size / pixels;
        quads(text, x, y + size * 0.7F - ascent * scale, scale, color);
    }

    void centered(String text, float x, float y, float size, int color) {
        draw(text, x - width(text, size) / 2F, y, size, color);
    }

    void right(String text, float x, float y, float size, int color) {
        draw(text, x - width(text, size), y, size, color);
    }

    /** Shortened so that it fits. */
    String trim(String text, float size, float max) {
        if (width(text, size) <= max) return text;
        while (text.length() > 1 && width(text + "..", size) > max) text = text.substring(0, text.length() - 1);
        return text + "..";
    }

    /** One icon centred on (cx, cy), about size units tall. */
    static void icon(char icon, float cx, float cy, float size, int color) {
        if (!ICONS.ready()) return;
        int[] glyph = ICONS.glyphs.get(icon);
        if (glyph == null) return;
        float scale = size / ICONS.pixels;
        // Icon glyphs sit on the baseline with about an eighth hanging below
        ICONS.quads(String.valueOf(icon), cx - glyph[2] * scale / 2F,
                cy - (ICONS.ascent - ICONS.pixels * 0.37F) * scale, scale, color);
    }

    private void quads(String text, float x, float top, float scale, int color) {
        int alpha = color >>> 24;
        if (alpha == 0) alpha = 255;
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.bindTexture(texture.getGlTextureId());
        GlStateManager.color(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F,
                alpha / 255F);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        float at = x;
        for (int i = 0; i < text.length(); i++) {
            int[] g = glyphs.get(text.charAt(i));
            if (g == null) continue;
            // A little padding round each glyph keeps overhanging edges
            double u1 = (g[0] - 2) / (double) ATLAS;
            double u2 = (g[0] + g[2] + 2) / (double) ATLAS;
            double v1 = g[1] / (double) ATLAS;
            double v2 = (g[1] + line) / (double) ATLAS;
            double left = at - 2 * scale;
            double right = at + (g[2] + 2) * scale;
            wr.pos(left, top + line * scale, 0).tex(u1, v2).endVertex();
            wr.pos(right, top + line * scale, 0).tex(u2, v2).endVertex();
            wr.pos(right, top, 0).tex(u2, v1).endVertex();
            wr.pos(left, top, 0).tex(u1, v1).endVertex();
            at += g[2] * scale;
        }
        Tessellator.getInstance().draw();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
    }
}
