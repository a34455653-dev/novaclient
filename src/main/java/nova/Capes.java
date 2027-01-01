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
    static final String[] STYLES = {"Rainbow", "Galaxy", "Fire", "Matrix", "Ocean", "Lava", "SE Logo", "Aurora", "Storm", "Starfall", "Sunset", "Custom",
            "Lo-fi Night", "Lavender Clouds", "Koi Pond", "Rainy Window"};
    static final int CUSTOM = 11;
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

    /** Colour at column x (0-10) and row y (0-16) of a built-in pattern; halves give finer detail. */
    static int color(int style, float x, float y, float time) {
        float u = x / 10F;
        float v = y / 16F;
        float wave = (float) Math.sin(u * 7 + v * 9 - time * 4);
        float noise = (float) Math.abs(Math.sin((int) x * 12.9898 + (int) y * 78.233) * 43758.5453 % 1.0);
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
                float drop = (v * 1.5F - time * (0.6F + ((int) x % 3) * 0.25F) + (int) x * 0.37F) % 1F;
                if (drop < 0) drop += 1F;
                return hsb(0.33F, 0.9F, 0.12F + 0.88F * drop * drop * drop);
            case 4:
                return hsb(0.55F + wave * 0.05F, 0.85F - Math.max(0F, wave) * 0.5F, 0.55F + wave * 0.35F);
            case 5:
                float blob = (float) (Math.sin(x * 0.9 + time) + Math.sin(y * 0.7 - time * 1.4));
                return hsb(0.02F + Math.max(0F, blob) * 0.06F, 1F, blob > 0 ? 1F : 0.25F);
            case 7:
                return hsb(0.38F + (float) Math.sin(u * 3 + time) * 0.14F, 0.75F,
                        0.2F + 0.8F * Math.max(0F, (float) Math.sin(v * 5 - time * 2 + u * 4)));
            case 8:
                double bolt = 0.5 + Math.sin(v * 17 + Math.floor(time * 6) * 2.3) * 0.22;
                if (Math.abs(u - bolt) < 0.08 && time % 1.3F < 0.5F) return 0xFFFFFF;
                return hsb(0.66F, 0.7F, 0.22F + wave * 0.06F);
            case 9:
                float fall = (v - time * 0.7F + noise) % 1F;
                if (fall < 0) fall += 1F;
                return noise > 0.6F && fall > 0.8F ? 0xFFF4C0 : hsb(0.68F, 0.8F, 0.18F + 0.12F * v);
            case 10:
                return hsb((0.92F + v * 0.22F + (float) Math.sin(time) * 0.04F) % 1F, 0.8F, 1F - v * 0.25F);
            case 12: {
                // Night sky, a low moon and city windows
                float moon = (float) Math.hypot(x - 7, y - 3.5);
                if (moon < 1.6F) return 0xFFF2C8;
                float roof = 11 + ((int) x / 2 % 3);
                if (y >= roof) return (int) (x * 2) % 3 == 0 && (int) (y * 2) % 3 == 0 && noise > 0.4F ? 0xFFD27A : 0x14122A;
                if (noise > 0.93F) return hsb(0.6F, 0.15F, 0.6F + 0.4F * (float) Math.sin(time * 2 + noise * 60));
                return hsb(0.70F + v * 0.15F, 0.6F, 0.25F + v * 0.35F);
            }
            case 13: {
                float cloud = (float) (Math.sin(x * 0.8 + time * 0.5) + Math.sin(y * 0.6 - time * 0.3 + x * 0.3));
                return hsb(0.74F + v * 0.12F, cloud > 0.6F ? 0.12F : 0.4F, cloud > 0.6F ? 1F : 0.8F + v * 0.1F);
            }
            case 14: {
                for (int fish = 0; fish < 2; fish++) {
                    float fx = 5 + 3.2F * (float) Math.sin(time * 0.7 + fish * 3.1);
                    float fy = 5 + fish * 6 + 1.8F * (float) Math.cos(time * 0.5 + fish * 2);
                    if (Math.hypot((x - fx) * 0.8, y - fy) < 1.3) return fish == 0 ? 0xFF7A2A : 0xF4F4F0;
                }
                float ripple = (float) Math.sin(Math.hypot(x - 5, y - 8) * 1.8 - time * 2);
                return hsb(0.50F, 0.7F, 0.35F + ripple * 0.07F);
            }
            case 15: {
                float drop = (y * 0.16F - time * (0.25F + ((int) x % 3) * 0.12F) + (int) x * 0.37F) % 1F;
                if (drop < 0) drop += 1F;
                if (drop > 0.86F) return 0xBFD8FF;
                return hsb(0.62F, 0.45F, 0.22F + v * 0.18F + (noise > 0.9F ? 0.35F : 0F));
            }
            case 6:
                if (LOGO[Math.min(15, (int) y)].charAt(Math.min(9, (int) x)) == '#') return 0xFFFFFF;
                return NovaClient.accentColor() & 0xFFFFFF;
            default:
                return 0xFFFFFF;
        }
    }

    private static int hsb(float h, float s, float b) {
        return Color.HSBtoRGB(h, s, Math.max(0F, Math.min(1F, b))) & 0xFFFFFF;
    }
}
