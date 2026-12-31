package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.Display;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/** Info HUD modules, warnings, quality of life and video setting buttons. */
public class Extras {
    static final int[] MOB_DISTANCES = {24, 40, 64};
    static int mobDistance = 1;

    private final Minecraft mc = Minecraft.getMinecraft();
    private final long started = System.currentTimeMillis();

    void hud(NovaClient client) {
        boolean[] on = NovaClient.enabled;
        if (on[41]) client.text(41, new SimpleDateFormat("HH:mm").format(new Date()));
        if (on[42]) {
            String[] names = {"South", "West", "North", "East"};
            client.text(42, "Facing: " + names[MathHelper.floor_double(mc.thePlayer.rotationYaw / 90 + 0.5) & 3]);
        }
        if (on[43]) {
            client.text(43, "Biome: " + mc.theWorld.getBiomeGenForCoords(new BlockPos(mc.thePlayer)).biomeName);
        }
        if (on[44]) {
            Runtime r = Runtime.getRuntime();
            client.text(44, "RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / "
                    + r.maxMemory() / 1048576 + " MB");
        }
        if (on[45]) {
            double speed = Math.hypot(mc.thePlayer.posX - mc.thePlayer.prevPosX,
                    mc.thePlayer.posZ - mc.thePlayer.prevPosZ) * 20;
            client.text(45, String.format("Speed: %.1f b/s", speed));
        }
        if (on[46] || on[47]) {
            int arrows = 0;
            int potions = 0;
            for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
                if (stack == null) continue;
                if (stack.getItem() == Items.arrow) arrows += stack.stackSize;
                if (healing(stack)) potions += stack.stackSize;
            }
            if (on[46]) client.text(46, "Arrows: " + arrows);
            if (on[47]) client.text(47, "Heal pots: " + potions);
        }
        if (on[48]) {
            long minutes = (System.currentTimeMillis() - started) / 60000;
            client.text(48, "Played: " + minutes / 60 + "h " + minutes % 60 + "m");
        }
        if (on[49] && mc.getCurrentServerData() != null && !mc.isSingleplayer()) {
            client.text(49, mc.getCurrentServerData().serverIP);
        }
        if (on[50]) client.text(50, "Day " + mc.theWorld.getWorldTime() / 24000);
    }

    private boolean healing(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemPotion)) return false;
        List<PotionEffect> effects = ((ItemPotion) stack.getItem()).getEffects(stack);
        if (effects == null) return false;
        for (PotionEffect effect : effects) {
            if (effect.getPotionID() == Potion.heal.id) return true;
        }
        return false;
    }

    @SubscribeEvent
    public void onWarnings(RenderGameOverlayEvent.Text event) {
        if (mc.thePlayer == null || mc.thePlayer.capabilities.isCreativeMode) return;
        ScaledResolution res = new ScaledResolution(mc);
        int x = res.getScaledWidth() / 2;
        int y = res.getScaledHeight() / 2 + 20;
        if (NovaClient.enabled[52] && mc.thePlayer.getHealth() <= 6F) {
            warn("LOW HEALTH", x, y, 0xFF5555);
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        if (NovaClient.enabled[53] && held != null && held.isItemStackDamageable()
                && held.getMaxDamage() - held.getItemDamage() <= held.getMaxDamage() / 10) {
            warn("Item almost broken", x, y + 11, 0xFFAA00);
        }
    }

    private void warn(String text, int x, int y, int color) {
        mc.fontRendererObj.drawStringWithShadow(text, x - mc.fontRendererObj.getStringWidth(text) / 2, y, color);
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        // Type 2 is the action bar above the hotbar
        if (!NovaClient.enabled[51] || event.type == 2) return;
        IChatComponent stamped = new ChatComponentText(
                "\u00a77[" + new SimpleDateFormat("HH:mm").format(new Date()) + "] \u00a7r");
        stamped.appendSibling(event.message);
        event.message = stamped;
    }

    @SubscribeEvent
    public void onFov(FOVUpdateEvent event) {
        if (NovaClient.enabled[54]) event.newfov = 1F;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END && NovaClient.enabled[55] && !Display.isActive()) Display.sync(15);
    }

    @SubscribeEvent
    public void onGui(GuiOpenEvent event) {
        if (NovaClient.enabled[56] && event.gui != null && event.gui.getClass() == GuiDownloadTerrain.class
                && mc.getNetHandler() != null) {
            event.gui = new LoadingScreen(mc.getNetHandler());
        }
    }

    static String[] videoLabels() {
        GameSettings s = Minecraft.getMinecraft().gameSettings;
        return new String[]{
                "Max FPS: " + (s.limitFramerate >= 260 ? "Unlimited" : s.limitFramerate),
                "Chunks: " + s.renderDistanceChunks,
                "Particles: " + new String[]{"All", "Less", "Minimal"}[s.particleSetting],
                "VSync: " + (s.enableVsync ? "On" : "Off"),
                "VBOs: " + (s.useVbo ? "On" : "Off"),
                "Bobbing: " + (s.viewBobbing ? "On" : "Off"),
                "Fullscreen",
                "Mob range: " + MOB_DISTANCES[mobDistance]};
    }

    static void changeVideo(int index) {
        Minecraft mc = Minecraft.getMinecraft();
        GameSettings s = mc.gameSettings;
        if (index == 0) s.limitFramerate = next(new int[]{30, 60, 120, 144, 240, 260}, s.limitFramerate);
        else if (index == 1) s.renderDistanceChunks = next(new int[]{2, 4, 6, 8, 12, 16}, s.renderDistanceChunks);
        else if (index == 2) s.particleSetting = (s.particleSetting + 1) % 3;
        else if (index == 3) Display.setVSyncEnabled(s.enableVsync = !s.enableVsync);
        else if (index == 4) {
            s.useVbo = !s.useVbo;
            mc.renderGlobal.loadRenderers();
        } else if (index == 5) s.viewBobbing = !s.viewBobbing;
        else if (index == 6) mc.toggleFullscreen();
        else {
            mobDistance = (mobDistance + 1) % MOB_DISTANCES.length;
            NovaClient.saveOption("Mob range", mobDistance);
        }
        s.saveOptions();
    }

    /** First value above the current one, wrapping to the smallest. */
    private static int next(int[] values, int current) {
        for (int v : values) {
            if (v > current) return v;
        }
        return values[0];
    }
}
