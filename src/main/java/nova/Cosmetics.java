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
        Look look = self ? Sync.ownLook() : remote.look;
        wear(look, self ? (look.cape == Capes.CUSTOM ? Capes.customTexture() : null) : remote.capeImage,
                self ? Capes.frames() : remote.capeFrames);

        final float partial = event.partialRenderTick;
        float body = lerp(player.prevRenderYawOffset, player.renderYawOffset, partial);
        float head = lerp(player.prevRotationYawHead, player.rotationYawHead, partial);
        float pitch = lerp(player.prevRotationPitch, player.rotationPitch, partial);
        final float speed = Math.min(1F, (float) Math.hypot(player.posX - player.prevPosX, player.posZ - player.prevPosZ) * 4F);
        double sneak = player.isSneaking() ? -0.25 : 0;
        float swung = player.limbSwing - player.limbSwingAmount * (1 - partial);
        float amount = Math.min(1F, player.prevLimbSwingAmount
                + (player.limbSwingAmount - player.prevLimbSwingAmount) * partial);
        float punch = (float) Math.sin(player.getSwingProgress(partial) * Math.PI);
        armRight = (float) Math.toDegrees(Math.cos(swung * 0.6662 + Math.PI) * amount - punch * 1.4);
        armLeft = (float) Math.toDegrees(Math.cos(swung * 0.6662) * amount);
        GlStateManager.pushMatrix();
        GlStateManager.translate(event.x, event.y + sneak, event.z);
        draw(player, look.on, body, head, pitch, speed);
        GlStateManager.popMatrix();
    }

    private void wear(Look look, ResourceLocation image, int frames) {
        sizes = look.size;
        colors = look.color;
        speeds = look.speed;
        shapes = look.shape;
        capeStyle = look.cape;
        capeImage = image;
        capeFrames = frames;
    }

    /** Cosmetics around a model that stands at the current origin, for menus. */
    void preview(Look look, float body, float head, float pitch) {
        wear(look, look.cape == Capes.CUSTOM ? Capes.customTexture() : null, Capes.frames());
        armRight = armLeft = 0F;
        draw(this, look.on, body, head, pitch, 0F);
    }

    /** How each player has been moving, so wings speed up and slow down without jumping. */
    private static final class Motion {
        long last = Minecraft.getSystemTime();
        double flow;
        float speed;
    }

    private final java.util.Map<Object, Motion> motions = new java.util.WeakHashMap<Object, Motion>();
    private double[][] capeAt = new double[0][];
    private int[] capeShade = new int[0];
    private float flow;
    private float mult = 1F;
    private float armRight;
    private float armLeft;
    /** Fewer polygons, for the many small previews in the wardrobe. */
    boolean coarse;

    /** Animation time that runs faster while its owner moves. */
    private float moving() {
        return flow * mult;
    }

    private void draw(Object who, boolean[] on, float body, float head, float pitch, float target) {
        long now = Minecraft.getSystemTime();
        Motion motion = motions.get(who);
        if (motion == null) motions.put(who, motion = new Motion());
        float passed = Math.min(0.1F, (now - motion.last) / 1000F);
        motion.last = now;
        motion.speed += (target - motion.speed) * Math.min(1F, passed * 3F);
        motion.flow += passed * (1F + motion.speed * 1.4F);
        final float speed = motion.speed;
        flow = (float) motion.flow;
        time = (now % 3600000L) / 1000F;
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
        if (on[11]) part(11, 1.28, -0.17, t -> wings(moving(), speed));
        if (on[15]) part(15, 1.39, -0.15, t -> cape(t, speed));
        if (on[18]) part(18, 1.25, -0.19, t -> dragonWings(moving(), speed));
        if (on[65]) part(65, 1.25, -0.18, t -> butterfly(moving(), speed));
        if (on[70]) part(70, 1.28, -0.19, t -> phoenix(moving(), speed));
        if (on[71]) part(71, 1.28, -0.20, t -> crystalWings(moving(), speed));
        if (on[72]) part(72, 0.75, -0.15, t -> tail(moving(), speed));
        if (on[73]) part(73, 1.1, -0.19, t -> katanas(t));
        if (on[78]) part(78, 1.05, -0.2, t -> jetpack(t));
        if (on[95]) part(95, 1.28, -0.2, t -> infernoWings(moving(), speed));
        if (on[96]) part(96, 1.28, -0.2, t -> seraphWings(moving(), speed));
        if (on[97]) part(97, 1.28, -0.2, t -> voidWings(moving(), speed));
        if (on[98]) part(98, 1.25, -0.22, t -> bladeWings(moving(), speed));
        if (on[109]) part(109, 0.75, -0.15, t -> nineTails(moving()));
        if (on[112]) part(112, 1.1, -0.22, t -> cleaver(t));
        if (on[115]) part(115, 1.3, -0.35, t -> swordFan(t));
        if (on[118]) part(118, 1.2, -0.4, t -> magicSeal(t));
        if (on[119]) part(119, 1.4, 0, t -> scarf(moving(), speed));
        if (on[88]) robotArm(time);
        if (on[89]) fists(time);
        GlStateManager.popMatrix();

        // Parts that follow the head
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-head, 0F, 1F, 0F);
        GlStateManager.translate(0, NECK, 0);
        GlStateManager.rotate(pitch, 1F, 0F, 0F);
        GlStateManager.translate(0, -NECK, 0);
        if (on[9]) part(9, 2.1, 0, t -> halo(t));
        if (on[10]) part(10, 1.86, 0, t -> hat(t));
        if (on[12]) part(12, 1.86, 0, t -> crown(t));
        if (on[13]) part(13, 1.85, 0, t -> horns());
        if (on[14]) part(14, 1.86, 0, t -> ears(t));
        if (on[19]) part(19, 1.87, 0, t -> topHat(t));
        if (on[20]) part(20, 1.66, 0, t -> headphones(t));
        if (on[69]) part(69, 1.86, 0, t -> bunny(t));
        if (on[79]) part(79, 1.86, 0, t -> propeller(t));
        if (on[90]) part(90, 2.25, 0, t -> orrery(t));
        if (on[107]) part(107, 1.65, 0.3, t -> oniMask(t));
        if (on[110]) part(110, 1.75, 0, t -> headband(moving(), speed));
        if (on[111]) part(111, 1.65, 0.3, t -> kitsuneMask());
        if (on[113]) part(113, 1.66, 0.26, t -> glowingEyes(t, speed));
        if (on[116]) part(116, 1.86, 0, t -> kabuto());
        if (on[86]) part(86, 1.75, 0, t -> bandana(moving(), speed));
        if (on[87]) part(87, 1.52, 0, t -> faceMask(t));
        GlStateManager.popMatrix();

        if (on[66]) part(66, 0, 0, t -> runes(t));
        if (on[108]) part(108, 1.1, 0, t -> spiritFlames(t));
        if (on[114]) part(114, 1.1, 0, t -> skyDragon(t));
        if (on[117]) part(117, 0.4, 0, t -> spiritWolf(t));
        if (on[120]) part(120, 0, 0, t -> cursedFlames(t));
        if (on[67]) part(67, 1.2, 0, t -> swords(t));
        if (on[68]) part(68, 1.1, 0, t -> rings(t));
        if (on[16]) part(16, 1.1, 0, t -> crystals(t));
        if (on[17]) part(17, 1.0, 0, t -> sparkles(t));
        if (on[21]) part(21, 0, 0, t -> flames(t));
        if (on[22]) part(22, 2.45, 0, t -> snow(t));
        if (on[23]) part(23, 1.75, 0, t -> pet(t));
        if (on[74]) part(74, 1.4, 0, t -> notes(t));
        if (on[75]) part(75, 1.0, 0, t -> hearts(t));
        if (on[76]) part(76, 1.0, 0, t -> lightning(t));
        if (on[77]) part(77, 1.2, 0, t -> galaxy(t));
        if (on[81]) part(81, 0, 0, t -> powerAura(t));
        if (on[82]) part(82, 0, 0, t -> frostAura(t));
        if (on[83]) part(83, 0, 0, t -> shadowAura(t));
        if (on[84]) part(84, 0, 0, t -> rainbowAura(t));
        if (on[85]) part(85, 0, 0, t -> sakuraAura(t));
        if (on[138]) part(138, 1.0, 0, t -> bubbles(t));
        if (on[139]) part(139, 1.1, 0, t -> swarm(t));
        if (on[140]) part(140, 1.6, 0, t -> meteors(t));
        if (on[141]) part(141, 1.0, 0, t -> feathers(t));

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    private void powerAura(float time) {
        // Tall tongues of energy that flicker around the whole body
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14 + Math.sin(time + i) * 0.1;
            double life = (time * 1.6 + i * 0.381) % 1.0;
            double r = 0.55 - life * 0.2;
            double base = life * 1.3;
            double tall = (0.55 + 0.35 * Math.sin(time * 9 + i * 2)) * (1 - life);
            int alpha = (int) (200 * (1 - life));
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, Math.cos(a - 0.14) * r, base, Math.sin(a - 0.14) * r, 0xFFB000, alpha);
            point(wr, Math.cos(a + 0.14) * r, base, Math.sin(a + 0.14) * r, 0xFFB000, alpha);
            point(wr, Math.cos(a) * r * 0.9, base + tall, Math.sin(a) * r * 0.9, 0xFFF8B0, 0);
            end();
        }
        double pulse = (time * 1.4) % 1.0;
        ring(0.04, 0.4 + pulse * 0.6, 0.5 + pulse * 0.6, 0xFFE060, (int) (220 * (1 - pulse)), 0);
        lightningBolts(time, 2, 0xFFFFC0);
    }

    private void lightningBolts(float time, int count, int color) {
        java.util.Random random = new java.util.Random((int) (time * 12) * 17L);
        for (int bolt = 0; bolt < count; bolt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double y = 0.3 + random.nextDouble() * 1.4;
            WorldRenderer wr = begin(GL11.GL_LINE_STRIP);
            for (int i = 0; i < 5; i++) {
                point(wr, Math.cos(a) * 0.55, y, Math.sin(a) * 0.55, color, 255);
                a += 0.2;
                y += (random.nextDouble() - 0.5) * 0.4;
            }
            end();
        }
    }

    private void frostAura(float time) {
        ring(0.03, 0.55, 0.95, 0x9FE8FF, 150, 0);
        for (int i = 0; i < 10; i++) {
            double a = time * 0.7 + i * Math.PI / 5;
            double y = 0.35 + (i % 5) * 0.4 + Math.sin(time * 2 + i) * 0.12;
            double x = Math.cos(a) * 0.72;
            double z = Math.sin(a) * 0.72;
            // A six-armed snowflake that turns as it circles
            for (int arm = 0; arm < 6; arm++) {
                double turn = arm * Math.PI / 3 + time * 1.5;
                WorldRenderer wr = begin(GL11.GL_LINES);
                point(wr, x, y, z, 0xFFFFFF, 255);
                point(wr, x + Math.cos(turn) * 0.1, y + Math.sin(turn) * 0.1, z, 0x8FD8FF, 255);
                end();
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9;
            double tall = 0.14 + 0.1 * Math.abs(Math.sin(time * 1.5 + i));
            gem(Math.cos(a) * 0.65, tall * 0.8, Math.sin(a) * 0.65, 0.05, tall, 0xBFEFFF);
        }
    }

    private void shadowAura(float time) {
        for (int i = 0; i < 46; i++) {
            double life = (time * 0.55 + i * 0.173) % 1.0;
            double a = i * 2.39996 + time * 1.4;
            double r = 0.55 - life * 0.25 + Math.sin(time * 3 + i) * 0.06;
            double size = 0.11 * Math.sin(life * Math.PI);
            gem(Math.cos(a) * r, life * 2.0, Math.sin(a) * r, size, size * 1.4, i % 3 == 0 ? 0x7A1FD0 : 0x1A0826);
        }
        ring(0.03, 0.3, 0.85, 0x3A0A5A, 210, 0);
    }

    private void rainbowAura(float time) {
        for (int ribbon = 0; ribbon < 3; ribbon++) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 40; i++) {
                double f = i / 40.0;
                double a = f * 7 + time * 2.2 + ribbon * Math.PI * 2 / 3;
                double r = 0.65;
                int color = rgb((float) f + time * 0.25F + ribbon / 3F, 0.75F, 1F);
                int alpha = (int) (230 * Math.sin(f * Math.PI));
                point(wr, Math.cos(a) * r, f * 2.1, Math.sin(a) * r, color, alpha);
                point(wr, Math.cos(a) * r, f * 2.1 + 0.09, Math.sin(a) * r, color, alpha);
            }
            end();
        }
    }

    private void sakuraAura(float time) {
        for (int i = 0; i < 34; i++) {
            double life = (time * 0.3 + i * 0.0931) % 1.0;
            double a = i * 2.39996 + time * 1.1;
            double r = 0.45 + 0.35 * Math.sin(life * Math.PI);
            double x = Math.cos(a) * r;
            double y = 2.1 - life * 2.1;
            double z = Math.sin(a) * r;
            double flip = Math.sin(time * 4 + i);
            WorldRenderer wr = begin(GL11.GL_QUADS);
            point(wr, x - 0.06, y, z, 0xFFF0F5, 240);
            point(wr, x, y + 0.035 * flip, z + 0.035, 0xFF9EC4, 230);
            point(wr, x + 0.06, y, z, 0xFF7AB0, 230);
            point(wr, x, y - 0.035 * flip, z - 0.035, 0xFF9EC4, 230);
            end();
        }
    }

    /** A cloth band round the forehead with two tails that flutter behind. */
    private void bandana(float time, float speed) {
        double s = 0.27;
        double[][] corners = {{-s, s}, {s, s}, {s, -s}, {-s, -s}};
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % 4];
            WorldRenderer wr = begin(GL11.GL_QUADS);
            point(wr, a[0], 1.69, a[1], 0xB0101C, 255);
            point(wr, b[0], 1.69, b[1], 0xB0101C, 255);
            point(wr, b[0], 1.79, b[1], 0xE8283A, 255);
            point(wr, a[0], 1.79, a[1], 0xE8283A, 255);
            end();
        }
        gem(0, 1.74, -s - 0.02, 0.07, 0.06, 0xC0141F);
        gem(0, 1.74, s + 0.005, 0.035, 0.035, 0xFFFFFF);
        for (int side = -1; side <= 1; side += 2) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 10; i++) {
                double f = i / 10.0;
                double wave = Math.sin(time * 5 - f * 5 + side) * 0.07 * f;
                double x = side * (0.03 + f * 0.14) + wave * 0.5;
                double y = 1.74 - f * (0.38 - speed * 0.3) + wave;
                double z = -s - 0.03 - f * (0.18 + speed * 0.22);
                point(wr, x, y + 0.04 - f * 0.01, z, 0xE8283A, 255);
                point(wr, x, y - 0.04 + f * 0.01, z, 0x9A0C16, 255);
            }
            end();
        }
    }

    private void faceMask(float time) {
        double s = 0.272;
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, 0, 1.53, s + 0.004, 0x2A2A34, 255);
        point(wr, -s, 1.62, s, 0x181820, 255);
        point(wr, s, 1.62, s, 0x181820, 255);
        point(wr, s, 1.52, s, 0x181820, 255);
        point(wr, 0, 1.36, s + 0.004, 0x101016, 255);
        point(wr, -s, 1.52, s, 0x181820, 255);
        point(wr, -s, 1.62, s, 0x181820, 255);
        end();
        for (int side = -1; side <= 1; side += 2) {
            wr = begin(GL11.GL_QUADS);
            point(wr, side * s, 1.57, s, 0x181820, 255);
            point(wr, side * s, 1.62, s, 0x181820, 255);
            point(wr, side * s, 1.62, -s, 0x181820, 255);
            point(wr, side * s, 1.57, -s, 0x181820, 255);
            end();
        }
        int trim = NovaClient.accentColor() & 0xFFFFFF;
        gem(0, 1.50 + Math.sin(time * 2) * 0.004, s + 0.015, 0.035, 0.045, trim);
    }

    /** Moves to a shoulder and turns with that arm; -1 is the right arm. */
    private void arm(int side) {
        GlStateManager.translate(side * 0.35, 1.31, 0);
        GlStateManager.rotate(side < 0 ? armRight : armLeft, 1F, 0F, 0F);
    }

    private void block(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
        double[][] faces = {
                {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 1.0},
                {x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0.7},
                {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, 0.82},
                {x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 0.82},
                {x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 1.15},
                {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0.55}};
        for (double[] f : faces) {
            WorldRenderer wr = begin(GL11.GL_QUADS);
            for (int i = 0; i < 4; i++) point(wr, f[i * 3], f[i * 3 + 1], f[i * 3 + 2], shaded(color, f[12]), 255);
            end();
        }
    }

    /** Metal plating over the right arm with glowing joints. */
    private void robotArm(float time) {
        int glow = colors[88] == Style.DEFAULT ? 0x3FE8FF : Style.colorValue(colors[88]);
        int pulse = shaded(glow, 0.75 + 0.25 * Math.sin(time * 5));
        GlStateManager.pushMatrix();
        arm(-1);
        GlStateManager.enableCull();
        GlStateManager.disableCull();
        double s = 0.132;
        block(-s - 0.02, -0.06, -s - 0.02, s + 0.02, 0.14, s + 0.02, 0x8A90A0);
        block(-s, -0.26, -s, s, -0.06, s, 0x50566A);
        block(-0.09, -0.34, -0.09, 0.09, -0.26, 0.09, pulse);
        block(-s, -0.56, -s, s, -0.34, s, 0xB8BECC);
        block(-s - 0.008, -0.47, -s - 0.008, s + 0.008, -0.44, s + 0.008, pulse);
        block(-s, -0.64, -s, s, -0.56, s, 0x3A3F50);
        for (int finger = -1; finger <= 1; finger++) {
            block(finger * 0.08 - 0.028, -0.73, 0.05, finger * 0.08 + 0.028, -0.64, 0.11, 0x8A90A0);
        }
        GlStateManager.popMatrix();
    }

    /** Red energy burning around both hands, flaring while you punch. */
    private void fists(float time) {
        int color = colors[89] == Style.DEFAULT ? 0xFF1830 : Style.colorValue(colors[89]);
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            arm(side);
            gem(0, -0.6, 0, 0.17, 0.19, shaded(color, 0.8));
            for (int i = 0; i < 16; i++) {
                double life = (time * 1.8 + i / 16.0 + side * 0.2 + 1) % 1.0;
                double a = i * 2.39996 + time * 5;
                double r = 0.17 * (1 - life * 0.5);
                double size = 0.055 * (1 - life);
                gem(Math.cos(a) * r, -0.66 + life * 0.5, Math.sin(a) * r, size, size * 2.4,
                        life < 0.3 ? 0xFFB0A0 : color);
            }
            GlStateManager.popMatrix();
        }
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    /** Tilted rings with little planets around a star above the head. */
    private void orrery(float time) {
        double y = 2.28 + Math.sin(time * 1.5) * 0.03;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, y, 0);
        gem(0, 0, 0, 0.07, 0.09, 0xFFF2B0);
        for (int i = 0; i < 3; i++) {
            double r = 0.2 + i * 0.13;
            GlStateManager.pushMatrix();
            GlStateManager.rotate(i * 55F + time * (9F + i * 5F), 0F, 1F, 0F);
            GlStateManager.rotate(14F + i * 11F, 1F, 0F, 0F);
            int color = rgb(0.55F + i * 0.13F, 0.55F, 1F);
            ring(0, r - 0.008, r + 0.008, color, 210, 210);
            double a = time * (2.4 - i * 0.55);
            gem(Math.cos(a) * r, 0, Math.sin(a) * r, 0.035 + i * 0.008, 0.035 + i * 0.008, color);
            for (int k = 1; k < 7; k++) {
                gem(Math.cos(a - k * 0.14) * r, 0, Math.sin(a - k * 0.14) * r, 0.016 * (1 - k / 7.0),
                        0.016 * (1 - k / 7.0), 0xFFFFFF);
            }
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    /** A wing beat: a quick downstroke and a slower recovery. */
    private static float beat(float time, float rate) {
        return (float) Math.sin(time * rate + 0.6 * Math.sin(time * rate));
    }

    /** Glowing bits that drift down from both wing tips. */
    private void drift(float time, int color) {
        for (int i = 0; i < 14; i++) {
            double life = (time * 0.7 + i * 0.0713) % 1.0;
            int side = i % 2 == 0 ? 1 : -1;
            double x = side * (0.45 + (i % 5) * 0.14) + Math.sin(time * 3 + i) * 0.05;
            double size = 0.03 * (1 - life);
            gem(x, 1.5 - life * 1.1 + (i % 3) * 0.1, -0.25 - life * 0.3, size, size * 1.6, color);
        }
    }

    private void phoenix(float time, float speed) {
        float rate = 3F;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.06, 1.28, -0.19);
            GlStateManager.rotate(side * (30F + beat(time, rate) * 28F), 0F, 1F, 0F);
            GlStateManager.rotate(side * beat(time - 0.12F, rate) * 10F, 0F, 0F, 1F);
            for (int i = 0; i < 14; i++) {
                double along = i / 13.0;
                double flicker = Math.sin(time * 9 + i * 1.7) * 0.05;
                double angle = Math.toRadians(-100 + along * 135) + beat(time - (float) along * 0.3F, rate) * 0.22 * along;
                double length = 0.42 + Math.sin(along * Math.PI * 0.85) * 0.45 + along * 0.2 + flicker;
                feather(side, side * along * 0.6, Math.sin(along * Math.PI * 0.7) * 0.34, -0.004 * i, angle, length, 0.10,
                        rgb(0.14F - (float) along * 0.05F, 0.7F, 1F), rgb(0.02F + (float) flicker * 0.3F + 0.02F, 1F, 1F));
                feather(side, side * along * 0.45, Math.sin(along * Math.PI * 0.7) * 0.26, 0.006, angle, length * 0.5,
                        0.07, 0xFFF7C0, 0xFFB020);
            }
            GlStateManager.popMatrix();
        }
        drift(time, 0xFF8A1E);
    }

    private void crystalWings(float time, float speed) {
        float rate = 2F;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.1, 1.28, -0.2);
            GlStateManager.rotate(side * (20F + beat(time, rate) * 22F), 0F, 1F, 0F);
            for (int i = 0; i < 6; i++) {
                double hover = Math.sin(time * 3 - i * 0.7) * 0.05;
                double angle = Math.toRadians(62 - i * 26 + Math.sin(time * 2 - i * 0.5) * 6);
                double length = 1.05 - Math.abs(i - 1.5) * 0.13;
                double start = 0.16 + hover;
                int color = rgb(0.5F + i * 0.035F + (float) Math.sin(time + i * 0.4) * 0.05F, 0.65F, 1F);
                feather(side, side * Math.cos(angle) * start, Math.sin(angle) * start, -0.003 * i, angle, length, 0.13,
                        0xFFFFFF, color);
            }
            GlStateManager.popMatrix();
        }
        drift(time, 0x9FE8FF);
    }

    private void tail(float time, float speed) {
        double[] last = {0, 0.75, -0.14};
        for (int i = 1; i <= 12; i++) {
            double f = i / 12.0;
            double x = Math.sin(time * 2.5 - f * 3) * 0.28 * f;
            double y = 0.75 - Math.sin(f * Math.PI * 0.9) * 0.22 + f * f * 0.42;
            double z = -0.14 - f * 0.75;
            double width = 0.05 + Math.sin(f * Math.PI * 0.9) * 0.13;
            gem((x + last[0]) / 2, (y + last[1]) / 2, (z + last[2]) / 2, width * 0.8, width * 0.8,
                    i > 9 ? 0xFFFFFF : 0xFF8A2A);
            gem(x, y, z, width, width, i > 9 ? 0xFFFFFF : 0xFF7A1A);
            last = new double[]{x, y, z};
        }
    }

    private void katanas(float time) {
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 1.1, -0.19 - side * 0.015);
            GlStateManager.rotate(side * 38F, 0F, 0F, 1F);
            flat(-0.028, -0.55, 0.028, 0.30, 0x20202A, 255);
            // A glint that runs along the sheath
            double glint = -0.55 + (time * 0.8 + side * 0.25 + 1) % 1.0 * 0.8;
            flat(-0.03, glint, 0.03, glint + 0.07, 0xFF3355, 255);
            flat(-0.07, 0.30, 0.07, 0.34, 0xFFC93C, 255);
            flat(-0.022, 0.34, 0.022, 0.55, 0x8A1020, 255);
            gem(0, 0.57, 0, 0.03, 0.03, 0xFFC93C);
            GlStateManager.popMatrix();
        }
    }

    private void jetpack(float time) {
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.13, 0, -0.27);
            cylinder(0.95, 1.35, 0.09, 0x555866, 0xC8CCD8);
            gem(0, 1.37, 0, 0.09, 0.07, NovaClient.accentColor() & 0xFFFFFF);
            for (int i = 0; i < 9; i++) {
                double life = (time * 2.4 + i / 9.0 + side * 0.13 + 1) % 1.0;
                double size = 0.085 * (1 - life);
                gem(Math.sin(time * 20 + i) * 0.025, 0.92 - life * 0.6, 0, size, size * 1.8,
                        life < 0.25 ? 0xFFF4B0 : life < 0.6 ? 0xFF9A20 : 0xC03018);
            }
            GlStateManager.popMatrix();
        }
    }

    private void propeller(float time) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            double b = a + Math.PI / 6;
            int color = i % 2 == 0 ? 0xE8323C : 0x2D8CFF;
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, 0, 2.03, 0, color, 255);
            point(wr, Math.cos(a) * 0.29, 1.87, Math.sin(a) * 0.29, color, 255);
            point(wr, Math.cos(b) * 0.29, 1.87, Math.sin(b) * 0.29, color, 255);
            end();
        }
        cylinder(2.02, 2.13, 0.016, 0xCCCCCC, 0xFFFFFF);
        GlStateManager.pushMatrix();
        GlStateManager.rotate((time * 900F) % 360F, 0F, 1F, 0F);
        for (int i = 0; i < 3; i++) {
            GlStateManager.rotate(120F, 0F, 1F, 0F);
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, 0, 2.13, 0, 0xFFFFFF, 255);
            point(wr, 0.33, 2.14, 0.08, 0xFFD23F, 230);
            point(wr, 0.33, 2.12, -0.08, 0xFFD23F, 230);
            end();
        }
        GlStateManager.popMatrix();
    }

    private void notes(float time) {
        for (int i = 0; i < 8; i++) {
            double life = (time * 0.4 + i * 0.125) % 1.0;
            double a = i * 2.4 + time * 0.7;
            double x = Math.cos(a) * (0.5 + life * 0.3);
            double z = Math.sin(a) * (0.5 + life * 0.3);
            double y = 0.9 + life * 1.4;
            int color = rgb(i / 8F + time * 0.15F, 0.6F, 1F);
            double k = Math.sin(life * Math.PI);
            gem(x, y, z, 0.05 * k, 0.038 * k, color);
            WorldRenderer wr = begin(GL11.GL_LINE_STRIP);
            point(wr, x + 0.048 * k, y, z, color, 255);
            point(wr, x + 0.048 * k, y + 0.19 * k, z, color, 255);
            point(wr, x + 0.11 * k, y + 0.13 * k, z, color, 255);
            end();
        }
    }

    private void hearts(float time) {
        for (int i = 0; i < 10; i++) {
            double life = (time * 0.5 + i * 0.1) % 1.0;
            double a = i * 2.39996;
            double pulse = 1 + 0.25 * Math.sin(time * 8 + i);
            flatShape(Math.cos(a) * 0.55, 0.3 + life * 1.8, Math.sin(a) * 0.55,
                    0.09 * Math.sin(life * Math.PI) * pulse, 2, i % 2 == 0 ? 0xFF3D6E : 0xFF8FB0);
        }
    }

    private void lightning(float time) {
        int step = (int) (time * 14);
        java.util.Random random = new java.util.Random(step * 31L);
        for (int bolt = 0; bolt < 4; bolt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double y = 0.2 + random.nextDouble() * 1.7;
            WorldRenderer wr = begin(GL11.GL_LINE_STRIP);
            for (int i = 0; i < 6; i++) {
                double r = 0.5 + random.nextDouble() * 0.2;
                point(wr, Math.cos(a) * r, y, Math.sin(a) * r, i % 2 == 0 ? 0xFFFFFF : 0x6FD0FF, 255);
                a += 0.18;
                y += (random.nextDouble() - 0.5) * 0.45;
            }
            end();
        }
        ring(0.04, 0.45, 0.62 + 0.05 * Math.sin(time * 20), 0x6FD0FF, 190, 0);
    }

    private void galaxy(float time) {
        for (int i = 0; i < 70; i++) {
            double f = (i % 35) / 35.0;
            double a = f * 4.2 + (i / 35) * Math.PI + time * 1.3;
            double r = 0.45 + f * 0.65;
            double size = 0.03 * (1 - f * 0.6) * (0.7 + 0.3 * Math.sin(time * 6 + i));
            gem(Math.cos(a) * r, 1.2 + Math.sin(a) * r * 0.25, Math.sin(a) * r, size, size,
                    rgb(0.62F + (float) f * 0.3F, 0.55F, 1F));
        }
    }

    private int tinted = -1;
    private int[] sizes;
    private int[] colors;
    private int[] speeds;
    private int[] shapes;
    private int shape;
    private float time;
    private int capeStyle;
    private int capeFrames = 1;
    private ResourceLocation capeImage;

    /** Draws one cosmetic at its chosen size and colour. */
    private void part(int module, double y, double z, java.util.function.Consumer<Float> draw) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, y, z);
        float scale = sizes[module] / 100F;
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0, -y, -z);
        tinted = colors[module] == Style.DEFAULT ? -1 : Style.colorValue(colors[module]);
        mult = Style.SPEEDS[speeds[module]];
        current = this;
        shape = shapes[module];
        draw.accept(time * Style.SPEEDS[speeds[module]]);
        tinted = -1;
        shape = 0;
        GlStateManager.popMatrix();
    }

    private static Cosmetics current;

    private void bubbles(float time) {
        for (int i = 0; i < 14; i++) {
            float rise = (time * (0.22F + i % 3 * 0.06F) + i * 0.173F) % 1F;
            double a = i * 2.4 + Math.sin(time + i) * 0.4;
            double x = Math.cos(a) * 0.65;
            double z = Math.sin(a) * 0.65;
            double y = rise * 2.1;
            double r = 0.04 + (i % 4) * 0.014;
            int fade = (int) (200 * Math.sin(rise * Math.PI));
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, x, y, z, 0xBFEFFF, fade / 5);
            for (int k = 0; k <= 10; k++) {
                double b = k * Math.PI / 5;
                point(wr, x + Math.cos(b) * r * Math.sin(a), y + Math.sin(b) * r, z - Math.cos(b) * r * Math.cos(a),
                        0x8FD8FF, fade);
            }
            end();
        }
    }

    private void swarm(float time) {
        int[] colors = {0xFF8CD8, 0x8CC8FF, 0xFFD060, 0xB58CFF};
        for (int i = 0; i < 8; i++) {
            double a = time * (0.7 + i % 3 * 0.2) + i * 0.8;
            double r = 0.6 + 0.18 * Math.sin(time * 1.3 + i * 2);
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            double y = 0.4 + (i * 0.23) % 1.7 + Math.sin(time * 2 + i) * 0.1;
            double flap = Math.abs(Math.sin(time * 11 + i)) * 0.07 + 0.015;
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            for (int side = -1; side <= 1; side += 2) {
                double wx = Math.cos(a) * side * flap;
                double wz = Math.sin(a) * side * flap;
                point(wr, x, y, z, 0xFFFFFF, 240);
                point(wr, x + wx, y + 0.08, z + wz, colors[i % 4], 230);
                point(wr, x + wx, y - 0.04, z + wz, colors[i % 4], 190);
            }
            end();
        }
    }

    private void meteors(float time) {
        for (int i = 0; i < 9; i++) {
            float fall = (time * 0.55F + i * 0.31F) % 1F;
            double a = i * 2.4;
            double x = Math.cos(a) * 0.8 - fall * 0.35 + 0.18;
            double z = Math.sin(a) * 0.8;
            double y = 2.6 - fall * 2.6;
            int fade = (int) (240 * Math.sin(fall * Math.PI));
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, x - 0.035, y, z, 0xFFF0C0, fade);
            point(wr, x + 0.035, y, z, 0xFFA030, fade);
            point(wr, x + 0.09, y + 0.38, z, 0xFF3010, 0);
            point(wr, x - 0.035, y, z, 0xFFF0C0, fade);
            point(wr, x + 0.035, y, z, 0xFFA030, fade);
            point(wr, x, y - 0.05, z, 0xFFFFFF, fade);
            end();
        }
    }

    private void feathers(float time) {
        for (int i = 0; i < 12; i++) {
            float fall = (time * 0.18F + i * 0.217F) % 1F;
            double a = i * 2.4 + time * 0.35;
            double x = Math.cos(a) * 0.7 + Math.sin(time * 2 + i) * 0.1;
            double z = Math.sin(a) * 0.7;
            double y = 2.2 - fall * 2.2;
            double tilt = Math.sin(time * 2.4 + i) * 0.9;
            double dx = Math.cos(tilt) * 0.11;
            double dy = Math.sin(tilt) * 0.11;
            int fade = (int) (235 * Math.sin(fall * Math.PI));
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, x - dx, y - dy, z, 0xFFFFFF, fade);
            point(wr, x - dy * 0.3, y + dx * 0.3, z, 0xF4F4FF, fade);
            point(wr, x + dx, y + dy, z, 0xC8D8FF, fade);
            point(wr, x + dy * 0.3, y - dx * 0.3, z, 0xF4F4FF, fade);
            end();
        }
    }

    private void butterfly(float time, float speed) {
        float flap = (float) Math.sin(time * 4F);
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
        if (shape != 0) {
            flatShape(x, y, z, Math.max(width, height) * 1.2, shape, color);
            return;
        }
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

    /** A star, heart or square on two crossed planes so it shows from every side. */
    private void flatShape(double x, double y, double z, double r, int kind, int color) {
        for (int plane = 0; plane < 2; plane++) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, x, y, z, 0xFFFFFF, 245);
            int points = kind == 1 ? 10 : kind == 2 ? 20 : 4;
            for (int i = 0; i <= points; i++) {
                double a = i * Math.PI * 2 / points;
                double px;
                double py;
                if (kind == 2) {
                    px = Math.pow(Math.sin(a), 3);
                    py = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16;
                } else {
                    double radius = kind == 1 && i % 2 == 1 ? 0.45 : 1;
                    double turned = kind == 1 ? a : a + Math.PI / 4;
                    px = Math.sin(turned) * radius;
                    py = Math.cos(turned) * radius;
                }
                point(wr, x + (plane == 0 ? px * r : 0), y + py * r, z + (plane == 1 ? px * r : 0), color, 225);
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
        float rate = 2.8F;
        float flap = beat(time, rate);
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.06, 1.28, -0.17);
            GlStateManager.rotate(side * (30F + flap * (24F + speed * 14F)), 0F, 1F, 0F);
            GlStateManager.rotate(side * beat(time - 0.15F, rate) * 9F, 0F, 0F, 1F);
            // Three layers of feathers, longest at the back
            for (int layer = 0; layer < 3; layer++) {
                int count = 11 - layer * 2;
                double size = 1.0 - layer * 0.24;
                double z = -0.012 * (2 - layer);
                for (int i = 0; i < count; i++) {
                    double along = i / (double) (count - 1);
                    double rootX = side * along * 0.75 * size;
                    double rootY = Math.sin(along * Math.PI * 0.8) * 0.32 * size + along * 0.12;
                    // Outer feathers lag behind, so a ripple runs along the wing
                    double angle = Math.toRadians(-92 + along * 100) + beat(time - (float) along * 0.35F, rate) * 0.24 * along;
                    double length = (0.34 + along * 0.38) * size;
                    feather(side, rootX, rootY, z, angle, length, 0.075 * size,
                            rgb(0.72F + (float) along * 0.16F + time * 0.03F, 0.15F + layer * 0.05F, 1F),
                            rgb(0.68F + (float) along * 0.2F + time * 0.03F, 0.75F - layer * 0.2F, 1F));
                }
            }
            GlStateManager.popMatrix();
        }
        drift(time, 0xE6D8FF);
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
        wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, x + dx * length * 0.5, y + dy * length * 0.5, z - 0.004, tipColor, 70);
        point(wr, x + dx * length * 0.5 + px * 2, y + dy * length * 0.5 + py * 2, z - 0.004, tipColor, 0);
        point(wr, x + dx * length * 1.12, y + dy * length * 1.12, z - 0.004, tipColor, 0);
        point(wr, x + dx * length * 0.5 - px * 2, y + dy * length * 0.5 - py * 2, z - 0.004, tipColor, 0);
        point(wr, x, y, z - 0.004, tipColor, 0);
        point(wr, x + dx * length * 0.5 + px * 2, y + dy * length * 0.5 + py * 2, z - 0.004, tipColor, 0);
        end();
        // Edge and shaft lines, on both faces
        for (int face = -1; face <= 1; face += 2) {
            double lift = z + face * 0.0015;
            wr = begin(GL11.GL_LINE_STRIP);
            point(wr, x + dx * length * 0.3 + px, y + dy * length * 0.3 + py, lift, shaded(tipColor, 0.6), 220);
            point(wr, x + dx * length * 0.8 + px * 0.8, y + dy * length * 0.8 + py * 0.8, lift, shaded(tipColor, 0.6), 220);
            point(wr, x + dx * length, y + dy * length, lift, 0xFFFFFF, 220);
            point(wr, x + dx * length * 0.8 - px * 0.8, y + dy * length * 0.8 - py * 0.8, lift, shaded(tipColor, 0.6), 220);
            end();
            wr = begin(GL11.GL_LINES);
            point(wr, x, y, lift, 0xFFFFFF, 230);
            point(wr, x + dx * length * 0.88, y + dy * length * 0.88, lift, 0xFFFFFF, 90);
            end();
        }
    }

    private void cape(float time, float speed) {
        boolean image = capeStyle == Capes.CUSTOM;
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
        // Each corner is worked out once and shared by the squares round it
        final int across = coarse ? 14 : 20;
        final int down = across * 8 / 5;
        int points = (across + 1) * (down + 1);
        if (capeAt.length < points) {
            capeAt = new double[points][3];
            capeShade = new int[points];
        }
        float wavy = moving();
        for (int row = 0; row <= down; row++) {
            for (int col = 0; col <= across; col++) {
                int i = row * (across + 1) + col;
                double cx = col * 10.0 / across;
                double cy = row * 16.0 / down;
                double f = cy / 16.0;
                double phase = wavy * 3 - f * 5 + cx * 0.15;
                double wave = Math.sin(phase) * 0.06 * f + Math.sin(wavy * 2 + cx * 1.3) * 0.012 * f;
                capeAt[i][0] = 0.28 - cx * 0.056;
                capeAt[i][1] = 1.39 - f * 0.95 + f * f * speed * 0.3;
                capeAt[i][2] = -0.15 - f * (0.1 + speed * 0.55) + wave;
                if (texture == null) {
                    int color = Capes.color(image ? 0 : capeStyle, (float) Math.min(cx, 9.99),
                            (float) Math.min(cy, 15.99), time);
                    // Folds catch the light, and a darker hem frames the cloth
                    double shade = 0.86 + 0.18 * Math.cos(phase + cx * 0.5);
                    if (col == 0 || col == across || row == down) shade *= 0.55;
                    capeShade[i] = shaded(color, shade);
                }
            }
        }
        for (int row = 0; row < down; row++) {
            for (int col = 0; col < across; col++) {
                for (int corner = 0; corner < 4; corner++) {
                    int c = col + (corner == 1 || corner == 2 ? 1 : 0);
                    int r = row + (corner >= 2 ? 1 : 0);
                    int i = r * (across + 1) + c;
                    double[] p = capeAt[i];
                    if (texture != null) {
                        wr.pos(p[0], p[1], p[2]).tex(c / (double) across, (frame + r / (double) down) / frames)
                                .endVertex();
                    } else {
                        point(wr, p[0], p[1], p[2], capeShade[i], 250);
                    }
                }
            }
        }
        end();
        if (texture != null) GlStateManager.disableTexture2D();
    }

    private static int shaded(int color, double light) {
        int r = (int) Math.min(255, (color >> 16 & 255) * light);
        int g = (int) Math.min(255, (color >> 8 & 255) * light);
        return r << 16 | g << 8 | (int) Math.min(255, (color & 255) * light);
    }

    /** Moves to the root of one wing and beats it. */
    private void wingRoot(int side, float time, float rate, float speed, float open) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(side * 0.07, 1.28, -0.2);
        GlStateManager.rotate(side * (open + beat(time, rate) * (22F + speed * 14F)), 0F, 1F, 0F);
        GlStateManager.rotate(side * beat(time - 0.15F, rate) * 9F, 0F, 0F, 1F);
    }

    private void infernoWings(float time, float speed) {
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        for (int side = -1; side <= 1; side += 2) {
            wingRoot(side, time, 2.6F, speed, 26F);
            for (int i = 0; i < 17; i++) {
                double along = i / 16.0;
                double rootX = side * along * 0.75;
                double rootY = Math.sin(along * Math.PI * 0.75) * 0.4;
                double angle = Math.toRadians(-95 + along * 140) + beat(time - (float) along * 0.3F, 2.6F) * 0.2 * along;
                double length = 0.35 + Math.sin(along * Math.PI * 0.85) * 0.4 + along * 0.22;
                // Each tongue of flame: three nested layers that flicker
                for (int layer = 0; layer < 3; layer++) {
                    double flick = 1 + 0.18 * Math.sin(this.time * (9 + layer * 3) + i * 1.9);
                    double l = length * (1 - layer * 0.27) * flick;
                    double bend = Math.sin(this.time * 7 + i + layer) * 0.14;
                    double width = 0.09 - layer * 0.022;
                    double dx = side * Math.cos(angle);
                    double dy = Math.sin(angle);
                    int color = layer == 0 ? 0xC81800 : layer == 1 ? 0xFF6A00 : 0xFFE27A;
                    WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
                    point(wr, rootX, rootY, -0.002 * layer, color, 190);
                    point(wr, rootX + dx * l * 0.35 - dy * width, rootY + dy * l * 0.35 + dx * width, 0, color, 150);
                    point(wr, rootX + dx * l - dy * bend * side, rootY + dy * l + dx * bend * side, 0, color, 0);
                    point(wr, rootX + dx * l * 0.35 + dy * width, rootY + dy * l * 0.35 - dx * width, 0, color, 150);
                    end();
                }
            }
            bone(0, 0, side * 0.4, 0.36, 0.035);
            GlStateManager.popMatrix();
        }
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        drift(time, 0xFF7A10);
    }

    private void seraphWings(float time, float speed) {
        // Three pairs: raised, level and lowered
        double[] tilt = {38, 0, -36};
        double[] scale = {0.85, 1.05, 0.72};
        for (int side = -1; side <= 1; side += 2) {
            for (int pair = 0; pair < 3; pair++) {
                float lag = time - pair * 0.22F;
                wingRoot(side, lag, 2.2F, speed, 24F + pair * 5F);
                GlStateManager.rotate((float) (side * tilt[pair]), 0F, 0F, 1F);
                for (int layer = 0; layer < 2; layer++) {
                    int count = 12 - layer * 4;
                    double size = scale[pair] * (1 - layer * 0.35);
                    for (int i = 0; i < count; i++) {
                        double along = i / (double) (count - 1);
                        double angle = Math.toRadians(-85 + along * 88) + beat(lag - (float) along * 0.35F, 2.2F) * 0.18 * along;
                        feather(side, side * along * 0.72 * size, Math.sin(along * Math.PI * 0.8) * 0.2 * size,
                                layer * 0.008 - pair * 0.003, angle, (0.24 + along * 0.4) * size, 0.08 * size,
                                0xFFFFFF, layer == 0 ? 0xFFD76A : 0xFFF3CC);
                    }
                }
                GlStateManager.popMatrix();
            }
        }
        drift(time, 0xFFE9A0);
    }

    private void voidWings(float time, float speed) {
        for (int side = -1; side <= 1; side += 2) {
            wingRoot(side, time, 1.9F, speed, 30F);
            for (int layer = 0; layer < 2; layer++) {
                int count = 13 - layer * 4;
                double size = 1.15 - layer * 0.38;
                for (int i = 0; i < count; i++) {
                    double along = i / (double) (count - 1);
                    double ragged = 1 + 0.22 * Math.sin(i * 2.7);
                    double angle = Math.toRadians(-102 + along * 118) + beat(time - (float) along * 0.4F, 1.9F) * 0.22 * along;
                    feather(side, side * along * 0.82 * size, Math.sin(along * Math.PI * 0.85) * 0.44 * size,
                            layer * 0.01, angle, (0.34 + along * 0.5) * size * ragged, 0.07 * size, 0x0B0612,
                            along > 0.5 ? 0x8A2BE2 : 0x4B1380);
                }
            }
            bone(0, 0, side * 0.5, 0.48, 0.04);
            gem(side * 0.5, 0.5, 0, 0.04, 0.08, 0xC070FF);
            GlStateManager.popMatrix();
        }
        drift(time, 0x9A4DFF);
    }

    private void bladeWings(float time, float speed) {
        for (int side = -1; side <= 1; side += 2) {
            wingRoot(side, time, 1.6F, speed, 14F);
            for (int i = 0; i < 5; i++) {
                double bob = Math.sin(this.time * 2.4 - i * 0.8) * 0.04;
                double angle = Math.toRadians(52 - i * 27);
                double dx = side * Math.cos(angle);
                double dy = Math.sin(angle);
                double near = 0.2 + bob;
                double far = 0.95 - i * 0.07 + bob;
                double w = 0.055;
                int color = rgb(0.52F + i * 0.025F + (float) Math.sin(this.time) * 0.04F, 0.8F, 1F);
                WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
                point(wr, dx * (near + far) / 2, dy * (near + far) / 2, 0.004, 0xFFFFFF, 245);
                point(wr, dx * near, dy * near, 0, color, 220);
                point(wr, dx * (near + 0.16) - dy * w, dy * (near + 0.16) + dx * w, 0, color, 200);
                point(wr, dx * far, dy * far, 0, 0xFFFFFF, 240);
                point(wr, dx * (near + 0.16) + dy * w, dy * (near + 0.16) - dx * w, 0, color, 200);
                point(wr, dx * near, dy * near, 0, color, 220);
                end();
                wr = begin(GL11.GL_TRIANGLE_FAN);
                point(wr, dx * (near + far) / 2, dy * (near + far) / 2, -0.004, color, 90);
                for (int k = 0; k <= 16; k++) {
                    double a = k * Math.PI / 8;
                    double along = Math.cos(a) * (far - near) * 0.62;
                    double out = Math.sin(a) * w * 2.4;
                    point(wr, dx * ((near + far) / 2 + along) - dy * out, dy * ((near + far) / 2 + along) + dx * out,
                            -0.004, color, 0);
                }
                end();
                gem(dx * (near - 0.07), dy * (near - 0.07), 0, 0.025, 0.035, color);
            }
            GlStateManager.popMatrix();
        }
    }

    private void oniMask(float time) {
        double z = 0.285;
        double[][] outline = {{-0.19, 1.8}, {0, 1.84}, {0.19, 1.8}, {0.21, 1.62}, {0.12, 1.47}, {0, 1.43},
                {-0.12, 1.47}, {-0.21, 1.62}, {-0.19, 1.8}};
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, 0, 1.65, z + 0.03, 0xE8202C, 255);
        for (double[] p : outline) point(wr, p[0], p[1], z, 0x7A0810, 255);
        end();
        int eyes = shaded(0xFFD020, 0.8 + 0.2 * Math.sin(time * 5));
        for (int side = -1; side <= 1; side += 2) {
            wr = begin(GL11.GL_TRIANGLES);
            // Brow, eye, tusk and horn
            point(wr, side * 0.03, 1.69, z + 0.04, 0x14060A, 255);
            point(wr, side * 0.18, 1.76, z + 0.04, 0x14060A, 255);
            point(wr, side * 0.17, 1.72, z + 0.04, 0x14060A, 255);
            point(wr, side * 0.05, 1.675, z + 0.045, eyes, 255);
            point(wr, side * 0.15, 1.715, z + 0.045, eyes, 255);
            point(wr, side * 0.12, 1.66, z + 0.045, eyes, 255);
            point(wr, side * 0.05, 1.54, z + 0.045, 0xFFFFFF, 255);
            point(wr, side * 0.09, 1.54, z + 0.045, 0xFFFFFF, 255);
            point(wr, side * 0.08, 1.61, z + 0.045, 0xFFF4D0, 255);
            point(wr, side * 0.08, 1.79, z, 0xFFF4D0, 255);
            point(wr, side * 0.17, 1.78, z, 0xE0C890, 255);
            point(wr, side * 0.22, 2.0, z - 0.05, 0xFFFFFF, 255);
            end();
        }
        flat3(-0.07, 1.525, 0.07, 1.545, z + 0.04, 0x14060A);
    }

    private void flat3(double x1, double y1, double x2, double y2, double z, int color) {
        WorldRenderer wr = begin(GL11.GL_QUADS);
        point(wr, x1, y1, z, color, 255);
        point(wr, x2, y1, z, color, 255);
        point(wr, x2, y2, z, color, 255);
        point(wr, x1, y2, z, color, 255);
        end();
    }

    private void spiritFlames(float time) {
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        for (int i = 0; i < 4; i++) {
            double a = time * 1.5 + i * Math.PI / 2;
            double x = Math.cos(a) * 0.75;
            double z = Math.sin(a) * 0.75;
            double y = 1.15 + Math.sin(time * 2 + i * 1.6) * 0.18;
            gem(x, y, z, 0.07, 0.09, 0x9FE8FF);
            // Trail licking upwards and behind
            for (int k = 1; k < 9; k++) {
                double back = a - k * 0.09;
                double size = 0.065 * (1 - k / 9.0);
                gem(Math.cos(back) * 0.75 + Math.sin(time * 12 + k) * 0.015, y + k * 0.028,
                        Math.sin(back) * 0.75, size, size * 1.5, k < 4 ? 0x3FA8FF : 0x2040C0);
            }
        }
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    private void nineTails(float time) {
        for (int k = -4; k <= 4; k++) {
            for (int i = 1; i <= 11; i++) {
                double f = i / 11.0;
                double spread = k * 0.24;
                double sway = Math.sin(time * 2.2 - f * 3 + k * 0.8) * 0.14 * f;
                double x = Math.sin(spread) * f * 1.05 + sway;
                double y = 0.75 + Math.cos(spread) * f * f * 1.05 - Math.sin(f * Math.PI) * 0.12;
                double z = -0.15 - Math.sin(f * Math.PI * 0.6) * 0.62 - Math.abs(k) * 0.008;
                double width = 0.035 + Math.sin(f * Math.PI * 0.92) * 0.085;
                gem(x, y, z, width, width, i > 8 ? 0xFFF6E8 : i > 5 ? 0xFFB040 : 0xF06818);
            }
        }
    }

    private void cleaver(float time) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 1.12, -0.23);
        GlStateManager.rotate(40F, 0F, 0F, 1F);
        flat(-0.14, -0.72, 0.14, 0.42, 0x8A93A8, 255);
        flat(-0.14, -0.72, -0.09, 0.42, 0xE8F0FF, 255);
        flat(0.02, -0.66, 0.05, 0.36, 0x50586C, 255);
        WorldRenderer wr = begin(GL11.GL_TRIANGLES);
        point(wr, -0.14, -0.72, 0, 0xE8F0FF, 255);
        point(wr, 0.14, -0.72, 0, 0x8A93A8, 255);
        point(wr, -0.14, -0.92, 0, 0xFFFFFF, 255);
        end();
        double glint = -0.7 + (time * 0.5) % 1.0 * 1.0;
        flat(-0.14, glint, 0.14, glint + 0.05, 0xFFFFFF, 130);
        flat(-0.18, 0.42, 0.18, 0.47, 0x2A2A34, 255);
        for (int i = 0; i < 7; i++) {
            flat(-0.035, 0.47 + i * 0.045, 0.035, 0.515 + i * 0.045, i % 2 == 0 ? 0xE8E0D0 : 0x8A1020, 255);
        }
        GlStateManager.popMatrix();
    }

    private void swordFan(float time) {
        for (int i = -3; i <= 3; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 1.15, -0.36 - Math.abs(i) * 0.012);
            GlStateManager.rotate(i * 27F + (float) Math.sin(time * 1.5 + i) * 3F, 0F, 0F, 1F);
            GlStateManager.translate(0, 0.62 + Math.sin(time * 2.5 + i * 0.9) * 0.04, 0);
            flat(-0.035, -0.08, 0.035, 0.5, 0x8FD8FF, 220);
            flat(-0.01, -0.08, 0.01, 0.5, 0xFFFFFF, 255);
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, -0.035, 0.5, 0, 0x8FD8FF, 220);
            point(wr, 0.035, 0.5, 0, 0x8FD8FF, 220);
            point(wr, 0, 0.64, 0, 0xFFFFFF, 255);
            end();
            flat(-0.1, -0.12, 0.1, -0.08, 0xFFC93C, 255);
            flat(-0.02, -0.28, 0.02, -0.12, 0x3A2A60, 255);
            GlStateManager.popMatrix();
        }
    }

    private void magicSeal(float time) {
        double z = -0.42;
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        int color = rgb(0.76F + (float) Math.sin(time) * 0.05F, 0.65F, 1F);
        double[][] rings = {{0.95, 0.9}, {0.72, 0.7}, {0.3, 0.27}};
        for (double[] r : rings) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 48; i++) {
                double a = i * Math.PI / 24;
                point(wr, Math.cos(a) * r[0], 1.2 + Math.sin(a) * r[0], z, color, 210);
                point(wr, Math.cos(a) * r[1], 1.2 + Math.sin(a) * r[1], z, color, 210);
            }
            end();
        }
        for (int star = 0; star < 2; star++) {
            WorldRenderer wr = begin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 3; i++) {
                double a = time * (0.6 - star * 1.2) + star * Math.PI / 3 + i * Math.PI * 2 / 3;
                point(wr, Math.cos(a) * 0.7, 1.2 + Math.sin(a) * 0.7, z, 0xFFFFFF, 220);
            }
            end();
        }
        for (int i = 0; i < 12; i++) {
            double a = -time * 0.4 + i * Math.PI / 6;
            gem(Math.cos(a) * 0.82, 1.2 + Math.sin(a) * 0.82, z, 0.028, 0.05, i % 3 == 0 ? 0xFFFFFF : color);
        }
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    private void scarf(float time, float speed) {
        double s = 0.27;
        double[][] corners = {{-s, s}, {s, s}, {s, -s}, {-s, -s}};
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % 4];
            WorldRenderer wr = begin(GL11.GL_QUADS);
            point(wr, a[0], 1.34, a[1], 0x9A0C18, 255);
            point(wr, b[0], 1.34, b[1], 0x9A0C18, 255);
            point(wr, b[0], 1.47, b[1], 0xE82838, 255);
            point(wr, a[0], 1.47, a[1], 0xE82838, 255);
            end();
        }
        for (int side = -1; side <= 1; side += 2) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 16; i++) {
                double f = i / 16.0;
                double wave = Math.sin(time * 4.5 - f * 6 + side) * 0.1 * f;
                double x = side * (0.12 + f * 0.1) + wave * 0.6;
                double y = 1.42 - f * (0.6 - speed * 0.5) + wave;
                double z = -0.28 - f * 0.85;
                int color = shaded(0xD81C2C, 0.8 + 0.25 * Math.cos(time * 4.5 - f * 6 + side));
                point(wr, x - 0.07, y, z, color, 255);
                point(wr, x + 0.07, y - 0.02, z, color, 255);
            }
            end();
        }
    }

    private void headband(float time, float speed) {
        double s = 0.27;
        double[][] corners = {{-s, s}, {s, s}, {s, -s}, {-s, -s}};
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % 4];
            WorldRenderer wr = begin(GL11.GL_QUADS);
            point(wr, a[0], 1.71, a[1], 0x161C38, 255);
            point(wr, b[0], 1.71, b[1], 0x161C38, 255);
            point(wr, b[0], 1.82, b[1], 0x2C3870, 255);
            point(wr, a[0], 1.82, a[1], 0x2C3870, 255);
            end();
        }
        flat3(-0.16, 1.715, 0.16, 1.815, s + 0.006, 0xC8CEDC);
        flat3(-0.15, 1.79, 0.15, 1.805, s + 0.008, 0xFFFFFF);
        gem(0, 1.762, s + 0.012, 0.028, 0.035, 0x50586C);
        for (int side = -1; side <= 1; side += 2) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 10; i++) {
                double f = i / 10.0;
                double wave = Math.sin(time * 5 - f * 5 + side) * 0.07 * f;
                double x = side * (0.03 + f * 0.13) + wave * 0.5;
                double y = 1.77 - f * (0.4 - speed * 0.3) + wave;
                double z = -s - 0.01 - f * 0.4;
                point(wr, x - 0.035, y, z, 0x222C58, 255);
                point(wr, x + 0.035, y, z, 0x2C3870, 255);
            }
            end();
        }
    }

    private void kitsuneMask() {
        double z = 0.285;
        double[][] outline = {{-0.2, 1.79}, {0, 1.82}, {0.2, 1.79}, {0.18, 1.62}, {0.07, 1.49}, {0, 1.43},
                {-0.07, 1.49}, {-0.18, 1.62}, {-0.2, 1.79}};
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, 0, 1.64, z + 0.035, 0xFFFFFF, 255);
        for (double[] p : outline) point(wr, p[0], p[1], z, 0xD8D8E0, 255);
        end();
        for (int side = -1; side <= 1; side += 2) {
            wr = begin(GL11.GL_TRIANGLES);
            // Ear, red inside, eye slit and cheek stripes
            point(wr, side * 0.07, 1.79, z, 0xFFFFFF, 255);
            point(wr, side * 0.2, 1.77, z, 0xE0E0E8, 255);
            point(wr, side * 0.22, 2.02, z - 0.04, 0xFFFFFF, 255);
            point(wr, side * 0.11, 1.81, z + 0.01, 0xD01828, 255);
            point(wr, side * 0.18, 1.8, z + 0.01, 0xD01828, 255);
            point(wr, side * 0.2, 1.95, z - 0.02, 0xD01828, 255);
            point(wr, side * 0.04, 1.65, z + 0.045, 0x14060A, 255);
            point(wr, side * 0.14, 1.69, z + 0.045, 0x14060A, 255);
            point(wr, side * 0.11, 1.65, z + 0.045, 0x14060A, 255);
            point(wr, side * 0.19, 1.61, z + 0.04, 0xD01828, 255);
            point(wr, side * 0.09, 1.59, z + 0.045, 0xD01828, 255);
            point(wr, side * 0.18, 1.575, z + 0.04, 0xD01828, 255);
            end();
        }
        gem(0, 1.755, z + 0.04, 0.022, 0.04, 0xD01828);
        gem(0, 1.48, z + 0.03, 0.022, 0.018, 0x14060A);
    }

    private void glowingEyes(float time, float speed) {
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        int color = shaded(0x30D0FF, 0.85 + 0.15 * Math.sin(time * 5));
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.125;
            flat3(x - 0.062, 1.632, x + 0.062, 1.692, 0.262, color);
            flat3(x - 0.028, 1.648, x + 0.028, 1.676, 0.264, 0xFFFFFF);
            // A trail of light off the outer corner
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 10; i++) {
                double f = i / 10.0;
                double px = x + side * f * (0.24 + speed * 0.2);
                double py = 1.665 + Math.sin(time * 7 - f * 5) * 0.025 * f + f * 0.07;
                double half = 0.025 * (1 - f);
                point(wr, px, py - half, 0.27 - f * 0.08, color, (int) (220 * (1 - f)));
                point(wr, px, py + half, 0.27 - f * 0.08, color, (int) (220 * (1 - f)));
            }
            end();
        }
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    private void kabuto() {
        double y = 1.87;
        double[][] layers = {{0.34, 0}, {0.32, 0.08}, {0.24, 0.17}, {0.12, 0.22}, {0.0, 0.24}};
        for (int l = 0; l + 1 < layers.length; l++) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 20; i++) {
                double a = i * Math.PI / 10;
                int color = i % 2 == 0 ? 0x30303C : 0x1C1C24;
                point(wr, Math.cos(a) * layers[l][0], y + layers[l][1], Math.sin(a) * layers[l][0], color, 255);
                point(wr, Math.cos(a) * layers[l + 1][0], y + layers[l + 1][1], Math.sin(a) * layers[l + 1][0], color, 255);
            }
            end();
        }
        ring(y, 0.33, 0.37, 0xC8981C, 255, 255);
        // Neck guard round the back and sides
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 14; i++) {
            double a = Math.PI + i * Math.PI / 14;
            point(wr, Math.cos(a) * 0.34, y, Math.sin(a) * 0.34, 0x8A1420, 255);
            point(wr, Math.cos(a) * 0.46, y - 0.28, Math.sin(a) * 0.46, 0x5A0A14, 255);
        }
        end();
        for (int side = -1; side <= 1; side += 2) {
            wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 10; i++) {
                double f = i / 10.0;
                double px = side * (0.04 + Math.sin(f * 1.7) * 0.34);
                double py = y + 0.06 + f * f * 0.42;
                double w = 0.045 * (1 - f);
                point(wr, px, py, 0.345, 0xFFD860, 255);
                point(wr, px - side * w, py + w, 0.345, 0xC8981C, 255);
            }
            end();
        }
        gem(0, y + 0.08, 0.35, 0.045, 0.055, 0xE02030);
    }

    private void skyDragon(float time) {
        for (int i = 30; i >= 0; i--) {
            double a = time * 1.4 - i * 0.17;
            double r = 0.82;
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            double y = 1.15 + Math.sin(a * 0.75) * 0.65;
            double size = i == 0 ? 0.13 : 0.095 * (1 - i / 38.0);
            gem(x, y, z, size, size, i % 2 == 0 ? 0x20C890 : 0x108868);
            if (i % 2 == 1) gem(x, y + size * 1.25, z, size * 0.3, size * 0.7, 0xFFC840);
            if (i == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    double ox = Math.cos(a) * side * 0.07;
                    double oz = Math.sin(a) * side * 0.07;
                    gem(x + ox, y + 0.17, z + oz, 0.018, 0.09, 0xFFE27A);
                    gem(x + ox * 1.6, y + 0.04, z + oz * 1.6, 0.025, 0.025, 0xFF3040);
                    // Whiskers trailing back
                    for (int k = 1; k < 7; k++) {
                        double back = a - k * 0.07;
                        gem(Math.cos(back) * (r + side * (0.08 + k * 0.025)), y - k * 0.012 + Math.sin(time * 8 + k) * 0.01,
                                Math.sin(back) * (r + side * (0.08 + k * 0.025)), 0.012, 0.012, 0xFFF0C0);
                    }
                }
            }
        }
    }

    private void spiritWolf(float time) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(-time * 55F % 360F, 0F, 1F, 0F);
        GlStateManager.translate(0.95, Math.abs(Math.sin(time * 7)) * 0.07, 0);
        // The wolf runs along +z
        block(-0.11, 0.24, -0.24, 0.11, 0.46, 0.2, 0xDCEBFF);
        block(-0.1, 0.36, 0.18, 0.1, 0.58, 0.4, 0xF2F8FF);
        block(-0.05, 0.37, 0.4, 0.05, 0.46, 0.52, 0xC0D4F0);
        gem(0, 0.445, 0.53, 0.022, 0.022, 0x203050);
        for (int side = -1; side <= 1; side += 2) {
            block(side * 0.08 - 0.03, 0.58, 0.22, side * 0.08 + 0.03, 0.68, 0.27, 0x9AB8E8);
            gem(side * 0.055, 0.51, 0.405, 0.02, 0.02, 0x30C0FF);
            double step = Math.sin(time * 14 + side) * 0.09;
            block(side * 0.08 - 0.035, 0.02, 0.1 + step, side * 0.08 + 0.035, 0.24, 0.17 + step, 0xC0D4F0);
            block(side * 0.08 - 0.035, 0.02, -0.21 - step, side * 0.08 + 0.035, 0.24, -0.14 - step, 0xC0D4F0);
        }
        for (int i = 0; i < 6; i++) {
            gem(Math.sin(time * 6 - i * 0.6) * 0.03, 0.42 + i * 0.035, -0.26 - i * 0.06, 0.07 - i * 0.008,
                    0.07 - i * 0.008, i > 3 ? 0x60D0FF : 0xE0F0FF);
        }
        GlStateManager.popMatrix();
    }

    private void cursedFlames(float time) {
        for (int i = 0; i < 30; i++) {
            double a = i * Math.PI / 15 + Math.sin(time * 0.7 + i) * 0.15;
            double life = (time * 1.1 + i * 0.381) % 1.0;
            double r = 0.6 - life * 0.25;
            double base = life * 1.4;
            double tall = (0.4 + 0.3 * Math.sin(time * 7 + i * 2)) * (1 - life);
            int alpha = (int) (210 * (1 - life));
            WorldRenderer wr = begin(GL11.GL_TRIANGLES);
            point(wr, Math.cos(a - 0.13) * r, base, Math.sin(a - 0.13) * r, 0x14001C, alpha);
            point(wr, Math.cos(a + 0.13) * r, base, Math.sin(a + 0.13) * r, 0x3A0860, alpha);
            point(wr, Math.cos(a + 0.2) * r * 0.85, base + tall, Math.sin(a + 0.2) * r * 0.85, 0xB020E0, 0);
            end();
        }
        ring(0.03, 0.2, 0.75, 0x2A0040, 220, 0);
        lightningBolts(time, 2, 0xE04060);
    }

    private void dragonWings(float time, float speed) {
        float rate = 2.4F;
        float flap = beat(time, rate);
        double[][] tips = {{1.25, 0.55}, {1.20, -0.05}, {0.85, -0.45}, {0.40, -0.55}};
        for (int i = 0; i < tips.length; i++) tips[i][1] += beat(time - 0.18F - i * 0.04F, rate) * 0.16;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.07, 1.25, -0.19);
            GlStateManager.rotate(side * (28F + flap * (30F + speed * 10F)), 0F, 1F, 0F);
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
