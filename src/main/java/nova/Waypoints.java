package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Waypoints are saved as "world|dimension|x|y|z|name". */
public class Waypoints {
    static List<String> all() {
        return new ArrayList<String>(Arrays.asList(
                NovaClient.config.get("waypoints", "list", new String[0]).getStringList()));
    }

    static void save(List<String> list) {
        NovaClient.config.get("waypoints", "list", new String[0]).set(list.toArray(new String[0]));
        NovaClient.config.save();
    }

    /** Identifies the current server or world, plus dimension. */
    static String here() {
        Minecraft mc = Minecraft.getMinecraft();
        String world = "unknown";
        if (mc.isSingleplayer() && mc.getIntegratedServer() != null) world = mc.getIntegratedServer().getFolderName();
        else if (mc.getCurrentServerData() != null) world = mc.getCurrentServerData().serverIP;
        return world.replace('|', '_') + "|" + mc.thePlayer.dimension + "|";
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (!NovaClient.enabled[25] || mc.thePlayer == null || view == null) return;
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;
        String prefix = here();
        for (String entry : all()) {
            if (!entry.startsWith(prefix)) continue;
            String[] parts = entry.substring(prefix.length()).split("\\|", 4);
            try {
                draw(Integer.parseInt(parts[0]) + 0.5 - px, Integer.parseInt(parts[1]) - py,
                        Integer.parseInt(parts[2]) + 0.5 - pz, parts[3]);
            } catch (RuntimeException ignored) {
                // Skip entries that were edited by hand and no longer parse
            }
        }
    }

    private void draw(double x, double y, double z, String name) {
        Minecraft mc = Minecraft.getMinecraft();
        int color = NovaClient.accentColor();
        double distance = Math.sqrt(x * x + y * y + z * z);
        // Far waypoints are pulled closer so they stay inside the render distance
        double pull = distance > 40 ? 40 / distance : 1;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x * pull, y * pull, z * pull);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 2; i++) {
            double dx = i == 0 ? 0.12 : 0;
            double dz = i == 0 ? 0 : 0.12;
            wr.pos(-dx, 0, -dz).color(r, g, b, 110).endVertex();
            wr.pos(dx, 0, dz).color(r, g, b, 110).endVertex();
            wr.pos(dx, 40 * pull, dz).color(r, g, b, 0).endVertex();
            wr.pos(-dx, 40 * pull, -dz).color(r, g, b, 0).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();

        FontRenderer font = mc.fontRendererObj;
        String label = name + " (" + (int) distance + "m)";
        GlStateManager.translate(0, 2.2 * pull, 0);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
        float scale = (float) (0.0045 * Math.max(5, distance * pull));
        GlStateManager.scale(-scale, -scale, scale);
        font.drawStringWithShadow(label, -font.getStringWidth(label) / 2F, 0, 0xFFFFFF);

        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }
}
