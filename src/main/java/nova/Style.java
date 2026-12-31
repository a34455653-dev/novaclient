package nova;

import net.minecraft.client.Minecraft;

/** Per-module size, colour and outline. */
final class Style {
    static final float[] SIZES = {0.6F, 0.8F, 1F, 1.25F, 1.5F, 2F};
    static final String[] COLORS = {"Default", "White", "Purple", "Blue", "Red", "Green", "Pink", "Gold", "Rainbow"};
    private static final int[] VALUES = {0, 0xFFFFFF, 0x9B7CFF, 0x4DA3FF, 0xFF5566, 0x46E08A, 0xFF7ACB, 0xFFC93C};
    static final int[] size = new int[NovaClient.NAMES.length];
    static final int[] color = new int[NovaClient.NAMES.length];
    static final boolean[] outline = new boolean[NovaClient.NAMES.length];

    static void load() {
        for (int i = 0; i < size.length; i++) {
            String name = NovaClient.NAMES[i];
            size[i] = Math.max(0, Math.min(SIZES.length - 1, NovaClient.config.get("size", name, 2).getInt()));
            color[i] = Math.max(0, Math.min(COLORS.length - 1, NovaClient.config.get("color", name, 0).getInt()));
            outline[i] = NovaClient.config.get("outline", name, false).getBoolean();
        }
    }

    static void save(int i) {
        String name = NovaClient.NAMES[i];
        NovaClient.config.get("size", name, 2).set(size[i]);
        NovaClient.config.get("color", name, 0).set(color[i]);
        NovaClient.config.get("outline", name, false).set(outline[i]);
        NovaClient.config.save();
    }

    static float scale(int i) {
        return SIZES[size[i]];
    }

    /** The chosen colour as 0xRRGGBB, or the fallback when set to Default. */
    static int rgb(int i, int fallback) {
        return color[i] == 0 ? fallback : colorValue(color[i]);
    }

    /** A chosen (non-default) colour index as 0xRRGGBB. */
    static int colorValue(int index) {
        if (index == VALUES.length) {
            return java.awt.Color.HSBtoRGB((Minecraft.getSystemTime() % 3000L) / 3000F, 0.7F, 1F) & 0xFFFFFF;
        }
        return VALUES[index];
    }

    static boolean isHud(int i) {
        return i <= 5 || i == 7 || i == 24 || (i >= 32 && i <= 35) || (i >= 41 && i <= 50);
    }

    static boolean isCosmetic(int i) {
        return (i >= 9 && i <= 23) || i >= 65;
    }
}
