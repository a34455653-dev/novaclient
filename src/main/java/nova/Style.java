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
    static final int DEFAULT = -1;
    static final int RAINBOW = -2;
    /** Size in percent, 50 to 200. */
    static final int[] size = new int[NovaClient.NAMES.length];
    /** 0xRRGGBB, or DEFAULT or RAINBOW. */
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
            // Carry over the fixed sizes and colours of older versions
            int oldSize = number("size", name, 2, SIZES.length);
            int oldColor = number("color", name, 0, COLORS.length);
            size[i] = clampSize(NovaClient.config.get("scale", name, Math.round(SIZES[oldSize] * 100)).getInt());
            int carried = oldColor == 0 ? DEFAULT : oldColor == VALUES.length ? RAINBOW : VALUES[oldColor];
            color[i] = NovaClient.config.get("rgb", name, carried).getInt();
            shape[i] = number("shape", name, 1, SHAPES.length);
            particle[i] = number("particleShape", name, 0, PARTICLE_SHAPES.length);
            background[i] = number("background", name, 1, BACKGROUNDS.length);
            speed[i] = number("speed", name, 1, SPEEDS.length);
            outline[i] = NovaClient.config.get("outline", name, false).getBoolean();
            shadow[i] = NovaClient.config.get("shadow", name, true).getBoolean();
        }
    }

    static int clampSize(int percent) {
        return Math.max(50, Math.min(200, percent));
    }

    static void save(int i) {
        write(i);
        NovaClient.config.save();
    }

    private static void write(int i) {
        String name = NovaClient.NAMES[i];
        NovaClient.config.get("scale", name, 100).set(size[i]);
        NovaClient.config.get("rgb", name, DEFAULT).set(color[i]);
        NovaClient.config.get("shape", name, 1).set(shape[i]);
        NovaClient.config.get("particleShape", name, 0).set(particle[i]);
        NovaClient.config.get("background", name, 1).set(background[i]);
        NovaClient.config.get("speed", name, 1).set(speed[i]);
        NovaClient.config.get("outline", name, false).set(outline[i]);
        NovaClient.config.get("shadow", name, true).set(shadow[i]);
    }

    /** Keeps every module's looks with a profile. */
    static void saveProfile(String category) {
        for (int i = 0; i < size.length; i++) {
            NovaClient.config.get(category, NovaClient.NAMES[i] + " style", "").set(size[i] + "," + color[i] + ","
                    + shape[i] + "," + particle[i] + "," + background[i] + "," + speed[i] + ","
                    + (outline[i] ? 1 : 0) + "," + (shadow[i] ? 1 : 0));
        }
    }

    static void loadProfile(String category) {
        for (int i = 0; i < size.length; i++) {
            String key = NovaClient.NAMES[i] + " style";
            if (!NovaClient.config.hasKey(category, key)) continue;
            String[] v = NovaClient.config.get(category, key, "").getString().split(",");
            if (v.length != 8) continue;
            try {
                size[i] = clampSize(Integer.parseInt(v[0]));
                color[i] = Integer.parseInt(v[1]);
                shape[i] = Math.max(0, Math.min(SHAPES.length - 1, Integer.parseInt(v[2])));
                particle[i] = Math.max(0, Math.min(PARTICLE_SHAPES.length - 1, Integer.parseInt(v[3])));
                background[i] = Math.max(0, Math.min(BACKGROUNDS.length - 1, Integer.parseInt(v[4])));
                speed[i] = Math.max(0, Math.min(SPEEDS.length - 1, Integer.parseInt(v[5])));
                outline[i] = v[6].equals("1");
                shadow[i] = v[7].equals("1");
                write(i);
            } catch (NumberFormatException ignored) {
                // A hand-edited entry: keep the current looks
            }
        }
        NovaClient.config.save();
    }

    static float scale(int i) {
        return size[i] / 100F;
    }

    /** The chosen colour as 0xRRGGBB, or the fallback when set to Default. */
    static int rgb(int i, int fallback) {
        return color[i] == DEFAULT ? fallback : colorValue(color[i]);
    }

    /** A chosen (non-default) colour as 0xRRGGBB. */
    static int colorValue(int value) {
        if (value == RAINBOW) {
            return java.awt.Color.HSBtoRGB((Minecraft.getSystemTime() % 3000L) / 3000F, 0.7F, 1F) & 0xFFFFFF;
        }
        return value & 0xFFFFFF;
    }

    /** Background and outline behind a HUD element, in the module's shape. */
    static void box(int i, float x, float y, float w, float h) {
        float r = shape[i] == 0 ? 0F : shape[i] == 1 ? 3F : Math.min(w, h) / 2F;
        if (background[i] > 0) Ui.round(x, y, w, h, r, background[i] == 1 ? 0x55000000 : 0xBB000000);
        if (outline[i]) Ui.outline(x, y, w, h, r, 0xFF000000 | rgb(i, NovaClient.accentColor() & 0xFFFFFF));
    }

    static boolean isHud(int i) {
        return i == Utilities.BOSSBAR || i == Utilities.PACK || i <= 5 || i == 7 || i == 24 || (i >= 32 && i <= 35) || (i >= 41 && i <= 50);
    }

    static boolean isCosmetic(int i) {
        return Look.isCosmetic(i);
    }
}
