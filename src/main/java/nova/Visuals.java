package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MouseHelper;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import net.minecraft.client.settings.KeyBinding;

/** Freelook and custom player nametags. */
public class Visuals {
    static boolean tagBackground = true;
    final KeyBinding freelookKey = new KeyBinding("Freelook", Keyboard.KEY_V, "Moon Client");

    private final Minecraft mc = Minecraft.getMinecraft();
    private boolean looking;
    private float yaw;
    private float pitch;
    private int oldView;
    private MouseHelper oldMouse;
    private float realYaw, realPitch, realPrevYaw, realPrevPitch;
    private boolean swapped;

    /** Captures mouse movement for the camera so the player does not turn. */
    private class CameraMouse extends MouseHelper {
        @Override
        public void mouseXYChange() {
            super.mouseXYChange();
            float f = mc.gameSettings.mouseSensitivity * 0.6F + 0.2F;
            float scale = f * f * f * 8F * 0.15F;
            yaw += deltaX * scale;
            pitch -= deltaY * scale * (mc.gameSettings.invertMouse ? -1 : 1);
            pitch = MathHelper.clamp_float(pitch, -90F, 90F);
            deltaX = 0;
            deltaY = 0;
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (mc.thePlayer == null) {
            stop();
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            boolean want = NovaClient.enabled[38] && freelookKey.isKeyDown() && mc.currentScreen == null;
            if (want && !looking) start();
            else if (!want) stop();
            if (!looking) return;
            // Point the camera somewhere else only while this frame is drawn
            EntityPlayer p = mc.thePlayer;
            realYaw = p.rotationYaw;
            realPitch = p.rotationPitch;
            realPrevYaw = p.prevRotationYaw;
            realPrevPitch = p.prevRotationPitch;
            p.rotationYaw = p.prevRotationYaw = yaw;
            p.rotationPitch = p.prevRotationPitch = pitch;
            swapped = true;
        } else if (swapped) {
            EntityPlayer p = mc.thePlayer;
            p.rotationYaw = realYaw;
            p.rotationPitch = realPitch;
            p.prevRotationYaw = realPrevYaw;
            p.prevRotationPitch = realPrevPitch;
            swapped = false;
        }
    }

    private void start() {
        looking = true;
        yaw = mc.thePlayer.rotationYaw;
        pitch = mc.thePlayer.rotationPitch;
        oldView = mc.gameSettings.thirdPersonView;
        mc.gameSettings.thirdPersonView = 1;
        oldMouse = mc.mouseHelper;
        mc.mouseHelper = new CameraMouse();
    }

    private void stop() {
        if (!looking) return;
        looking = false;
        swapped = false;
        mc.gameSettings.thirdPersonView = oldView;
        mc.mouseHelper = oldMouse;
    }

    // Cases with special vanilla rules (sneaking, teams, health under names) are left to vanilla
    @SubscribeEvent
    public void onName(RenderLivingEvent.Specials.Pre<EntityLivingBase> event) {
        if (!NovaClient.enabled[39] || !(event.entity instanceof EntityPlayer) || !Minecraft.isGuiEnabled()) return;
        EntityPlayer player = (EntityPlayer) event.entity;
        Team team = player.getTeam();
        if (player == mc.getRenderManager().livingPlayer || player.isInvisible() || player.isSneaking()
                || player.riddenByEntity != null
                || (team != null && team.getNameTagVisibility() != Team.EnumVisible.ALWAYS)
                || mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(2) != null
                || player.getDistanceSqToEntity(mc.thePlayer) > 64 * 64) return;
        event.setCanceled(true);

        FontRenderer font = mc.fontRendererObj;
        String name = player.getDisplayName().getFormattedText();
        int half = font.getStringWidth(name) / 2;
        GlStateManager.pushMatrix();
        GlStateManager.translate(event.x, event.y + player.height + 0.5, event.z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
        GlStateManager.scale(-0.0267F, -0.0267F, 0.0267F);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        boolean badge = Badge.uses(player);
        if (tagBackground) {
            int left = -half - (badge ? 16 : 3);
            Gui.drawRect(left, -2, half + 3, 9, 0x70101018);
            Gui.drawRect(left, 9, half + 3, 10, NovaClient.accentColor());
        }
        if (badge) Badge.logo(-half - 13, -2, 11);
        font.drawStringWithShadow(name, -half, 0, 0xFFFFFF);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }
}
