package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.StringUtils;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Counts quest progress, draws the hit and kill effects (only you see them) and holds the chat key. */
public class Rewards {
    static final int RIPPLE = 91;
    static final int LIGHTNING = 92;
    static final int SOUL = 93;
    static final int CONFETTI = 94;

    final KeyBinding chatKey = new KeyBinding("SEclient friend chat", Keyboard.KEY_Y, "SEclient");
    private final Minecraft mc = Minecraft.getMinecraft();

    private static final class Effect {
        final int kind;
        final double x, y, z;
        final long born = Minecraft.getSystemTime();

        Effect(int kind, double x, double y, double z) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private final List<Effect> effects = new ArrayList<Effect>();
    /** Things hit in the last few seconds, to notice when one of them dies. */
    private final Map<Entity, Long> targets = new HashMap<Entity, Long>();
    private int ticks;
    private long lastWin;
    private String lastKill = "";
    private long lastKillAt;

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (chatKey.isPressed()) mc.displayGuiScreen(new GuiChat("/se "));
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (mc.thePlayer == null || !event.entityPlayer.getUniqueID().equals(mc.thePlayer.getUniqueID())) return;
        Entity target = event.target;
        if (!(target instanceof EntityLivingBase)) return;
        targets.put(target, Minecraft.getSystemTime());
        if (NovaClient.enabled[RIPPLE]) {
            effects.add(new Effect(RIPPLE, target.posX, target.posY + target.height * 0.65, target.posZ));
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) {
            if (mc.theWorld == null) {
                targets.clear();
                effects.clear();
            }
            return;
        }
        if (++ticks % 1200 == 0) Shop.count(Shop.MINUTES);
        if (ticks % 10 == 0) checkTitle();
        long now = Minecraft.getSystemTime();
        for (Iterator<Map.Entry<Entity, Long>> it = targets.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Entity, Long> entry = it.next();
            EntityLivingBase target = (EntityLivingBase) entry.getKey();
            if (target.getHealth() <= 0 || target.deathTime > 0) {
                for (int kind = LIGHTNING; kind <= CONFETTI; kind++) {
                    if (NovaClient.enabled[kind]) effects.add(new Effect(kind, target.posX, target.posY, target.posZ));
                }
                it.remove();
            } else if (now - entry.getValue() > 4000) {
                it.remove();
            }
        }
    }

    /** BedWars servers announce a win with a big title. */
    private void checkTitle() {
        try {
            String title = ReflectionHelper.getPrivateValue(GuiIngame.class, mc.ingameGUI, "field_175201_x",
                    "displayedTitle");
            if (title != null && StringUtils.stripControlCodes(title).toUpperCase().contains("VICTORY")) win();
        } catch (RuntimeException ignored) {
            // Field not found: the chat check below still works
        }
    }

