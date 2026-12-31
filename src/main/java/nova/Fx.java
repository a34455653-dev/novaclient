package nova;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.util.Random;

/** Original energy animation used behind the title and loading screens. */
final class Fx {
    /** Night sky, drifting snowfall in three depths, hills and pine trees. */
    static void snow(int width, int height, float time) {
        Sky.gradient(width, height);
        for (int i = 0; i < 40; i++) {
            int alpha = 90 + (int) (90 * Math.sin(time * 1.5 + i * 7));
            Gui.drawRect((i * 131) % width, (i * 37) % (height / 2), (i * 131) % width + 1,
                    (i * 37) % (height / 2) + 1, Math.max(0, alpha) << 24 | 0xFFFFFF);
        }
        Ui.round(width - 66, 16, 30, 30, 15, 0x30CFE4FF);
        Ui.round(width - 61, 21, 20, 20, 10, 0xFFEAF4FF);
        for (int x = 0; x < width; x += 2) {
            int far = (int) (height * 0.76 + Math.sin(x * 0.018) * 14 + Math.sin(x * 0.05) * 4);
            Gui.drawRect(x, far, x + 2, height, 0xFF3D5578);
        }
        for (int x = 14; x < width; x += 46) {
            pine(x + (x * 7) % 17, (int) (height * 0.83 + Math.sin(x * 0.03) * 8), 20 + (x * 13) % 16);
        }
        for (int x = 0; x < width; x += 2) {
            int near = (int) (height * 0.86 + Math.sin(x * 0.025 + 2) * 9);
            Gui.drawRect(x, near, x + 2, height, 0xFFD9E6F7);
        }
        for (int layer = 0; layer < 3; layer++) {
            for (int i = 0; i < 70; i++) {
                float speed = 12 + layer * 16 + (i % 5) * 2;
                float x = (float) ((i * 89 + layer * 37 + Math.sin(time * 0.8 + i) * (6 + layer * 5) + time * 6 * layer)
                        % width);
                if (x < 0) x += width;
                float y = (i * 61 + layer * 23 + time * speed) % (height + 8) - 4;
                float size = 1F + layer * 0.9F;
                Ui.round(x, y, size, size, size / 2F, (110 + layer * 60) << 24 | 0xFFFFFF);
            }
        }
    }

    private static void pine(int x, int base, int tall) {
        for (int i = 0; i < tall; i++) {
            int half = (i % (tall / 3 + 1)) / 2 + i / 5 + 1;
            int y = base - tall + i;
            Gui.drawRect(x - half, y, x + half, y + 1, i % (tall / 3 + 1) == 0 ? 0xFFE8F2FF : 0xFF14263C);
        }
    }

    static void energy(int width, int height, float time) {
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        Gui.drawRect(0, 0, width, height, 0xFF050309);
        float cx = width / 2F;
        float cy = height / 2F;
        float reach = Math.max(width, height) * 0.75F;

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        // Additive blending makes overlapping energy glow
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        // Slowly turning rays
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI / 9 + time * 0.08;
            double spread = 0.05 + 0.03 * Math.sin(time * 1.7 + i * 2);
            triangle(cx, cy, 70, accent,
                    cx + Math.cos(a - spread) * reach, cy + Math.sin(a - spread) * reach,
                    cx + Math.cos(a + spread) * reach, cy + Math.sin(a + spread) * reach);
        }
        // Spiralling streaks pulled towards the centre
        for (int i = 0; i < 70; i++) {
            double life = (time * (0.18 + (i % 5) * 0.03) + i * 0.137) % 1.0;
            double r = reach * (1 - life);
            double a = i * 2.39996 + life * 3.5;
            double a2 = a - 0.16;
            int color = i % 4 == 0 ? 0xFFFFFF : accent;
            triangle((float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r), (int) (230 * life), color,
                    cx + Math.cos(a2) * (r + 26), cy + Math.sin(a2) * (r + 26),
                    cx + Math.cos(a2) * (r + 22), cy + Math.sin(a2) * (r + 22));
        }
        // Jagged bolts that jump to a new shape several times a second
        Random random = new Random((long) (time * 9));
        for (int bolt = 0; bolt < 4; bolt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double x = cx;
            double y = cy;
            WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
            GL11.glLineWidth(2F);
            wr.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int step = 0; step < 10; step++) {
                point(wr, x, y, accent, 220 - step * 20);
                a += (random.nextDouble() - 0.5) * 1.3;
                x += Math.cos(a) * reach / 14;
                y += Math.sin(a) * reach / 14;
            }
            Tessellator.getInstance().draw();
            GL11.glLineWidth(1F);
        }
        // Pulsing core
        float core = 46 + (float) Math.sin(time * 3) * 8;
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        point(wr, cx, cy, accent, 150);
        for (int i = 0; i <= 40; i++) {
            double a = i * Math.PI / 20;
            point(wr, cx + Math.cos(a) * core * 2, cy + Math.sin(a) * core * 2, accent, 0);
        }
        Tessellator.getInstance().draw();

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static void triangle(float x, float y, int alpha, int color, double x2, double y2, double x3, double y3) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        point(wr, x, y, color, alpha);
        point(wr, x2, y2, color, 0);
        point(wr, x3, y3, color, 0);
        Tessellator.getInstance().draw();
    }

    private static void point(WorldRenderer wr, double x, double y, int color, int alpha) {
        wr.pos(x, y, 0).color((color >> 16) & 255, (color >> 8) & 255, color & 255, Math.max(0, alpha)).endVertex();
    }
}
