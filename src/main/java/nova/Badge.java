package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The Moon Client logo, and showing it beside the names of players who use the client. */
public class Badge {
    private static final ResourceLocation SMALL = new ResourceLocation("novaclient", "textures/badge.png");
    private static final ResourceLocation LARGE = new ResourceLocation("novaclient", "textures/logo.png");

    static boolean uses(EntityPlayer player) {
        return Sync.enabled && Sync.players.containsKey(player.getName().toLowerCase());
    }

    /** The logo in a square with its top left corner at (x, y). */
    static void logo(float x, float y, float size) {
        image(size > 40 ? LARGE : SMALL, x, y, size);
    }

    private static void image(ResourceLocation texture, float x, float y, float size) {
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1F, 1F, 1F, 1F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(size / 64F, size / 64F, 1F);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, 0, 0, 64, 64, 64, 64);
        GlStateManager.popMatrix();
    }

    /** Vanilla draws the name; the logo goes just left of it. */
    @SubscribeEvent
    public void onName(RenderLivingEvent.Specials.Post<EntityLivingBase> event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!(event.entity instanceof EntityPlayer) || mc.thePlayer == null || !Minecraft.isGuiEnabled()) return;
        EntityPlayer player = (EntityPlayer) event.entity;
        if (!uses(player) || player == mc.getRenderManager().livingPlayer || player.isSneaking()
                || player.isInvisibleToPlayer(mc.thePlayer) || player.riddenByEntity != null
                || !nameShown(player, mc.thePlayer)) return;
        double distance = player.getDistanceSqToEntity(mc.thePlayer);
        if (distance > 64 * 64) return;
        // A score under the name pushes the name up
        double raise = distance < 100 && mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(2) != null
                ? 9 * 1.15 * 0.02666667 : 0;
        FontRenderer font = mc.fontRendererObj;
        int half = font.getStringWidth(player.getDisplayName().getFormattedText()) / 2;
        GlStateManager.pushMatrix();
        GlStateManager.translate(event.x, event.y + player.height + 0.5 + raise, event.z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
        GlStateManager.scale(-0.02666667F, -0.02666667F, 0.02666667F);
        GlStateManager.disableLighting();
        logo(-half - 13, -2, 11);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    /** Follows the server's team rules, so the logo never gives away a hidden name. */
    private static boolean nameShown(EntityPlayer player, EntityPlayer viewer) {
        Team team = player.getTeam();
        if (team == null) return true;
        Team.EnumVisible rule = team.getNameTagVisibility();
        Team mine = viewer.getTeam();
        if (rule == Team.EnumVisible.NEVER) return false;
        if (rule == Team.EnumVisible.HIDE_FOR_OTHER_TEAMS) return mine == null || team.isSameTeam(mine);
        if (rule == Team.EnumVisible.HIDE_FOR_OWN_TEAM) return mine == null || !team.isSameTeam(mine);
        return true;
    }
}
