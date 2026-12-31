package nova;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

/** Combat modules: sneak, potions, reach, combo, crosshair and block overlay. */
public class Pvp {
    static final String[] CROSSHAIRS = {"Cross", "Dot", "Circle", "Square"};
    static int crosshair;
    static final String[] PARTICLES = {"Sharpness", "Crit", "Flame", "Hearts"};
    private static final EnumParticleTypes[] TYPES = {EnumParticleTypes.CRIT_MAGIC, EnumParticleTypes.CRIT,
            EnumParticleTypes.FLAME, EnumParticleTypes.HEART};
    static int particle;

    private final Minecraft mc = Minecraft.getMinecraft();
    private double reach;
    private int combo;
    private long lastHit;

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (mc.thePlayer == null || !event.entityPlayer.getUniqueID().equals(mc.thePlayer.getUniqueID())) return;
        Entity target = event.target;
        MovingObjectPosition over = mc.objectMouseOver;
        if (over == null || over.entityHit != target) return;
        if (NovaClient.enabled[40]) mc.effectRenderer.emitParticleAtEntity(target, TYPES[particle]);
        reach = over.hitVec.distanceTo(mc.thePlayer.getPositionEyes(1F));
        // Hits during the target's damage cooldown do not count towards the combo
        if (target instanceof EntityLivingBase && target.hurtResistantTime <= 10) {
            combo++;
            lastHit = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (mc.thePlayer == null) return;
        if (event.phase == TickEvent.Phase.START) {
            if (NovaClient.enabled[32] && mc.currentScreen == null) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
            }
        } else if (mc.thePlayer.hurtTime > 0 || System.currentTimeMillis() - lastHit > 3000) {
            combo = 0;
        }
    }

    void hud(NovaClient client) {
        if (NovaClient.enabled[32]) client.text(32, "[Sneaking: toggled]");
        if (NovaClient.enabled[34]) {
            boolean recent = System.currentTimeMillis() - lastHit < 3000;
            client.text(34, recent ? String.format("Reach: %.2f", reach) : "Reach: -");
        }
        if (NovaClient.enabled[35]) client.text(35, "Combo: " + combo);
        if (NovaClient.enabled[33]) potions(client);
    }

    private void potions(NovaClient client) {
        java.util.List<PotionEffect> effects = new java.util.ArrayList<PotionEffect>();
        for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            if (!Qol.ours(effect)) effects.add(effect);
        }
        if (effects.isEmpty()) return;
        client.begin(33);
        int widest = 0;
        for (PotionEffect effect : effects) {
            widest = Math.max(widest, mc.fontRendererObj.getStringWidth(line(effect)));
        }
        Style.box(33, -3, -3, widest + 6, effects.size() * 10 + 4);
        int row = 0;
        int width = 0;
        for (PotionEffect effect : effects) {
            String line = line(effect);
            client.string(33, line, 0, row * 10, Style.rgb(33, 0xFFFFFF));
            width = Math.max(width, mc.fontRendererObj.getStringWidth(line));
            row++;
        }
        client.end(33, width, row * 10 - 2);
    }

    private static String line(PotionEffect effect) {
        return StatCollector.translateToLocal(effect.getEffectName())
                + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "")
                + "  " + Potion.getDurationString(effect);
    }

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Pre event) {
        if (!NovaClient.enabled[36] || event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        event.setCanceled(true);
        if (mc.gameSettings.thirdPersonView != 0) return;
        ScaledResolution res = new ScaledResolution(mc);
        int x = res.getScaledWidth() / 2;
        int y = res.getScaledHeight() / 2;
        int color = 0xFF000000 | Style.rgb(36, NovaClient.accentColor() & 0xFFFFFF);
        if (crosshair == 0) {
            Gui.drawRect(x - 5, y, x - 1, y + 1, color);
            Gui.drawRect(x + 2, y, x + 6, y + 1, color);
            Gui.drawRect(x, y - 5, x + 1, y - 1, color);
            Gui.drawRect(x, y + 2, x + 1, y + 6, color);
        } else if (crosshair == 1) {
            Gui.drawRect(x - 1, y - 1, x + 1, y + 1, color);
        } else if (crosshair == 2) {
            for (int i = 0; i < 32; i++) {
                int px = x + (int) Math.round(Math.cos(i * Math.PI / 16) * 4);
                int py = y + (int) Math.round(Math.sin(i * Math.PI / 16) * 4);
                Gui.drawRect(px, py, px + 1, py + 1, color);
            }
        } else {
            Gui.drawRect(x - 4, y - 4, x + 5, y - 3, color);
            Gui.drawRect(x - 4, y + 4, x + 5, y + 5, color);
            Gui.drawRect(x - 4, y - 3, x - 3, y + 4, color);
            Gui.drawRect(x + 4, y - 3, x + 5, y + 4, color);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    @SubscribeEvent
    public void onBlockHighlight(DrawBlockHighlightEvent event) {
        MovingObjectPosition target = event.target;
        if (!NovaClient.enabled[37] || target == null
                || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        BlockPos pos = target.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(mc.theWorld, pos);
        Entity player = event.player;
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * event.partialTicks;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * event.partialTicks;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * event.partialTicks;
        AxisAlignedBB box = block.getSelectedBoundingBox(mc.theWorld, pos)
                .expand(0.002, 0.002, 0.002).offset(-x, -y, -z);
        int color = Style.rgb(37, NovaClient.accentColor() & 0xFFFFFF);

        event.setCanceled(true);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.color(((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, 1F);
        GL11.glLineWidth(3F);
        RenderGlobal.drawSelectionBoundingBox(box);
        GL11.glLineWidth(1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }
}
