package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.awt.Color;

/** Animated cosmetics, drawn on you and on other SEclient players. */
public class Cosmetics {
    private static final double NECK = 1.41;

    @SubscribeEvent
    public void onRender(RenderPlayerEvent.Post event) {
        EntityPlayer player = event.entityPlayer;
        if (player.isInvisible() || player.isPlayerSleeping()) return;
        Minecraft mc = Minecraft.getMinecraft();
        boolean self = player == mc.thePlayer;
        Sync.Remote remote = null;
        if (!self) {
            if (!Sync.enabled || mc.thePlayer == null || player.getDistanceSqToEntity(mc.thePlayer) > 48 * 48) return;
            remote = Sync.players.get(player.getName().toLowerCase());
            if (remote == null) return;
        }
        boolean[] on = self ? NovaClient.enabled : remote.look.on;
        sizes = self ? Style.size : remote.look.size;
        colors = self ? Style.color : remote.look.color;
        capeStyle = self ? NovaClient.cape : remote.look.cape;
        capeImage = self ? (capeStyle == Capes.STYLES.length - 1 ? Capes.customTexture() : null) : remote.capeImage;
        capeFrames = self ? Capes.frames() : remote.capeFrames;
        boolean any = false;
        for (int i = 9; i < on.length; i++) any |= on[i] && Look.isCosmetic(i);
        if (!any) return;

        final float partial = event.partialRenderTick;
        float body = lerp(player.prevRenderYawOffset, player.renderYawOffset, partial);
        float head = lerp(player.prevRotationYawHead, player.rotationYawHead, partial);
        float pitch = lerp(player.prevRotationPitch, player.rotationPitch, partial);
        final float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        final float speed = Math.min(1F, (float) Math.hypot(player.posX - player.prevPosX, player.posZ - player.prevPosZ) * 4F);
        double sneak = player.isSneaking() ? -0.25 : 0;

        GlStateManager.pushMatrix();
        GlStateManager.translate(event.x, event.y + sneak, event.z);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        // Full brightness so cosmetics glow in the dark
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);

