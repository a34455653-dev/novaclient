package nova;

import net.minecraft.client.gui.Gui;

import java.util.Random;

/** Animated start screen scenes. */
final class Themes extends Gui {
    static final String[] NAMES = {"Cozy Cabin", "Snow", "Energy", "Aurora", "Sakura", "Synthwave", "Deep Ocean",
            "Galaxy", "Rainy City", "Volcano", "Shadow"};
    private static final Themes G = new Themes();

    static void draw(int theme, int w, int h, float time) {
        if (theme == 0) {
            Cozy.draw(w, h, time);
            G.shootingStars(w, h, time);
        } else if (theme == 1) Fx.snow(w, h, time);
        else if (theme == 2) Fx.energy(w, h, time);
        else if (theme == 3) G.aurora(w, h, time);
        else if (theme == 4) G.sakura(w, h, time);
        else if (theme == 5) G.synthwave(w, h, time);
        else if (theme == 6) G.ocean(w, h, time);
        else if (theme == 7) G.galaxy(w, h, time);
        else if (theme == 8) G.city(w, h, time);
        else if (theme == 9) G.volcano(w, h, time);
        else G.shadow(w, h, time);
    }

    private static void dot(float x, float y, float r, int color) {
        Ui.round(x - r, y - r, r * 2, r * 2, r, color);
    }

    private void stars(int w, int h, float time, int count) {
        Random random = new Random(11);
        for (int i = 0; i < count; i++) {
            int x = random.nextInt(Math.max(1, w));
            int y = random.nextInt(Math.max(1, h));
            int alpha = 60 + (int) (190 * Math.abs(Math.sin(time * 1.4 + i)));
            drawRect(x, y, x + 1, y + 1, alpha << 24 | 0xFFFFFF);
        }
    }

    private void shootingStars(int w, int h, float time) {
        for (int i = 0; i < 2; i++) {
            float t = (time + i * 2.7F) % 5F;
            if (t > 0.9F) continue;
            float x = w * (0.15F + i * 0.4F) + t * w * 0.35F;
            float y = h * (0.05F + i * 0.08F) + t * h * 0.22F;
            for (int k = 0; k < 14; k++) {
                dot(x - k * 4, y - k * 2.4F, 1.4F - k * 0.08F, (240 - k * 17) << 24 | 0xFFFFFF);
            }
        }
    }

    private void mountains(int w, int base, int tall, float step, float shift, int color) {
        for (int x = 0; x < w; x += 3) {
            double wave = Math.sin(x * step + shift) * 0.35 + Math.sin(x * step * 2.3 + shift) * 0.2 + 0.6;
            drawRect(x, base - (int) (tall * wave), x + 3, base, color);
        }
    }

