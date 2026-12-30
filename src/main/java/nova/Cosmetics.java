package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Cosmetics drawn on your own player. Only you can see them (press F5). */
public class Cosmetics {
    @SubscribeEvent
    public void onRender(RenderPlayerEvent.Post event) {
        EntityPlayer player = event.entityPlayer;
        if (player != Minecraft.getMinecraft().thePlayer || player.isInvisible() || player.isPlayerSleeping()) return;
        boolean halo = NovaClient.enabled[9];
        boolean hat = NovaClient.enabled[10];
        boolean wings = NovaClient.enabled[11];
        if (!halo && !hat && !wings) return;

        float partial = event.partialRenderTick;
        float yaw = player.prevRenderYawOffset + (player.renderYawOffset - player.prevRenderYawOffset) * partial;
        float time = (Minecraft.getSystemTime() % 100000L) / 1000F;
        double sneak = player.isSneaking() ? -0.25 : 0;

        GlStateManager.pushMatrix();
        GlStateManager.translate(event.x, event.y + sneak, event.z);
        GlStateManager.rotate(-yaw, 0F, 1F, 0F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

        if (halo) halo(2.12 + Math.sin(time * 2) * 0.03);
        if (hat) hat();
        if (wings) wings((float) Math.sin(time * 3) * 18F);

        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private void halo(double y) {
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        GlStateManager.color(1F, 0.85F, 0.2F, 0.9F);
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION);
        for (int i = 0; i <= 32; i++) {
            double a = i * Math.PI * 2 / 32;
            wr.pos(Math.cos(a) * 0.30, y, Math.sin(a) * 0.30).endVertex();
            wr.pos(Math.cos(a) * 0.22, y, Math.sin(a) * 0.22).endVertex();
        }
        tess.draw();
    }

    private void hat() {
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        GlStateManager.color(0.35F, 0.55F, 1F, 0.7F);
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
        wr.pos(0, 2.15, 0).endVertex();
        for (int i = 0; i <= 32; i++) {
            double a = i * Math.PI * 2 / 32;
            wr.pos(Math.cos(a) * 0.55, 1.85, Math.sin(a) * 0.55).endVertex();
        }
        tess.draw();
    }

    private void wings(float flap) {
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.08, 1.25, -0.18);
            GlStateManager.rotate(side * (25F + flap), 0F, 1F, 0F);
            GlStateManager.color(0.7F, 0.4F, 1F, 0.75F);
            wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
            wr.pos(0, 0, 0).endVertex();
            wr.pos(side * 0.35, 0.45, 0).endVertex();
            wr.pos(side * 1.00, 0.55, 0).endVertex();
            wr.pos(side * 0.75, 0.10, 0).endVertex();
            wr.pos(side * 0.85, -0.20, 0).endVertex();
            wr.pos(side * 0.45, -0.15, 0).endVertex();
            wr.pos(side * 0.35, -0.50, 0).endVertex();
            tess.draw();
            GlStateManager.popMatrix();
        }
    }
}
