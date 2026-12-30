package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Built-in animated cape patterns, plus a custom image from the seclient folder. */
final class Capes {
    static final String[] STYLES = {"Rainbow", "Galaxy", "Fire", "Matrix", "Ocean", "Lava", "SE Logo", "Custom"};
    private static ResourceLocation custom;
    private static int frames = 1;
    private static boolean tried;

    private static final String[] LOGO = {
            "..........", "..........", "..........", "..........",
            ".###..###.", ".#....#...", ".#....#...", ".###..###.",
            "...#..#...", "...#..#...", ".###..###.", "..........",
            "..........", "..........", "..........", ".........."};

    static File folder() {
        return new File(NovaClient.gameDir, "seclient");
    }

    static void makeFolder() {
        folder().mkdirs();
    }

    static void reload() {
        tried = false;
        custom = null;
    }

    /** cape.png is one frame, or several 10:16 frames stacked top to bottom. */
    static ResourceLocation customTexture() {
        if (tried) return custom;
        tried = true;
        File file = new File(folder(), "cape.png");
        try {
            if (!file.isFile() || file.length() > 8_000_000L) return null;
            BufferedImage image = ImageIO.read(file);
            if (image == null || image.getHeight() > 4096 || image.getWidth() > 1024) return null;
            frames = Math.max(1, Math.round(image.getHeight() / (image.getWidth() * 1.6F)));
            custom = Minecraft.getMinecraft().getTextureManager()
                    .getDynamicTextureLocation("secape", new DynamicTexture(image));
        } catch (IOException e) {
            custom = null;
        }
        return custom;
    }

    static int frames() {
        return frames;
    }

    /** Colour at column x (0-10) and row y (0-16) of a built-in pattern. */
    static int color(int style, int x, int y, float time) {
        float u = x / 10F;
        float v = y / 16F;
        float wave = (float) Math.sin(u * 7 + v * 9 - time * 4);
        float noise = (float) Math.abs(Math.sin(x * 12.9898 + y * 78.233) * 43758.5453 % 1.0);
        switch (style) {
            case 0:
                return hsb((u + v) * 0.6F + time * 0.25F, 0.8F, 1F);
            case 1:
                if (noise > 0.86F) return hsb(0.6F, 0.1F, 0.6F + 0.4F * (float) Math.sin(time * 5 + noise * 90));
                return hsb(0.72F + wave * 0.07F, 0.85F, 0.28F + 0.15F * wave);
            case 2:
                float flame = v + 0.25F * (float) Math.sin(x * 1.7 + time * 7 - y * 0.6);
                return hsb(Math.max(0F, 0.14F - flame * 0.13F), 1F, Math.min(1F, 0.25F + flame));
            case 3:
                float drop = (v * 1.5F - time * (0.6F + (x % 3) * 0.25F) + x * 0.37F) % 1F;
                if (drop < 0) drop += 1F;
                return hsb(0.33F, 0.9F, 0.12F + 0.88F * drop * drop * drop);
            case 4:
                return hsb(0.55F + wave * 0.05F, 0.85F - Math.max(0F, wave) * 0.5F, 0.55F + wave * 0.35F);
            case 5:
                float blob = (float) (Math.sin(x * 0.9 + time) + Math.sin(y * 0.7 - time * 1.4));
                return hsb(0.02F + Math.max(0F, blob) * 0.06F, 1F, blob > 0 ? 1F : 0.25F);
            default:
                if (LOGO[Math.min(15, y)].charAt(Math.min(9, x)) == '#') return 0xFFFFFF;
                return NovaClient.accentColor() & 0xFFFFFF;
        }
    }

    private static int hsb(float h, float s, float b) {
        return Color.HSBtoRGB(h, s, Math.max(0F, Math.min(1F, b))) & 0xFFFFFF;
    }
}
