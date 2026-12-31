package nova;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

import java.util.Random;

/** A winter evening: cabin with warm windows, pine trees, campfire and falling snow. */
final class Cozy extends Gui {
    private static final Cozy INSTANCE = new Cozy();

    static void draw(int w, int h, float time) {
        INSTANCE.paint(w, h, time);
    }

    private void paint(int w, int h, float time) {
        int ground = (int) (h * 0.76F);
        drawGradientRect(0, 0, w, h / 2, 0xFF0B1030, 0xFF3B2A5C);
        drawGradientRect(0, h / 2, w, ground, 0xFF3B2A5C, 0xFFD9806A);
        Random random = new Random(7);
        for (int i = 0; i < 90; i++) {
            int x = random.nextInt(Math.max(1, w));
            int y = random.nextInt(Math.max(1, h / 2));
            int alpha = 90 + (int) (160 * Math.abs(Math.sin(time * 1.3 + i)));
            drawRect(x, y, x + 1, y + 1, (alpha << 24) | 0xFFFFFF);
        }
        // Moon with a soft glow
        float mx = w * 0.82F;
        float my = h * 0.17F;
        for (int i = 3; i >= 1; i--) circle(mx, my, 14 + i * 7, 0x14FFF2C8);
        circle(mx, my, 14, 0xFFFFF2C8);
        circle(mx - 4, my - 3, 3, 0x33B8A878);
        circle(mx + 5, my + 4, 2, 0x33B8A878);

        hills(w, ground, (int) (h * 0.20F), 0.018F, 0xFF2C2350);
        hills(w, ground, (int) (h * 0.11F), 0.031F, 0xFF1D1A3D);
        for (int i = 0; i < w / 26 + 1; i++) {
            int x = i * 26 + random.nextInt(14);
            pine(x, ground + 2, 18 + random.nextInt(22), 0xFF10182E);
        }
        drawGradientRect(0, ground, w, h, 0xFFC9D4F0, 0xFF7C89B8);

        cabin((int) (w * 0.40F), ground + h / 20, Math.max(34, h / 6), time);
        pine((int) (w * 0.33F), ground + h / 12, h / 4, 0xFF16263A);
        pine((int) (w * 0.95F), ground + h / 14, h / 3, 0xFF132033);
        fire((int) (w * 0.53F), (int) (h * 0.90F), time);

        Random flake = new Random(3);
        for (int i = 0; i < 110; i++) {
            float speed = 8 + flake.nextInt(18);
            float x = (flake.nextInt(Math.max(1, w)) + (float) Math.sin(time * 0.8 + i) * 9 + w) % w;
            float y = (flake.nextInt(Math.max(1, h)) + time * speed) % h;
            int size = speed > 20 ? 2 : 1;
            drawRect((int) x, (int) y, (int) x + size, (int) y + size, 0xB0FFFFFF);
        }
    }

    private void circle(float x, float y, float r, int color) {
        Ui.round(x - r, y - r, r * 2, r * 2, r, color);
    }

    private void hills(int w, int base, int tall, float step, int color) {
        for (int x = 0; x < w; x += 3) {
            double wave = Math.sin(x * step) * 0.35 + Math.sin(x * step * 2.7 + 2) * 0.15 + 0.6;
            drawRect(x, base - (int) (tall * wave), x + 3, base, color);
        }
    }

    private void pine(int x, int base, int tall, int color) {
        for (int y = 0; y < tall; y++) {
            // Three stacked skirts
            int tier = y % Math.max(1, tall / 3);
            int half = 1 + y / 6 + tier / 2;
            drawRect(x - half, base - tall + y, x + half, base - tall + y + 1, color);
        }
        drawRect(x - 2, base, x + 2, base + tall / 8, color);
    }

    private void cabin(int x, int base, int size, float time) {
        int half = size;
        int wall = size * 2 / 3;
        drawRect(x - half, base - wall, x + half, base, 0xFF4A2E22);
        for (int y = base - wall + 5; y < base; y += 6) drawRect(x - half, y, x + half, y + 1, 0xFF331E17);
        for (int i = 0; i < wall; i++) {
            int spread = (half + 8) * i / wall;
            drawRect(x - spread, base - wall * 2 + i, x + spread, base - wall * 2 + i + 1,
                    i % 5 == 0 ? 0xFFD8E2F8 : 0xFFEFF3FF);
        }
        drawRect(x + half / 2, base - wall * 2 + 2, x + half / 2 + 8, base - wall - 6, 0xFF5A3A30);
        for (int i = 0; i < 6; i++) {
            float life = (time * 0.18F + i / 6F) % 1F;
            circle(x + half / 2 + 4 + (float) Math.sin(time + i) * 5 + life * 14, base - wall * 2 - life * size,
                    3 + life * 6, (int) (90 * (1F - life)) << 24 | 0xDDDDEE);
        }
        int glow = 200 + (int) (30 * Math.sin(time * 2.3));
        for (int side = -1; side <= 1; side += 2) {
            int cx = x + side * half / 2;
            circle(cx, base - wall / 2F, size / 3F, 0x22FFB040);
            drawRect(cx - size / 6, base - wall * 3 / 4, cx + size / 6, base - wall / 4, 0xFF000000 | 255 << 16 | glow << 8 | 90);
            drawRect(cx - 1, base - wall * 3 / 4, cx + 1, base - wall / 4, 0xFF331E17);
            drawRect(cx - size / 6, base - wall / 2 - 1, cx + size / 6, base - wall / 2 + 1, 0xFF331E17);
        }
        drawRect(x - size / 7, base - wall / 2, x + size / 7, base, 0xFF2A1712);
    }

    private void fire(int x, int y, float time) {
        for (int i = 4; i >= 1; i--) circle(x, y - 6, 10 + i * 9 + (float) Math.sin(time * 7) * 2, 0x10FF8A20);
        drawRect(x - 11, y - 2, x + 11, y + 2, 0xFF3A2218);
        for (int i = 0; i < 26; i++) {
            float life = (time * 1.3F + i * 0.137F) % 1F;
            float px = x + (float) Math.sin(i * 2.4) * 8 * (1F - life) + (float) Math.sin(time * 6 + i) * 1.5F;
            float r = 4.5F * (1F - life);
            int color = life < 0.3F ? 0xEEFFF0A0 : life < 0.65F ? 0xDDFF9A20 : 0x99D83A18;
            circle(px, y - 3 - life * 24, Math.max(0.6F, r), color);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
    }
}