        // Parts that follow the body
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-body, 0F, 1F, 0F);
        if (on[11]) part(11, 1.28, -0.17, () -> wings(time, speed));
        if (on[15]) part(15, 1.39, -0.15, () -> cape(time, speed));
        if (on[18]) part(18, 1.25, -0.19, () -> dragonWings(time, speed));
        if (on[65]) part(65, 1.25, -0.18, () -> butterfly(time, speed));
        GlStateManager.popMatrix();

        // Parts that follow the head
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-head, 0F, 1F, 0F);
        GlStateManager.translate(0, NECK, 0);
        GlStateManager.rotate(pitch, 1F, 0F, 0F);
        GlStateManager.translate(0, -NECK, 0);
        if (on[9]) part(9, 2.1, 0, () -> halo(time));
        if (on[10]) part(10, 1.86, 0, () -> hat(time));
        if (on[12]) part(12, 1.86, 0, () -> crown(time));
        if (on[13]) part(13, 1.85, 0, () -> horns());
        if (on[14]) part(14, 1.86, 0, () -> ears(time));
        if (on[19]) part(19, 1.87, 0, () -> topHat(time));
        if (on[20]) part(20, 1.66, 0, () -> headphones(time));
        if (on[69]) part(69, 1.86, 0, () -> bunny(time));
        GlStateManager.popMatrix();

        if (on[66]) part(66, 0, 0, () -> runes(time));
        if (on[67]) part(67, 1.2, 0, () -> swords(time));
        if (on[68]) part(68, 1.1, 0, () -> rings(time));
        if (on[16]) part(16, 1.1, 0, () -> crystals(time));
        if (on[17]) part(17, 1.0, 0, () -> sparkles(time));
        if (on[21]) part(21, 0, 0, () -> flames(time));
        if (on[22]) part(22, 2.45, 0, () -> snow(time));
        if (on[23]) part(23, 1.75, 0, () -> pet(time));

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private int tinted = -1;
    private int[] sizes;
    private int[] colors;
    private int capeStyle;
    private int capeFrames = 1;
    private ResourceLocation capeImage;

    /** Draws one cosmetic at its chosen size and colour. */
    private void part(int module, double y, double z, Runnable draw) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, y, z);
        float scale = Style.SIZES[sizes[module]];
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0, -y, -z);
        tinted = colors[module] == 0 ? -1 : Style.colorValue(colors[module]);
        current = this;
        draw.run();
        tinted = -1;
        GlStateManager.popMatrix();
    }

    private static Cosmetics current;

    private void butterfly(float time, float speed) {
        float flap = (float) Math.sin(time * (4F + speed * 4F));
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.05, 1.22, -0.18);
            GlStateManager.rotate(side * (35F + flap * 30F), 0F, 1F, 0F);
            lobe(side, 0.42, 0.28, 0.50, 0.36, rgb(0.55F + time * 0.05F, 0.8F, 1F));
            lobe(side, 0.30, -0.26, 0.34, 0.26, rgb(0.85F + time * 0.05F, 0.7F, 1F));
            gem(side * 0.55, 0.38, 0.01, 0.06, 0.08, 0xFFFFFF);
            gem(side * 0.34, -0.30, 0.01, 0.04, 0.05, 0xFFF0A0);
            GlStateManager.popMatrix();
        }
    }

    private void lobe(int side, double cx, double cy, double rx, double ry, int edge) {
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, 0, 0, 0, 0x201040, 240);
        for (int i = 0; i <= 24; i++) {
            double a = i * Math.PI / 12;
            double wobble = 1 + 0.08 * Math.sin(a * 5);
            point(wr, side * (cx + Math.cos(a) * rx * wobble), cy + Math.sin(a) * ry * wobble, 0, edge, 210);
        }
        end();
    }

    private void runes(float time) {
        int color = NovaClient.accentColor() & 0xFFFFFF;
        ring(0.03, 0.82, 0.88, color, 230, 230);
        ring(0.03, 0.52, 0.55, color, 200, 200);
        ring(0.03, 0.88, 1.10, color, 110, 0);
        for (int star = 0; star < 2; star++) {
            WorldRenderer wr = begin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 3; i++) {
                double a = time * 0.8 + star * Math.PI + i * Math.PI * 2 / 3;
                point(wr, Math.cos(a) * 0.82, 0.035, Math.sin(a) * 0.82, 0xFFFFFF, 220);
            }
            end();
        }
        for (int i = 0; i < 8; i++) {
            double a = -time * 0.6 + i * Math.PI / 4;
            double lift = 0.08 + 0.06 * Math.sin(time * 3 + i);
            gem(Math.cos(a) * 0.70, lift, Math.sin(a) * 0.70, 0.03, 0.06, color);
        }
    }

    private void swords(float time) {
        for (int i = 0; i < 4; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(time * 70F + i * 90F, 0F, 1F, 0F);
            GlStateManager.translate(0, 1.15 + Math.sin(time * 2 + i) * 0.12, 0.85);
            // Blade, edge highlight, guard and grip, pointing down
            flat(-0.04, -0.28, 0.04, 0.22, 0x9FD8FF, 235);
            flat(-0.012, -0.28, 0.012, 0.22, 0xFFFFFF, 255);
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, -0.04, -0.28, 0, 0x9FD8FF, 235);
            point(wr, 0.04, -0.28, 0, 0x9FD8FF, 235);
            point(wr, 0, -0.40, 0, 0xFFFFFF, 255);
            end();
            flat(-0.13, 0.22, 0.13, 0.27, 0xFFC93C, 255);
            flat(-0.025, 0.27, 0.025, 0.40, 0x6A3D1F, 255);
            gem(0, 0.43, 0, 0.035, 0.04, 0xFF3355);
            GlStateManager.popMatrix();
        }
    }

    private void flat(double x1, double y1, double x2, double y2, int color, int alpha) {
        WorldRenderer wr = begin(GL11.GL_QUADS);
        point(wr, x1, y1, 0, color, alpha);
        point(wr, x2, y1, 0, color, alpha);
        point(wr, x2, y2, 0, color, alpha);
        point(wr, x1, y2, 0, color, alpha);
        end();
    }

    private void rings(float time) {
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 1.1, 0);
            GlStateManager.rotate(time * (50F - i * 90F), 0F, 1F, 0F);
            GlStateManager.rotate(i == 0 ? 20F : -28F, 1F, 0F, 0F);
            int color = rgb(0.08F + i * 0.5F + time * 0.03F, 0.6F, 1F);
            ring(0, 0.66 + i * 0.12, 0.74 + i * 0.12, color, 220, 90);
            gem(0.70 + i * 0.12, 0, 0, 0.06, 0.06, 0xFFFFFF);
            GlStateManager.popMatrix();
        }
    }

    private void bunny(float time) {
        for (int side = -1; side <= 1; side += 2) {
            double sway = Math.sin(time * 2.5 + side) * 0.04;
            double flop = side > 0 && time % 5F < 0.8F ? Math.sin(time % 5F / 0.8F * Math.PI) * 0.16 : 0;
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, side * 0.12, 1.86, 0.02, 0xFFFFFF, 255);
            point(wr, side * 0.05, 2.02, 0.02, 0xF2F2F8, 255);
            point(wr, side * (0.09 + sway), 2.30 - flop * 0.4, 0.02, 0xF2F2F8, 255);
            point(wr, side * (0.16 + sway + flop), 2.34 - flop, 0.02, 0xFFFFFF, 255);
            point(wr, side * 0.21, 2.03, 0.02, 0xDDDDE8, 255);
            end();
            wr = begin(GL11.GL_TRIANGLES);
            point(wr, side * 0.13, 1.91, 0.027, 0xFF9EC4, 255);
            point(wr, side * 0.09, 2.08, 0.027, 0xFFC4DC, 255);
            point(wr, side * (0.14 + sway + flop * 0.6), 2.25 - flop * 0.7, 0.027, 0xFFC4DC, 255);
            end();
        }
    }

    private static float lerp(float from, float to, float t) {
        float diff = to - from;
        while (diff < -180F) diff += 360F;
        while (diff >= 180F) diff -= 360F;
        return from + diff * t;
    }

    private static int rgb(float hue, float saturation, float brightness) {
        return Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF;
    }

    private static WorldRenderer begin(int mode) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        return wr;
    }

    private static void end() {
        Tessellator.getInstance().draw();
    }

    private static void point(WorldRenderer wr, double x, double y, double z, int color, int alpha) {
        if (current != null && current.tinted >= 0) {
            // Keep the shading of the original colour, in the chosen hue
            int light = Math.max((color >> 16) & 255, Math.max((color >> 8) & 255, color & 255));
            int r = ((current.tinted >> 16) & 255) * light / 255;
            int g = ((current.tinted >> 8) & 255) * light / 255;
            color = (r << 16) | (g << 8) | ((current.tinted & 255) * light / 255);
        }
        wr.pos(x, y, z).color((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha).endVertex();
    }

    private void ring(double y, double inner, double outer, int color, int innerAlpha, int outerAlpha) {
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 40; i++) {
            double a = i * Math.PI * 2 / 40;
            point(wr, Math.cos(a) * outer, y, Math.sin(a) * outer, color, outerAlpha);
            point(wr, Math.cos(a) * inner, y, Math.sin(a) * inner, color, innerAlpha);
        }
        end();
    }

    /** Eight-sided gem made of two pyramids. */
    private void gem(double x, double y, double z, double width, double height, int color) {
        for (int tip = -1; tip <= 1; tip += 2) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, x, y + tip * height, z, 0xFFFFFF, 240);
            for (int i = 0; i <= 8; i++) {
                double a = i * Math.PI / 4;
                point(wr, x + Math.cos(a) * width, y, z + Math.sin(a) * width, color, i % 2 == 0 ? 230 : 140);
            }
            end();
        }
    }

    private void halo(float time) {
        double y = 2.12 + Math.sin(time * 2) * 0.035;
        ring(y, 0.21, 0.29, 0xFFD84A, 255, 255);
        ring(y, 0.29, 0.40, 0xFFD84A, 130, 0);
        ring(y, 0.12, 0.21, 0xFFF3B0, 0, 130);
        for (int i = 0; i < 6; i++) {
            double a = time * 1.5 + i * Math.PI / 3;
            gem(Math.cos(a) * 0.25, y + 0.02, Math.sin(a) * 0.25, 0.022, 0.05, 0xFFF6C0);
        }
    }

    private void hat(float time) {
        // Striped cone whose colours spin
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            double b = (i + 1) * Math.PI / 12;
            int color = rgb(i / 24F + time * 0.2F, 0.65F, 1F);
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, 0, 2.28, 0, 0xFFFFFF, 220);
            point(wr, Math.cos(a) * 0.50, 1.86, Math.sin(a) * 0.50, color, 190);
            point(wr, Math.cos(b) * 0.50, 1.86, Math.sin(b) * 0.50, color, 190);
            end();
        }
        ring(1.86, 0.50, 0.55, rgb(time * 0.2F, 0.5F, 1F), 255, 255);
        gem(0, 2.33, 0, 0.045, 0.07, rgb(time * 0.2F + 0.5F, 0.6F, 1F));
    }

    private void crown(float time) {
        double r = 0.25;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double b = (i + 1) * Math.PI / 4;
            double mid = (a + b) / 2;
            WorldRenderer wr = begin(GL11.GL_QUADS);
            point(wr, Math.cos(a) * r, 1.86, Math.sin(a) * r, 0xC98A00, 255);
            point(wr, Math.cos(b) * r, 1.86, Math.sin(b) * r, 0xC98A00, 255);
            point(wr, Math.cos(b) * r, 1.95, Math.sin(b) * r, 0xFFD23F, 255);
            point(wr, Math.cos(a) * r, 1.95, Math.sin(a) * r, 0xFFD23F, 255);
            end();
            wr = begin(GL11.GL_TRIANGLES);
            point(wr, Math.cos(a) * r, 1.95, Math.sin(a) * r, 0xFFD23F, 255);
            point(wr, Math.cos(b) * r, 1.95, Math.sin(b) * r, 0xFFD23F, 255);
            point(wr, Math.cos(mid) * r, 2.08, Math.sin(mid) * r, 0xFFF2A8, 255);
            end();
            int jewel = i % 2 == 0 ? 0xFF2D55 : 0x2DA8FF;
            gem(Math.cos(mid) * r, 1.905, Math.sin(mid) * r, 0.025, 0.03, jewel);
        }
        gem(0, 2.14 + Math.sin(time * 3) * 0.02, 0, 0.035, 0.06, 0xFF2D55);
    }

    private void horns() {
        for (int side = -1; side <= 1; side += 2) {
            // Each segment is thinner and bends further up and out
            double[] xs = {0.14, 0.23, 0.28, 0.27};
            double[] ys = {1.85, 1.95, 2.06, 2.18};
            double[] widths = {0.065, 0.048, 0.030, 0.0};
            int[] colors = {0x3A0000, 0x8E0000, 0xD01010, 0xFF6A3D};
            for (int s = 0; s < 3; s++) {
                WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
                for (int i = 0; i <= 8; i++) {
                    double a = i * Math.PI / 4;
                    double cos = Math.cos(a);
                    double sin = Math.sin(a);
                    point(wr, side * (xs[s] + cos * widths[s]), ys[s], 0.08 + sin * widths[s], colors[s], 255);
                    point(wr, side * (xs[s + 1] + cos * widths[s + 1]), ys[s + 1], 0.08 + sin * widths[s + 1],
                            colors[s + 1], 255);
                }
                end();
            }
        }
    }

    private void ears(float time) {
        // Short twitch every few seconds
        double twitch = time % 4F < 0.3F ? Math.sin(time % 4F / 0.3F * Math.PI) * 0.05 : 0;
        for (int side = -1; side <= 1; side += 2) {
            double tipX = side * (0.22 + twitch);
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, side * 0.05, 1.86, 0.05, 0x2A2A33, 255);
            point(wr, side * 0.24, 1.86, 0.05, 0x2A2A33, 255);
            point(wr, tipX, 2.08 - twitch, 0.05, 0x55556A, 255);
            point(wr, side * 0.09, 1.88, 0.056, 0xFF9EC4, 255);
            point(wr, side * 0.21, 1.88, 0.056, 0xFF9EC4, 255);
            point(wr, tipX * 0.97, 2.02 - twitch, 0.056, 0xFFD1E3, 255);
            end();
        }
    }

    private void wings(float time, float speed) {
        float flap = (float) Math.sin(time * (2.5F + speed * 5F));
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.06, 1.28, -0.17);
            GlStateManager.rotate(side * (28F + flap * (16F + speed * 14F)), 0F, 1F, 0F);
            // Three layers of feathers, longest at the back
            for (int layer = 0; layer < 3; layer++) {
                int count = 11 - layer * 2;
                double size = 1.0 - layer * 0.24;
                double z = -0.012 * (2 - layer);
                for (int i = 0; i < count; i++) {
                    double along = i / (double) (count - 1);
                    double rootX = side * along * 0.75 * size;
                    double rootY = Math.sin(along * Math.PI * 0.8) * 0.32 * size + along * 0.12;
                    double angle = Math.toRadians(-92 + along * 100) + flap * 0.08 * along;
                    double length = (0.34 + along * 0.38) * size;
                    feather(side, rootX, rootY, z, angle, length, 0.075 * size,
                            rgb(0.72F + (float) along * 0.16F + time * 0.03F, 0.15F + layer * 0.05F, 1F),
                            rgb(0.68F + (float) along * 0.2F + time * 0.03F, 0.75F - layer * 0.2F, 1F));
                }
            }
            GlStateManager.popMatrix();
        }
    }

    private void feather(int side, double x, double y, double z, double angle, double length, double width,
                         int rootColor, int tipColor) {
        double dx = side * Math.cos(angle);
        double dy = Math.sin(angle);
        double px = -dy * width / 2;
        double py = dx * width / 2;
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, x, y, z, rootColor, 245);
        point(wr, x + dx * length * 0.3 + px, y + dy * length * 0.3 + py, z, rootColor, 235);
        point(wr, x + dx * length * 0.8 + px * 0.8, y + dy * length * 0.8 + py * 0.8, z, tipColor, 220);
        point(wr, x + dx * length, y + dy * length, z, tipColor, 180);
        point(wr, x + dx * length * 0.8 - px * 0.8, y + dy * length * 0.8 - py * 0.8, z, tipColor, 220);
        point(wr, x + dx * length * 0.3 - px, y + dy * length * 0.3 - py, z, rootColor, 235);
        end();
    }

    private void cape(float time, float speed) {
        boolean image = capeStyle == Capes.STYLES.length - 1;
        ResourceLocation texture = image ? capeImage : null;
        WorldRenderer wr;
        if (texture != null) {
            GlStateManager.enableTexture2D();
            GlStateManager.color(1F, 1F, 1F, 1F);
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            wr = Tessellator.getInstance().getWorldRenderer();
            wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        } else {
            wr = begin(GL11.GL_QUADS);
        }
        int frames = capeFrames;
        int frame = (int) (time * 10) % frames;
        for (int row = 0; row < 16; row++) {
            for (int col = 0; col < 10; col++) {
                for (int corner = 0; corner < 4; corner++) {
                    int cx = col + (corner == 1 || corner == 2 ? 1 : 0);
                    int cy = row + (corner >= 2 ? 1 : 0);
                    double f = cy / 16.0;
                    double wave = Math.sin(time * (3 + speed * 6) - f * 5 + cx * 0.15) * 0.06 * f;
                    double x = 0.28 - cx * 0.056;
                    double y = 1.39 - f * 0.95 + f * f * speed * 0.3;
                    double z = -0.15 - f * (0.1 + speed * 0.55) + wave;
                    if (texture != null) {
                        wr.pos(x, y, z).tex(cx / 10.0, (frame + f) / frames).endVertex();
                    } else {
                        point(wr, x, y, z, Capes.color(image ? 0 : capeStyle, cx, cy, time), 245);
                    }
                }
            }
        }
        end();
        if (texture != null) GlStateManager.disableTexture2D();
    }

    private void dragonWings(float time, float speed) {
        float flap = (float) Math.sin(time * (2F + speed * 4F));
        double[][] tips = {{1.25, 0.55}, {1.20, -0.05}, {0.85, -0.45}, {0.40, -0.55}};
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.07, 1.25, -0.19);
            GlStateManager.rotate(side * (25F + flap * (20F + speed * 10F)), 0F, 1F, 0F);
            double ex = side * 0.55;
            double ey = 0.50;
            // Skin stretched between the bones
            for (int i = 0; i < tips.length - 1; i++) {
                double mx = side * (tips[i][0] + tips[i + 1][0]) * 0.42;
                double my = (tips[i][1] + tips[i + 1][1]) * 0.42 + 0.08;
                WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
                point(wr, ex, ey, 0, 0x5A0A14, 240);
                point(wr, side * tips[i][0], tips[i][1], 0, 0xC0182B, 215);
                point(wr, mx, my, 0, 0xFF5530, 190);
                point(wr, side * tips[i + 1][0], tips[i + 1][1], 0, 0xC0182B, 215);
                end();
            }
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, 0, 0, 0, 0x3A0008, 240);
            point(wr, ex, ey, 0, 0x5A0A14, 240);
            point(wr, side * tips[3][0], tips[3][1], 0, 0xC0182B, 215);
            end();
            bone(0, 0, ex, ey, 0.05);
            for (double[] tip : tips) bone(ex, ey, side * tip[0], tip[1], 0.028);
            bone(ex, ey, ex + side * 0.05, ey + 0.20, 0.03);
            GlStateManager.popMatrix();
        }
    }

    private void bone(double x1, double y1, double x2, double y2, double width) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        double px = -(y2 - y1) / length * width;
        double py = (x2 - x1) / length * width;
        WorldRenderer wr = begin(GL11.GL_TRIANGLES);
        point(wr, x1 + px, y1 + py, -0.005, 0x1A0A0E, 255);
        point(wr, x1 - px, y1 - py, -0.005, 0x1A0A0E, 255);
        point(wr, x2, y2, -0.005, 0x6B2A30, 255);
        end();
    }

    private void cylinder(double y1, double y2, double radius, int bottom, int top) {
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 32; i++) {
            double a = i * Math.PI / 16;
            point(wr, Math.cos(a) * radius, y1, Math.sin(a) * radius, bottom, 255);
            point(wr, Math.cos(a) * radius, y2, Math.sin(a) * radius, top, 255);
        }
        end();
    }

    private void topHat(float time) {
        ring(1.87, 0.0, 0.40, 0x15151C, 255, 255);
        cylinder(1.87, 2.25, 0.24, 0x101016, 0x33333F);
        cylinder(1.89, 1.96, 0.245, NovaClient.accentColor() & 0xFFFFFF, NovaClient.accentColor() & 0xFFFFFF);
        ring(2.25, 0.0, 0.24, 0x2A2A36, 255, 255);
        gem(0, 1.925, 0.255, 0.025, 0.035, 0xFFD23F);
    }

    private void headphones(float time) {
        int color = NovaClient.accentColor() & 0xFFFFFF;
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 16; i++) {
            double a = i * Math.PI / 16;
            point(wr, Math.cos(a) * 0.29, 1.66 + Math.sin(a) * 0.27, -0.05, 0x22222C, 255);
            point(wr, Math.cos(a) * 0.29, 1.66 + Math.sin(a) * 0.27, 0.05, 0x44444F, 255);
        }
        end();
        for (int side = -1; side <= 1; side += 2) {
            gem(side * 0.29, 1.64, 0, 0.085, 0.13, color);
            // Music bars bouncing beside each ear
            for (int bar = 0; bar < 3; bar++) {
                double h = 0.04 + 0.09 * Math.abs(Math.sin(time * (4 + bar) + bar * 2 + side));
                double x = side * (0.42 + bar * 0.06);
                wr = begin(GL11.GL_QUADS);
                point(wr, x, 1.58, 0, color, 220);
                point(wr, x + side * 0.035, 1.58, 0, color, 220);
                point(wr, x + side * 0.035, 1.58 + h, 0, 0xFFFFFF, 220);
                point(wr, x, 1.58 + h, 0, 0xFFFFFF, 220);
                end();
            }
        }
    }

    private void flames(float time) {
        for (int i = 0; i < 36; i++) {
            double life = (time * 0.9 + i * 0.2718) % 1.0;
            double a = i * 2.39996 + time * 0.3;
            double r = 0.42 * (1 - life * 0.5);
            double size = 0.06 * (1 - life);
            int color = life < 0.3 ? 0xFFF08A : life < 0.65 ? 0xFF8A1E : 0xD62A12;
            gem(Math.cos(a) * r, life * 1.2, Math.sin(a) * r, size, size * 2.2, color);
        }
    }

    private void snow(float time) {
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9;
            double r = i % 2 == 0 ? 0.28 : 0.16;
            gem(Math.cos(a) * r, 2.45 + Math.sin(time + i) * 0.02, Math.sin(a) * r, 0.16, 0.09, 0xB9C4D6);
        }
        for (int i = 0; i < 24; i++) {
            double life = (time * 0.5 + i * 0.173) % 1.0;
            double a = i * 2.39996;
            double r = 0.08 + (i % 5) * 0.07;
            double sway = Math.sin(time * 2 + i) * 0.04;
            gem(Math.cos(a) * r + sway, 2.35 - life * 1.9, Math.sin(a) * r, 0.018, 0.018, 0xDDF0FF);
        }
    }

    private void pet(float time) {
        double a = time * 0.9;
        double x = Math.cos(a) * 0.75;
        double z = Math.sin(a) * 0.75;
        double y = 1.75 + Math.sin(time * 3) * 0.1;
        int color = rgb(time * 0.08F, 0.55F, 1F);
        gem(x, y, z, 0.13, 0.13, color);
        double flap = Math.sin(time * 14) * 0.08;
        for (int side = -1; side <= 1; side += 2) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, x + side * 0.11, y, z, 0xFFFFFF, 220);
            point(wr, x + side * 0.30, y + 0.10 + flap, z, color, 180);
            point(wr, x + side * 0.26, y - 0.05 + flap, z, color, 180);
            end();
        }
        for (int i = 1; i <= 6; i++) {
            double b = a - i * 0.13;
            double size = 0.04 * (1 - i / 7.0);
            gem(Math.cos(b) * 0.75, 1.75 + Math.sin(time * 3 - i * 0.3) * 0.1, Math.sin(b) * 0.75, size, size, color);
        }
    }

    private void crystals(float time) {
        for (int i = 0; i < 4; i++) {
            double a = time * 1.2 + i * Math.PI / 2;
            double y = 1.1 + Math.sin(time * 2.5 + i) * 0.18;
            gem(Math.cos(a) * 0.8, y, Math.sin(a) * 0.8, 0.07, 0.15, rgb(i / 4F + time * 0.1F, 0.7F, 1F));
        }
    }

    private void sparkles(float time) {
        for (int i = 0; i < 28; i++) {
            double life = (time * 0.45 + i * 0.137) % 1.0;
            double a = i * 2.4 + time * 0.8;
            double r = 0.45 + 0.2 * Math.sin(i * 1.7);
            double size = 0.028 * Math.sin(life * Math.PI);
            gem(Math.cos(a) * r, life * 2.1, Math.sin(a) * r, size, size * 2, rgb(i / 28F + time * 0.1F, 0.5F, 1F));
        }
    }
}
