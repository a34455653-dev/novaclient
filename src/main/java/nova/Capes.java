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
    static final String[] STYLES = {"Rainbow", "Galaxy", "Fire", "Matrix", "Ocean", "Lava", "Moon Logo", "Aurora", "Storm", "Starfall", "Sunset", "Custom",
            "Lo-fi Night", "Lavender Clouds", "Koi Pond", "Rainy Window",
            "Blood Moon", "Dragon Scales", "Cherry Blossom", "Black Flame", "Neon Grid", "Crystal Ice", "Royal Gold",
            "Nebula", "Great Wave", "Torii Sunset", "Manga Panels", "Moonlit Blade",
            "Northern Sky", "Candy Swirl", "Circuit Board", "Solar Flare", "Deep Sea", "Tiger Stripe", "Heartbeat",
            "Vaporwave"};
    static final int CUSTOM = 11;
    private static ResourceLocation custom;
    private static int frames = 1;
    private static boolean tried;


    static File folder() {
        return new File(NovaClient.gameDir, "seclient");
    }

    /** Mixes two colours; t from 0 (a) to 1 (b). */
    private static int blend(int a, int b, float t) {
        t = Math.max(0F, Math.min(1F, t));
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            out |= (int) (from + ((b >> shift & 255) - from) * t) << shift;
        }
        return out;
    }

    /** 1 inside a shape (negative distance), fading to 0 just outside, for smooth edges. */
    private static float soft(float distance) {
        return Math.max(0F, Math.min(1F, 0.5F - distance * 2F));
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
                float rain = (y * 0.16F - time * (0.25F + ((int) x % 3) * 0.12F) + (int) x * 0.37F) % 1F;
                if (rain < 0) rain += 1F;
                if (rain > 0.86F) return 0xBFD8FF;
                return hsb(0.62F, 0.45F, 0.22F + v * 0.18F + (noise > 0.9F ? 0.35F : 0F));
            }
            case 16: {
                // A huge red moon behind a ragged black ridge
                float d = (float) Math.hypot(x - 5, y - 5.5);
                int sky = blend(0x12020A, 0x5A0614, v);
                int moon = blend(0xFF4A30, 0xB00818, (float) Math.min(1, d / 3.4 + 0.15 * Math.sin(x * 2.3) * Math.sin(y * 1.7)));
                int out = blend(moon, blend(0x8A1020, sky, Math.min(1F, (d - 3.4F) / 2F)), soft(d - 3.4F));
                float ridge = 11.5F + (float) (Math.sin(x * 1.1) + Math.sin(x * 2.7) * 0.5);
                return blend(out, 0x07030A, soft(ridge - y));
            }
            case 17: {
                float row = y * 0.9F;
                float shift = ((int) row % 2) * 0.5F;
                float sx = (x * 0.8F + shift) % 1F - 0.5F;
                float sy = row % 1F;
                float edge = (float) Math.hypot(sx * 1.25, sy - 0.25);
                float sheen = (float) Math.max(0, Math.sin((x + y) * 0.45 - time * 2));
                int scale = blend(0x0B5A46, 0x35E0A0, Math.max(0F, 1F - edge * 1.4F));
                return blend(blend(scale, 0xE8FFF4, sheen * sheen * sheen * 0.7F), 0x03201A, soft(0.68F - edge));
            }
            case 18: {
                int out = blend(0x1A1038, 0x6A3068, v);
                // A branch from the top corner
                float branch = Math.abs(y - (2 + x * 0.55F + (float) Math.sin(x) * 0.5F));
                if (branch < 0.35F && x < 8) out = 0x2A1410;
                for (int i = 0; i < 12; i++) {
                    float px = (i * 3.7F + (float) Math.sin(time + i) * 0.8F + 10F) % 10F;
                    float py = (i * 2.3F + time * (1.2F + (i % 3) * 0.4F)) % 16F;
                    if (i < 5) {
                        px = i * 1.6F + 0.4F;
                        py = 1.6F + px * 0.55F + (float) Math.sin(px) * 0.5F;
                    }
                    float d = (float) Math.hypot(x - px, (y - py) * 1.2);
                    out = blend(out, i % 3 == 0 ? 0xFFE0EE : 0xFF8CC0, soft(d - (i < 5 ? 0.8F : 0.45F)));
                }
                return out;
            }
            case 19: {
                float n = (float) (Math.sin(x * 1.4 + Math.sin(y * 0.7 + time * 2) * 1.6)
                        + Math.sin(y * 1.1 + time * 3.5 + x * 0.6));
                float heat = Math.max(0F, Math.min(1F, v * 1.5F - 0.35F + n * 0.28F));
                if (heat < 0.5F) return blend(0x08060C, 0x2A0A48, heat * 2);
                return heat < 0.8F ? blend(0x2A0A48, 0x8A18C8, (heat - 0.5F) / 0.3F)
                        : blend(0x8A18C8, 0xF0B0FF, (heat - 0.8F) / 0.2F);
            }
            case 20: {
                int sky = blend(0x0A0524, 0x3A0A50, v * 1.6F);
                float sun = (float) Math.hypot(x - 5, y - 6);
                if (sun < 3 && !(y > 6 && (y * 2) % 2 < 0.7F)) return blend(0xFFE060, 0xFF2A8A, (y - 3) / 6F);
                if (y < 9) return sky;
                float depth = (y - 8.5F) / 7.5F;
                float lane = Math.abs(((x - 5) / (0.6F + depth * 2.4F)) % 1F);
                float rung = (1F / (depth + 0.12F) + time * 2.5F) % 1F;
                boolean line = lane < 0.12F || lane > 0.88F || rung < 0.18F;
                return line ? 0x2AF0FF : 0x12042A;
            }
            case 21: {
                float a = (x * 0.9F + y * 0.35F) % 2F;
                float b = (x * -0.5F + y * 0.75F + 20F) % 2.4F;
                float facet = (float) Math.sin(Math.floor(x * 0.9F + y * 0.35F) * 7 + Math.floor(-x * 0.5F + y * 0.75F + 20) * 13);
                int out = blend(0x2A6AC0, 0xBFEFFF, 0.5F + 0.5F * facet);
                if (a < 0.12F || b < 0.12F) out = 0xEAFBFF;
                float glint = (float) Math.max(0, Math.sin((x - y * 0.4) * 0.8 - time * 2.2));
                return blend(out, 0xFFFFFF, (float) Math.pow(glint, 8));
            }
            case 22: {
                int out = blend(0x2A0612, 0x5A0A1E, v);
                float cx = Math.abs(x - 5);
                float diamond = cx * 1.15F + Math.abs(y - 7);
                boolean gold = Math.abs(diamond - 4) < 0.35F || diamond < 1.4F
                        || (Math.abs(diamond - 2.6F) < 0.18F) || cx > 4.2F || y < 0.8F || y > 14.6F;
                if (!gold) return out;
                float shine = (float) Math.max(0, Math.sin((x + y) * 0.5 - time * 2.5));
                return blend(0xC8901C, 0xFFF6C0, shine * shine * shine);
            }
            case 23: {
                float swirl = (float) (Math.sin(x * 0.55 + time * 0.4 + Math.sin(y * 0.4)) + Math.sin(y * 0.35 - time * 0.3 + x * 0.25));
                int out = blend(0x070418, 0x5A1A8A, Math.max(0F, swirl * 0.6F));
                out = blend(out, 0x1A8ACF, Math.max(0F, -swirl * 0.5F + (float) Math.sin(x * 0.8 - y * 0.3) * 0.25F));
                float star = (float) (Math.sin(Math.floor(x * 2) * 91.7 + Math.floor(y * 2) * 47.3) * 43758.5453);
                star -= Math.floor(star);
                if (star > 0.95F) out = blend(out, 0xFFFFFF, 0.5F + 0.5F * (float) Math.sin(time * 3 + star * 400));
                return out;
            }
            case 24: {
                int out = blend(0xF0E4C8, 0xD8C8A8, v);
                for (int i = 2; i >= 0; i--) {
                    float crest = 6 + i * 3.2F + (float) (Math.sin(x * 0.7 + time * (1.2 + i * 0.4) + i * 2) * 1.6);
                    if (y > crest) {
                        float depth = y - crest;
                        out = depth < 0.7F ? 0xF4F8FF : blend(0x2A5AA8, 0x0A1E48, depth / 5F + i * 0.2F);
                        if (depth > 1.2F && (depth + x * 0.3F) % 1.6F < 0.3F) out = 0x6A9AD8;
                    }
                }
                return out;
            }
            case 25: {
                int out = blend(0x401858, 0xFF8A40, v * 1.4F);
                out = blend(out, 0xFFE8A0, soft((float) Math.hypot(x - 5, y - 8) - 2.6F));
                if (y > 12) out = blend(0x7A2A38, 0x180818, (y - 12) / 4F + (float) Math.sin(x * 3 + y * 4 - time * 3) * 0.12F);
                boolean gate = (y > 5 && y < 6 && x > 1 && x < 9) || (y > 7 && y < 7.6F && x > 1.8F && x < 8.2F)
                        || (y > 5.5F && y < 13 && (Math.abs(x - 2.8F) < 0.45F || Math.abs(x - 7.2F) < 0.45F));
                return gate ? 0x1A0408 : out;
            }
            case 26: {
                boolean border = Math.abs(y - 5 - x * 0.2F) < 0.3F || Math.abs(y - 11 + x * 0.25F) < 0.3F;
                if (border) return 0x101014;
                float panel = y < 5 + x * 0.2F ? 0 : y < 11 - x * 0.25F ? 1 : 2;
                if (panel == 0) {
                    double angle = Math.atan2(y - 2.5, x - 5);
                    return Math.sin(angle * 14 + time * 5) > 0.55 && Math.hypot(x - 5, y - 2.5) > 1.6 ? 0x202028 : 0xF4F4F0;
                }
                if (panel == 1) {
                    float dots = (float) (Math.sin(x * 5) * Math.sin(y * 5));
                    return dots > 0.25F ? 0xE02838 : 0xF8D8D0;
                }
                return blend(0x181820, 0xE8E8E4, ((x + y * 0.5F - time * 3 + 100) % 2F) < 0.5F ? 1F : 0F);
            }
            case 27: {
                int out = blend(0x080C28, 0x28386A, v);
                out = blend(out, 0xF0F4FF, soft((float) Math.hypot(x - 5, y - 4.5) - 2.8F));
                float along = (x * 0.55F + (16 - y)) ;
                float line = Math.abs((x - 1.5F) - (y - 3) * 0.55F);
                if (line < 0.35F && y > 3 && y < 11.5F) {
                    float shine = (float) Math.pow(Math.max(0, Math.sin(along * 0.6 - time * 3)), 6);
                    return blend(0x9AA8C0, 0xFFFFFF, shine);
                }
                if (line < 0.9F && y >= 11.5F && y < 12.2F) return 0xC8981C;
                if (line < 0.4F && y >= 12.2F && y < 14.5F) return (int) (y * 2) % 2 == 0 ? 0x701018 : 0x201014;
                return out;
            }
            case 6: {
                // The Moon Client crescent and its ring on navy
                float moon = Math.max((float) Math.hypot(x - 5, y - 8) - 3.9F, 3.3F - (float) Math.hypot(x - 6.7, y - 6.7));
                float tx = (x - 5) * 0.87F + (y - 8) * -0.5F;
                float ty = (x - 5) * 0.5F + (y - 8) * 0.87F;
                float ring = Math.abs((float) Math.hypot(tx / 4.8, ty / 1.5) - 1F) * 1.5F - 0.28F;
                int out = blend(0x232B4E, 0x11152A, v);
                out = blend(out, blend(0xFFF6DC, 0xE0C690, v), soft(moon));
                out = blend(out, 0xFFF0C8, soft(ring));
                float star = (float) Math.hypot(x - 7.5, y - 3);
                return blend(out, 0xFFF2CC, soft(star - 0.5F) * (0.6F + 0.4F * (float) Math.sin(time * 3)));
            }
            case 28: {
                int out = blend(0x04081C, 0x0C1C3A, v);
                for (int i = 0; i < 3; i++) {
                    float at = 3 + i * 3 + (float) Math.sin(x * 0.6 + time * (0.8 + i * 0.3) + i * 2) * 1.6F;
                    float glow = Math.max(0F, 1F - Math.abs(y - at) / 2.2F);
                    out = blend(out, i == 1 ? 0x8A5CFF : 0x30F0A0, glow * glow * 0.85F);
                }
                return noise > 0.95F && x % 1F < 0.4F && y % 1F < 0.4F ? 0xFFFFFF : out;
            }
            case 29: {
                float turn = (float) (Math.atan2(y - 8, x - 5) * 3 / Math.PI + Math.hypot(x - 5, y - 8) * 0.45 - time);
                float part = (turn % 2F + 2F) % 2F;
                return part < 1 ? blend(0xFF5FA8, 0xFFB0D8, part) : blend(0xFFF2F8, 0x7FE8E0, part - 1);
            }
            case 30: {
                int out = blend(0x03180E, 0x0A2A1A, v);
                boolean trace = Math.abs(x % 2.5F - 1.2F) < 0.18F || (Math.abs(y % 3F - 1.5F) < 0.18F && noise > 0.35F);
                if (!trace) return out;
                float pulse = ((y - time * 5 + (int) x * 2.7F) % 8F + 8F) % 8F;
                return pulse < 1.5F ? 0xB0FFD8 : 0x1C8A52;
            }
            case 31: {
                float d = (float) Math.hypot(x - 5, y - 8);
                double angle = Math.atan2(y - 8, x - 5);
                float ray = (float) (Math.sin(angle * 9 + time * 2) * 0.8 + Math.sin(angle * 5 - time * 3) * 0.6);
                float heat = Math.max(0F, Math.min(1F, 1.25F - (d - ray) / 5F));
                return heat > 0.75F ? blend(0xFFB020, 0xFFF8D0, (heat - 0.75F) * 4)
                        : blend(0x180400, 0xFFB020, heat / 0.75F);
            }
            case 32: {
                int out = blend(0x1A6AA0, 0x010818, v);
                float beam = (float) Math.sin(x * 1.1 + y * 0.35 + Math.sin(time * 0.7) * 2);
                out = blend(out, 0x6AD8F0, Math.max(0F, beam - 0.6F) * (1F - v));
                float bubble = ((y + time * 2 + (int) x * 5.3F) % 9F + 9F) % 9F;
                if (bubble < 0.7F && (int) x % 3 == 1) out = blend(out, 0xE0FBFF, 0.8F);
                return out;
            }
            case 33: {
                float band = y * 0.75F + (float) Math.sin(x * 1.3) * 0.9F + Math.abs(x - 5) * 0.35F;
                float part = ((band - time * 0.4F) % 2F + 2F) % 2F;
                return part < 0.55F ? 0x180C06 : blend(0xFF9A20, 0xD85A08, v);
            }
            case 34: {
                int out = 0x0A0208;
                float s = ((x - time * 5) % 12F + 12F) % 12F;
                float beat = s < 1 ? -s : s < 2 ? -1 + (s - 1) * 4 : s < 3 ? 3 - (s - 2) * 3 : 0;
                float d = Math.abs(y - 8 + beat * 1.8F);
                return blend(out, 0xFF2A5A, Math.max(0F, 1F - d / 1.6F));
            }
            case 35: {
                if (y < 9) {
                    int sky = blend(0x2A0A5A, 0xFF6AB0, y / 9F);
                    boolean cut = y > 5 && (y * 1.6F + time) % 2F < 0.6F;
                    return Math.hypot(x - 5, y - 5.5) < 2.8 && !cut ? 0xFFD86A : sky;
                }
                float depth = (y - 8.6F) / 7F;
                boolean grid = (1F / (depth + 0.15F) + time * 2) % 1F < 0.2F
                        || Math.abs((x - 5) / (0.5F + depth * 2F) % 1F) < 0.13F;
                return grid ? 0x3AF0E0 : 0x16063A;
            }
            default:
                return 0xFFFFFF;
        }
    }

    private static int hsb(float h, float s, float b) {
        return Color.HSBtoRGB(h, s, Math.max(0F, Math.min(1F, b))) & 0xFFFFFF;
    }
}