    private void win() {
        long now = Minecraft.getSystemTime();
        // The title stays up for a while, so count one win a minute at most
        if (lastWin != 0 && now - lastWin < 60000) return;
        lastWin = now;
        Shop.count(Shop.WINS);
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (mc.thePlayer == null || event.type == 2) return;
        String text = StringUtils.stripControlCodes(event.message.getUnformattedText()).trim();
        // Lines with a colon are players talking, not the server announcing
        if (text.contains(":") || text.startsWith("[SE")) return;
        if (text.equalsIgnoreCase("VICTORY!") || text.equalsIgnoreCase("You won!")) win();
        String name = mc.thePlayer.getName();
        if (!text.matches(".*\\bby " + name + "\\b.*") || text.startsWith(name)) return;
        long now = Minecraft.getSystemTime();
        if (text.equals(lastKill) && now - lastKillAt < 3000) return;
        lastKill = text;
        lastKillAt = now;
        Shop.count(Shop.KILLS);
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent event) {
        Entity view = mc.getRenderViewEntity();
        if (view == null || effects.isEmpty()) return;
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.depthMask(false);
        GL11.glLineWidth(2.5F);
        long now = Minecraft.getSystemTime();
        for (Iterator<Effect> it = effects.iterator(); it.hasNext(); ) {
            Effect e = it.next();
            float life = (now - e.born) / (e.kind == RIPPLE ? 450F : 1400F);
            if (life >= 1F) {
                it.remove();
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(e.x - px, e.y - py, e.z - pz);
            if (e.kind == RIPPLE) ripple(life, Style.rgb(RIPPLE, 0x8FD8FF));
            else if (e.kind == LIGHTNING) lightning(life, Style.rgb(LIGHTNING, 0x9FD0FF), e.born);
            else if (e.kind == SOUL) soul(life, Style.rgb(SOUL, 0x7FFFE0));
            else confetti(life);
            GlStateManager.popMatrix();
        }
        GL11.glLineWidth(1F);
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static void point(WorldRenderer wr, double x, double y, double z, int color, float alpha) {
        wr.pos(x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255,
                (int) (255 * Math.max(0F, Math.min(1F, alpha)))).endVertex();
    }

    private static WorldRenderer begin(int mode) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        return wr;
    }

    /** Hexagons of bent space spreading from the point of impact, facing the camera. */
    private void ripple(float life, int color) {
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
        for (int ring = 0; ring < 3; ring++) {
            float t = life - ring * 0.16F;
            if (t <= 0) continue;
            double r = 0.1 + t * 0.9;
            WorldRenderer wr = begin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + ring * 0.5 + t;
                point(wr, Math.cos(a) * r, Math.sin(a) * r, 0, ring == 1 ? 0xFFFFFF : color, 1 - t);
            }
            Tessellator.getInstance().draw();
            wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, 0, 0, 0, color, 0);
            for (int i = 0; i <= 6; i++) {
                double a = i * Math.PI / 3 + ring * 0.5 + t;
                point(wr, Math.cos(a) * r, Math.sin(a) * r, 0, color, (1 - t) * 0.3F);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void lightning(float life, int color, long seed) {
        java.util.Random random = new java.util.Random(seed + (long) (life * 14));
        for (int bolt = 0; bolt < 3; bolt++) {
            WorldRenderer wr = begin(GL11.GL_LINE_STRIP);
            double x = 0;
            double z = 0;
            for (int i = 0; i <= 14; i++) {
                point(wr, x, 7 - i * 0.5, z, bolt == 0 ? 0xFFFFFF : color, 1 - life);
                x += (random.nextDouble() - 0.5) * 0.45;
                z += (random.nextDouble() - 0.5) * 0.45;
                if (i == 13) x = z = 0;
            }
            Tessellator.getInstance().draw();
        }
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 32; i++) {
            double a = i * Math.PI / 16;
            point(wr, Math.cos(a) * life * 2, 0.05, Math.sin(a) * life * 2, color, 1 - life);
            point(wr, Math.cos(a) * life, 0.05, Math.sin(a) * life, color, 0);
        }
        Tessellator.getInstance().draw();
    }

    private void soul(float life, int color) {
        for (int strand = 0; strand < 3; strand++) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 20; i++) {
                double f = i / 20.0;
                double y = life * 3 - f * 1.2;
                double a = y * 3 + strand * Math.PI * 2 / 3;
                double r = 0.45 * (1 - life * 0.5);
                float alpha = (float) ((1 - f) * (1 - life));
                point(wr, Math.cos(a) * r, Math.max(0, y), Math.sin(a) * r, color, alpha);
                point(wr, Math.cos(a) * r, Math.max(0, y) + 0.12, Math.sin(a) * r, 0xFFFFFF, alpha);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void confetti(float life) {
        WorldRenderer wr = begin(GL11.GL_QUADS);
        for (int i = 0; i < 90; i++) {
            double a = i * 2.39996;
            double out = (0.6 + (i % 7) * 0.2) * life * 1.6;
            double x = Math.cos(a) * out;
            double z = Math.sin(a) * out;
            double y = 1 + (1.5 + (i % 5) * 0.5) * life - 3.5 * life * life;
            double flip = Math.sin(life * 25 + i) * 0.06;
            int color = java.awt.Color.HSBtoRGB(i / 17F, 0.8F, 1F) & 0xFFFFFF;
            point(wr, x - 0.05, y, z, color, 1 - life);
            point(wr, x, y + flip, z + 0.05, color, 1 - life);
            point(wr, x + 0.05, y, z, color, 1 - life);
            point(wr, x, y - flip, z - 0.05, color, 1 - life);
        }
        Tessellator.getInstance().draw();
    }
}
