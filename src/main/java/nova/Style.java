package nova;

import net.minecraft.client.Minecraft;

/** Per-module size, colour, shape and other looks. */
final class Style {
    static final float[] SIZES = {0.6F, 0.8F, 1F, 1.25F, 1.5F, 2F};
    static final String[] COLORS = {"Default", "White", "Purple", "Blue", "Red", "Green", "Pink", "Gold", "Rainbow"};
    private static final int[] VALUES = {0, 0xFFFFFF, 0x9B7CFF, 0x4DA3FF, 0xFF5566, 0x46E08A, 0xFF7ACB, 0xFFC93C};
    static final String[] SHAPES = {"Square", "Rounded", "Pill"};
    static final String[] PARTICLE_SHAPES = {"Gem", "Star", "Heart", "Cube"};
    static final String[] BACKGROUNDS = {"Off", "Light", "Dark"};
    static final float[] SPEEDS = {0.5F, 1F, 1.6F, 2.5F};
    static final int[] size = new int[NovaClient.NAMES.length];
    static final int[] color = new int[NovaClient.NAMES.length];
    static final int[] shape = new int[NovaClient.NAMES.length];
    static final int[] particle = new int[NovaClient.NAMES.length];
    static final int[] background = new int[NovaClient.NAMES.length];
    static final int[] speed = new int[NovaClient.NAMES.length];
    static final boolean[] outline = new boolean[NovaClient.NAMES.length];
    static final boolean[] shadow = new boolean[NovaClient.NAMES.length];

    private static int number(String category, String name, int fallback, int count) {
        return Math.max(0, Math.min(count - 1, NovaClient.config.get(category, name, fallback).getInt()));
    }

    static void load() {
        for (int i = 0; i < size.length; i++) {
            String name = NovaClient.NAMES[i];
            size[i] = number("size", name, 2, SIZES.length);
            color[i] = number("color", name, 0, COLORS.length);
            shape[i] = number("shape", name, 1, SHAPES.length);
            particle[i] = number("particleShape", name, 0, PARTICLE_SHAPES.length);
            background[i] = number("background", name, 1, BACKGROUNDS.length);
            speed[i] = number("speed", name, 1, SPEEDS.length);
            outline[i] = NovaClient.config.get("outline", name, false).getBoolean();
            shadow[i] = NovaClient.config.get("shadow", name, true).getBoolean();
        }
    }

    static void save(int i) {
        String name = NovaClient.NAMES[i];
        NovaClient.config.get("size", name, 2).set(size[i]);
        NovaClient.config.get("color", name, 0).set(color[i]);
        NovaClient.config.get("shape", name, 1).set(shape[i]);
        NovaClient.config.get("particleShape", name, 0).set(particle[i]);
        NovaClient.config.get("background", name, 1).set(background[i]);
        NovaClient.config.get("speed", name, 1).set(speed[i]);
        NovaClient.config.get("outline", name, false).set(outline[i]);
        NovaClient.config.get("shadow", name, true).set(shadow[i]);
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

    /** Background and outline behind a HUD element, in the module's shape. */
    static void box(int i, float x, float y, float w, float h) {
        float r = shape[i] == 0 ? 0F : shape[i] == 1 ? 3F : Math.min(w, h) / 2F;
        if (background[i] > 0) Ui.round(x, y, w, h, r, background[i] == 1 ? 0x55000000 : 0xBB000000);
        if (outline[i]) Ui.outline(x, y, w, h, r, 0xFF000000 | rgb(i, NovaClient.accentColor() & 0xFFFFFF));
    }

    static boolean isHud(int i) {
        return i <= 5 || i == 7 || i == 24 || (i >= 32 && i <= 35) || (i >= 41 && i <= 50);
    }

    static boolean isCosmetic(int i) {
        return Look.isCosmetic(i);
    }
}