    private void aurora(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF02040F, 0xFF0C2338);
        stars(w, h * 2 / 3, time, 120);
        for (int band = 0; band < 3; band++) {
            int color = band == 0 ? 0x2EFFA0 : band == 1 ? 0x3FC8FF : 0xB060FF;
            for (int x = 0; x < w; x += 4) {
                double wave = Math.sin(x * 0.012 + time * 0.6 + band * 2) + 0.5 * Math.sin(x * 0.031 - time * 0.9);
                int top = (int) (h * (0.14 + band * 0.08) + wave * h * 0.07);
                int length = (int) (h * (0.20 + 0.08 * Math.sin(x * 0.05 + time * 2 + band)));
                drawGradientRect(x, top, x + 4, top + length, 0x00000000 | color, 0x70000000 | color);
                drawGradientRect(x, top + length, x + 4, top + length + h / 16, 0x70000000 | color, color);
            }
        }
        shootingStars(w, h, time);
        mountains(w, h, (int) (h * 0.34F), 0.016F, 0, 0xFF0A1426);
        mountains(w, h, (int) (h * 0.18F), 0.03F, 2, 0xFF050A14);
    }

    private void sakura(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF4A2E6B, 0xFFFFB7C5);
        dot(w * 0.72F, h * 0.34F, h * 0.14F, 0x55FFE0E8);
        dot(w * 0.72F, h * 0.34F, h * 0.11F, 0xFFFFE8EE);
        mountains(w, h, (int) (h * 0.36F), 0.012F, 1, 0xFF7B4A7C);
        mountains(w, h, (int) (h * 0.2F), 0.022F, 3, 0xFF4E2D55);
        // Blossom clusters on a branch
        Random random = new Random(5);
        for (int i = 0; i < w / 3; i++) drawRect(i, h / 10 + i / 6, i + 1, h / 10 + i / 6 + 4, 0xFF3A1F2B);
        for (int i = 0; i < 60; i++) {
            float x = random.nextInt(Math.max(1, w / 3));
            float y = h / 10F + x / 6 - 12 + random.nextInt(26) + (float) Math.sin(time + i) * 1.5F;
            dot(x, y, 4 + random.nextInt(4), i % 3 == 0 ? 0xEEFFF0F4 : 0xDDFF9EBB);
        }
        for (int i = 0; i < 70; i++) {
            float fall = 16 + (i % 7) * 4;
            float x = (float) ((i * 73 + time * (14 + i % 9) + Math.sin(time * 1.6 + i) * 18) % (w + 20)) - 10;
            float y = (i * 47 + time * fall) % (h + 10) - 5;
            float wide = 2.5F + (float) Math.abs(Math.sin(time * 3 + i)) * 2.5F;
            Ui.round(x, y, wide, 3, 1.5F, 0xE0FFC4D6);
        }
    }

    private void synthwave(int w, int h, float time) {
        int horizon = (int) (h * 0.6F);
        drawGradientRect(0, 0, w, horizon, 0xFF0D0221, 0xFF7A1E6E);
        stars(w, horizon / 2, time, 60);
        float cx = w / 2F;
        float r = h * 0.24F;
        for (int y = (int) (horizon - r * 1.5F); y < horizon; y++) {
            float dy = y - (horizon - r * 0.55F);
            if (Math.abs(dy) > r) continue;
            // Gaps that slide down the lower half of the sun
            if (dy > 0 && (dy + time * 8) % 9 < 1 + dy / 14) continue;
            int half = (int) Math.sqrt(r * r - dy * dy);
            int green = (int) Math.max(40, Math.min(220, 140 - dy * 2.2F));
            drawRect((int) cx - half, y, (int) cx + half, y + 1, 0xFF000000 | 255 << 16 | green << 8 | 110);
        }
        mountains(w, horizon, (int) (h * 0.13F), 0.04F, 0, 0xFF22083A);
        drawGradientRect(0, horizon, w, h, 0xFF2A0845, 0xFF05010C);
        for (int i = 0; i < 12; i++) {
            float depth = (i + time * 1.2F % 1F) / 12F;
            int y = horizon + (int) (depth * depth * (h - horizon));
            drawRect(0, y, w, y + 1, 0xCCFF3FD0);
        }
        for (int i = -10; i <= 10; i++) {
            float end = cx + i * w / 8F;
            for (int y = horizon; y < h; y += 2) {
                float f = (y - horizon) / (float) (h - horizon);
                int x = (int) (cx + i * 6 + (end - cx - i * 6) * f);
                if (x >= 0 && x < w) drawRect(x, y, x + 1, y + 2, 0xAA3FE8FF);
            }
        }
    }

    private void ocean(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF0C6C92, 0xFF020A1C);
        for (int i = 0; i < 7; i++) {
            float x = w * i / 6F + (float) Math.sin(time * 0.5 + i) * 30;
            for (int y = 0; y < h * 3 / 4; y += 4) {
                int alpha = Math.max(0, 34 - y * 34 / Math.max(1, h * 3 / 4));
                drawRect((int) x + y / 4, y, (int) x + y / 4 + 16, y + 4, alpha << 24 | 0xBFF4FF);
            }
        }
        for (int i = 0; i < 6; i++) {
            float speed = 14 + i * 5;
            boolean right = i % 2 == 0;
            float x = (i * 97 + time * speed) % (w + 60) - 30;
            if (!right) x = w - x;
            float y = h * (0.2F + i * 0.11F) + (float) Math.sin(time * 2 + i) * 5;
            int color = i % 3 == 0 ? 0xFFFF9A3D : i % 3 == 1 ? 0xFF6FE0D0 : 0xFFE86FB0;
            Ui.round(x - 9, y - 4, 18, 9, 4.5F, color);
            float tail = right ? x - 13 : x + 8;
            Ui.round(tail, y - 5 + (float) Math.sin(time * 9 + i) * 1.5F, 5, 10, 2, color);
            dot(x + (right ? 5 : -5), y - 1, 1.2F, 0xFF101018);
        }
        for (int i = 0; i < 46; i++) {
            float x = (i * 89) % Math.max(1, w) + (float) Math.sin(time * 2 + i) * 4;
            float y = h - (i * 53 + time * (18 + i % 6 * 6)) % (h + 12);
            float r = 1 + i % 4;
            dot(x, y, r, 0x40E8FBFF);
            dot(x - r / 3, y - r / 3, r / 3, 0xB0FFFFFF);
        }
        for (int x = 4; x < w; x += 14) {
            for (int k = 0; k < 8 + (x * 7) % 9; k++) {
                float sway = (float) Math.sin(time * 1.6 + x + k * 0.4) * k * 0.7F;
                drawRect((int) (x + sway), h - (k + 1) * 5, (int) (x + sway) + 3, h - k * 5, 0xFF0B4A3A);
            }
        }
    }

    private void galaxy(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF05020F, 0xFF140A30);
        stars(w, h, time, 160);
        float cx = w / 2F;
        float cy = h / 2F;
        for (int i = 0; i < 260; i++) {
            float f = (i % 65) / 65F;
            double a = f * 4.5 + (i / 65) * Math.PI / 2 + time * 0.15;
            float r = f * w * 0.42F;
            float x = cx + (float) (Math.cos(a) * r);
            float y = cy + (float) (Math.sin(a) * r * 0.45);
            int rgb = java.awt.Color.HSBtoRGB(0.62F + f * 0.3F, 0.6F, 1F) & 0xFFFFFF;
            dot(x, y, 3.2F - f * 2, 0x30000000 | rgb);
            dot(x, y, 1.1F, 0xD0000000 | rgb);
        }
        dot(cx, cy, 16, 0x40FFE8C0);
        dot(cx, cy, 7, 0xFFFFF2DC);
        for (int i = 0; i < 2; i++) {
            float x = w * (0.2F + i * 0.62F);
            float y = h * (0.24F + i * 0.5F) + (float) Math.sin(time * 0.7 + i * 3) * 5;
            float r = h * (0.07F - i * 0.02F);
            dot(x, y, r, i == 0 ? 0xFFE07A4A : 0xFF5AA8E0);
            dot(x - r * 0.3F, y - r * 0.3F, r * 0.5F, 0x35FFFFFF);
            Ui.outline(x - r * 1.8F, y - r * 0.35F, r * 3.6F, r * 0.7F, r * 0.35F, 0x99E8D8B0);
        }
        shootingStars(w, h, time);
    }

    private void city(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF0A0F1F, 0xFF2A2548);
        Random random = new Random(21);
        for (int layer = 0; layer < 2; layer++) {
            for (int x = 0; x < w; ) {
                int bw = 22 + random.nextInt(26);
                int bh = (int) (h * (layer == 0 ? 0.35 : 0.2)) + random.nextInt(Math.max(1, h / 4));
                drawRect(x, h - bh, x + bw - 2, h, layer == 0 ? 0xFF171A30 : 0xFF0B0D1A);
                for (int wx = x + 3; wx < x + bw - 6; wx += 6) {
                    for (int wy = h - bh + 4; wy < h - 6; wy += 8) {
                        int seed = wx * 31 + wy;
                        // A few windows switch on and off over time
                        if ((seed + (seed % 7 == 0 ? (int) (time / 2) : 0)) % 5 < 2) {
                            drawRect(wx, wy, wx + 3, wy + 4, layer == 0 ? 0xFF8A7A4A : 0xFFFFD27A);
                        }
                    }
                }
                x += bw;
            }
        }
        for (int i = 0; i < 3; i++) {
            float x = (time * (60 + i * 25) + i * 130) % (w + 40) - 20;
            drawRect((int) x, h - 5, (int) x + 12, h - 2, i == 1 ? 0xFFFF4455 : 0xFFFFF0B0);
        }
        for (int i = 0; i < 150; i++) {
            float x = (i * 67 + time * 40) % (w + 20) - 10;
            float y = (i * 43 + time * (210 + i % 5 * 30)) % (h + 12) - 6;
            drawRect((int) x, (int) y, (int) x + 1, (int) y + 6, 0x779AC0FF);
        }
        float flash = time % 7F;
        if (flash < 0.25F && (int) (flash * 30) % 2 == 0) drawRect(0, 0, w, h, 0x45DDE6FF);
    }

    /** Dim grey block hills drifting past, with a red glow. */
    private void shadow(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF2E2E32, 0xFF101012);
        int[] colors = {0xFF3A3A40, 0xFF2A2A2F, 0xFF1B1B1F};
        for (int layer = 0; layer < 3; layer++) {
            int block = 8 + layer * 5;
            float pan = time * (3 + layer * 5);
            int first = (int) (pan / block);
            float shift = pan % block;
            for (int c = 0; c <= w / block + 1; c++) {
                int column = c + first;
                double wave = Math.sin(column * 0.23 + layer * 2) + 0.6 * Math.sin(column * 0.61 + layer);
                int tall = ((int) (h * (0.46 - layer * 0.12) + wave * block * 1.6)) / block * block;
                float x = c * block - shift;
                Gui.drawRect((int) x, h - tall, (int) x + block, h, colors[layer]);
                Gui.drawRect((int) x, h - tall, (int) x + block, h - tall + 2, 0x18FFFFFF);
                if ((column * 7 + layer) % 11 == 0) {
                    Gui.drawRect((int) x, h - tall - block * 3, (int) x + block, h - tall, colors[layer]);
                    Gui.drawRect((int) x - block, h - tall - block * 4, (int) x + block * 2,
                            h - tall - block * 2, colors[layer]);
                }
            }
            // A thin haze between the layers softens the distance
            drawRect(0, 0, w, h, 0x18141416);
        }
        drawGradientRect(0, h * 2 / 3, w, h, 0x00C01828, 0x50C01828);
        for (int i = 0; i < 30; i++) {
            float x = (i * 97) % Math.max(1, w) + (float) Math.sin(time + i) * 8;
            float y = h - (i * 53 + time * (9 + i % 5 * 4)) % (h + 8);
            dot(x, y, 1, 0x70FF4455);
        }
    }

    private void volcano(int w, int h, float time) {
        drawGradientRect(0, 0, w, h, 0xFF12040A, 0xFF6A1E14);
        stars(w, h / 3, time, 40);
        int peak = (int) (h * 0.34F);
        int cx = w / 2;
        for (int y = peak; y < h; y++) {
            int half = 18 + (y - peak) * w / (h * 2);
            drawRect(cx - half, y, cx + half, y + 1, 0xFF1C0D10);
        }
        float pulse = 1 + (float) Math.sin(time * 3) * 0.12F;
        dot(cx, peak, 34 * pulse, 0x30FF6A20);
        dot(cx, peak, 18 * pulse, 0x80FF8A20);
        for (int stream = 0; stream < 5; stream++) {
            for (int y = peak; y < h; y += 3) {
                int x = cx + (stream - 2) * (7 + (y - peak) / 5) + (int) (Math.sin(y * 0.09 + stream) * 4);
                boolean bright = (y - time * 30 + stream * 17) % 26 < 8;
                drawRect(x, y, x + 3, y + 3, bright ? 0xFFFFD040 : 0xFFE0481A);
            }
        }
        for (int i = 0; i < 80; i++) {
            float life = (time * (0.25F + i % 5 * 0.05F) + i * 0.0971F) % 1F;
            float x = cx + (float) Math.sin(i * 2.4) * life * w * 0.35F;
            float y = peak - (float) Math.sin(life * Math.PI * 0.8) * h * (0.2F + (i % 7) * 0.03F) + life * life * h * 0.3F;
            dot(x, y, 2.6F * (1 - life) + 0.5F, i % 3 == 0 ? 0xFFFFE070 : 0xFFFF6A20);
        }
        for (int i = 0; i < 6; i++) {
            float life = (time * 0.09F + i / 6F) % 1F;
            dot(cx + life * w * 0.3F, peak - life * h * 0.35F, 10 + life * 26, (int) (90 * (1 - life)) << 24 | 0x3A3038);
        }
    }
}
