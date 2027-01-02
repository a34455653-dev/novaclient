package nova;

import net.java.games.input.Controller;
import net.java.games.input.ControllerEnvironment;
import net.java.games.input.Mouse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MouseHelper;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** Quality of life: hurt camera, low fire, raw input, weather, brightness and more. */
public class Qol {
    private final Minecraft mc = Minecraft.getMinecraft();
    private int hurtTime;
    private boolean hidHurt;
    private RawMouse raw;
    private boolean rawFailed;

    /** Reads the mouse through JInput, skipping Windows pointer acceleration. */
    private static class RawMouse extends MouseHelper {
        private final List<Mouse> devices = new ArrayList<Mouse>();
        private float x;
        private float y;
        private volatile boolean running = true;

        RawMouse() {
            for (Controller c : ControllerEnvironment.getDefaultEnvironment().getControllers()) {
                if (c instanceof Mouse) devices.add((Mouse) c);
            }
        }

        boolean start() {
            if (devices.isEmpty()) return false;
            Thread thread = new Thread(() -> {
                while (running) {
                    for (Mouse device : devices) {
                        if (!device.poll()) continue;
                        synchronized (this) {
                            x += device.getX().getPollData();
                            y += device.getY().getPollData();
                        }
                    }
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }, "SEclient raw input");
            thread.setDaemon(true);
            thread.start();
            return true;
        }

        void stop() {
            running = false;
        }

        @Override
        public synchronized void grabMouseCursor() {
            super.grabMouseCursor();
            x = y = 0;
        }

        @Override
        public synchronized void mouseXYChange() {
            // Drain the normal values so they do not build up
            org.lwjgl.input.Mouse.getDX();
            org.lwjgl.input.Mouse.getDY();
            deltaX = (int) x;
            deltaY = (int) -y;
            x = y = 0;
        }
    }

    private void updateRawInput() {
        boolean want = NovaClient.enabled[59] && !rawFailed;
        if (want && raw == null && mc.mouseHelper.getClass() == MouseHelper.class) {
            try {
                RawMouse mouse = new RawMouse();
                if (mouse.start()) {
                    raw = mouse;
                    mc.mouseHelper = mouse;
                } else {
                    rawFailed = true;
                }
            } catch (Throwable e) {
                // Native input library unavailable: keep the normal mouse
                rawFailed = true;
            }
        } else if (!want && raw != null && mc.mouseHelper == raw) {
            raw.stop();
            raw = null;
            mc.mouseHelper = new MouseHelper();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        updateRawInput();
        fullbright();
        if (NovaClient.enabled[61] && mc.theWorld != null) {
            mc.theWorld.setRainStrength(0F);
            mc.theWorld.setThunderStrength(0F);
        }
    }

    /** Maximum brightness, plus a night vision effect that only your game knows about. */
    private void fullbright() {
        if (NovaClient.enabled[60]) mc.gameSettings.gammaSetting = 100F;
        if (mc.thePlayer == null) return;
        PotionEffect effect = mc.thePlayer.getActivePotionEffect(Potion.nightVision);
        if (NovaClient.enabled[60]) {
            if (effect == null || (ours(effect) && effect.getDuration() < 20000)) {
                mc.thePlayer.addPotionEffect(new PotionEffect(Potion.nightVision.id, 32000, 0, true, false));
            }
        } else if (effect != null && ours(effect)) {
            mc.thePlayer.removePotionEffectClient(Potion.nightVision.id);
        }
    }

    static boolean ours(PotionEffect effect) {
        return effect.getPotionID() == Potion.nightVision.id && effect.getDuration() > 16000 && effect.getIsAmbient();
    }

    @SubscribeEvent
    public void onScroll(MouseEvent event) {
        // Cancelling the wheel stops the hotbar from moving
        if (event.dwheel != 0 && !NovaClient.enabled[80] && mc.currentScreen == null) event.setCanceled(true);
    }

    // The camera shake is computed from hurtTime, so hide it only while drawing
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (mc.thePlayer == null) return;
        if (event.phase == TickEvent.Phase.START && NovaClient.enabled[57]) {
            hurtTime = mc.thePlayer.hurtTime;
            mc.thePlayer.hurtTime = 0;
            hidHurt = true;
        } else if (event.phase == TickEvent.Phase.END && hidHurt) {
            mc.thePlayer.hurtTime = hurtTime;
            hidHurt = false;
        }
    }

    @SubscribeEvent
    public void onFire(RenderBlockOverlayEvent event) {
        if (!NovaClient.enabled[58] || event.overlayType != RenderBlockOverlayEvent.OverlayType.FIRE) return;
        event.setCanceled(true);
        TextureAtlasSprite fire = mc.getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_1");
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        GlStateManager.color(1F, 1F, 1F, 0.8F);
        GlStateManager.depthFunc(519);
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(-side * 0.24F, -0.62F, 0F);
            GlStateManager.rotate(side * 10F, 0F, 1F, 0F);
            WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
            wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            wr.pos(-0.5, -0.5, -0.5).tex(fire.getMaxU(), fire.getMaxV()).endVertex();
            wr.pos(0.5, -0.5, -0.5).tex(fire.getMinU(), fire.getMaxV()).endVertex();
            wr.pos(0.5, 0.5, -0.5).tex(fire.getMinU(), fire.getMinV()).endVertex();
            wr.pos(-0.5, 0.5, -0.5).tex(fire.getMaxU(), fire.getMinV()).endVertex();
            Tessellator.getInstance().draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(515);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (NovaClient.enabled[64] && event.type == RenderGameOverlayEvent.ElementType.HELMET) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onDeath(GuiOpenEvent event) {
        if (!NovaClient.enabled[62] || !(event.gui instanceof GuiGameOver) || mc.thePlayer == null) return;
        mc.thePlayer.addChatMessage(new ChatComponentText(String.format("\u00a7d[Moon Client]\u00a7r You died at %d, %d, %d",
                (int) Math.floor(mc.thePlayer.posX), (int) Math.floor(mc.thePlayer.posY),
                (int) Math.floor(mc.thePlayer.posZ))));
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent event) {
        Entity view = mc.getRenderViewEntity();
        if (!NovaClient.enabled[63] || view == null || mc.theWorld == null) return;
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;
        FontRenderer font = mc.fontRendererObj;
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityTNTPrimed)) continue;
            String text = String.format("%.1fs", Math.max(0, ((EntityTNTPrimed) entity).fuse) / 20F);
            GlStateManager.pushMatrix();
            GlStateManager.translate(entity.posX - px, entity.posY - py + 1.4, entity.posZ - pz);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
            GlStateManager.scale(-0.03F, -0.03F, 0.03F);
            GlStateManager.disableLighting();
            font.drawStringWithShadow(text, -font.getStringWidth(text) / 2F, 0, 0xFF5555);
            GlStateManager.enableLighting();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.popMatrix();
        }
    }
}
