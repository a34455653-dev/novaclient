package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.util.ArrayDeque;
import java.util.Deque;

@Mod(modid = "novaclient", name = "Nova Client", version = "1.0", clientSideOnly = true)
public class NovaClient {
    static final String[] NAMES = {"FPS", "CPS", "Keystrokes", "Coordinates", "Toggle Sprint", "Ping", "Motion Blur", "Armor HUD", "Zoom (hold C)", "Halo", "Cone Hat", "Wings", "Crown", "Devil Horns", "Cat Ears", "Cape", "Crystals", "Sparkles"};
    static final boolean[] enabled = {true, true, true, true, false, true, false, true, true, false, false, false, false, false, false, false, false, false};
    static Configuration config;
    static final String[] BLUR_LEVELS = {"Low", "Medium", "High"};
    static int blur;
    // HUD position and size per module; a width of 0 means it has nothing on screen
    static final int[][] pos = {{4, 4}, {4, 15}, {4, 62}, {4, 26}, {4, 37}, {4, 48}, {0, 0}, {4, 132}, {0, 0}};
    static final int[][] size = new int[9][2];

    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeyBinding menuKey = new KeyBinding("Open Nova menu", Keyboard.KEY_RSHIFT, "Nova Client");
    private final KeyBinding zoomKey = new KeyBinding("Zoom", Keyboard.KEY_C, "Nova Client");
    private boolean zooming;
    private float oldFov;
    private boolean oldSmooth;
    private final Deque<Long> left = new ArrayDeque<Long>();
    private final Deque<Long> right = new ArrayDeque<Long>();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        for (int i = 0; i < NAMES.length; i++) {
            enabled[i] = config.get("modules", NAMES[i], enabled[i]).getBoolean();
        }
        for (int i = 0; i < pos.length; i++) {
            pos[i][0] = config.get("positions", NAMES[i] + " x", pos[i][0]).getInt();
            pos[i][1] = config.get("positions", NAMES[i] + " y", pos[i][1]).getInt();
        }
        blur = Math.max(0, Math.min(2, config.get("modules", "Blur level", 0).getInt()));
        config.save();
        ClientRegistry.registerKeyBinding(zoomKey);
        ClientRegistry.registerKeyBinding(menuKey);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Cosmetics());
    }

    static void savePositions() {
        for (int i = 0; i < pos.length; i++) {
            config.get("positions", NAMES[i] + " x", 0).set(pos[i][0]);
            config.get("positions", NAMES[i] + " y", 0).set(pos[i][1]);
        }
        config.save();
    }

    private void updateZoom() {
        boolean want = enabled[8] && zoomKey.isKeyDown() && mc.currentScreen == null && mc.theWorld != null;
        if (want == zooming) return;
        zooming = want;
        if (want) {
            oldFov = mc.gameSettings.fovSetting;
            oldSmooth = mc.gameSettings.smoothCamera;
            mc.gameSettings.fovSetting = 25F;
            mc.gameSettings.smoothCamera = true;
        } else {
            mc.gameSettings.fovSetting = oldFov;
            mc.gameSettings.smoothCamera = oldSmooth;
        }
    }

    static void nextBlurLevel() {
        blur = (blur + 1) % BLUR_LEVELS.length;
        config.get("modules", "Blur level", 0).set(blur);
        config.save();
        // The tick handler loads the new strength
        if (enabled[6]) Minecraft.getMinecraft().entityRenderer.stopUseShader();
    }

    static String[] friends() {
        return config.get("friends", "list", new String[0]).getStringList();
    }

    static void saveFriends(String[] names) {
        config.get("friends", "list", new String[0]).set(names);
        config.save();
    }

    static void toggle(int i) {
        enabled[i] = !enabled[i];
        config.get("modules", NAMES[i], false).set(enabled[i]);
        config.save();
        // Release the sprint key when toggle sprint is switched off
        if (i == 4 && !enabled[i]) {
            KeyBinding.setKeyBindState(Minecraft.getMinecraft().gameSettings.keyBindSprint.getKeyCode(), false);
        }
        if (i == 6 && !enabled[i]) {
            Minecraft.getMinecraft().entityRenderer.stopUseShader();
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (menuKey.isPressed()) mc.displayGuiScreen(new NovaMenu());
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        if (!event.buttonstate) return;
        if (event.button == 0) left.add(System.currentTimeMillis());
        if (event.button == 1) right.add(System.currentTimeMillis());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) updateZoom();
        // The game drops shaders on perspective changes, so reapply when needed
        if (event.phase == TickEvent.Phase.END && enabled[6] && mc.theWorld != null
                && OpenGlHelper.shadersSupported && !mc.entityRenderer.isShaderActive()) {
            mc.entityRenderer.loadShader(new ResourceLocation("novaclient", "shaders/post/blur" + blur + ".json"));
        }
        if (event.phase == TickEvent.Phase.START && enabled[4] && mc.thePlayer != null && mc.currentScreen == null) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        }
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Text event) {
        for (int[] box : size) box[0] = box[1] = 0;
        if (mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        if (enabled[0]) text(0, "FPS: " + Minecraft.getDebugFPS());
        if (enabled[1]) text(1, "CPS: " + count(left) + " | " + count(right));
        if (enabled[2]) keystrokes(pos[2][0], pos[2][1]);
        if (enabled[3]) text(3, String.format("XYZ: %.1f / %.1f / %.1f",
                mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ));
        if (enabled[4]) text(4, "[Sprinting: toggled]");
        if (enabled[5] && mc.getNetHandler() != null && !mc.isSingleplayer()) {
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            if (info != null) text(5, "Ping: " + info.getResponseTime() + " ms");
        }
        if (enabled[7]) armor(pos[7][0], pos[7][1]);
    }

    private void text(int i, String value) {
        mc.fontRendererObj.drawStringWithShadow(value, pos[i][0], pos[i][1], 0xFFFFFF);
        size[i][0] = mc.fontRendererObj.getStringWidth(value);
        size[i][1] = 9;
    }

    private void armor(int x, int y) {
        int row = 0;
        // Slot 3 is the helmet, slot 0 the boots
        for (int slot = 3; slot >= 0; slot--) {
            ItemStack stack = mc.thePlayer.inventory.armorInventory[slot];
            if (stack == null) continue;
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y + row * 18);
            RenderHelper.disableStandardItemLighting();
            if (stack.isItemStackDamageable()) {
                String left = String.valueOf(stack.getMaxDamage() - stack.getItemDamage());
                mc.fontRendererObj.drawStringWithShadow(left, x + 20, y + row * 18 + 4, 0xFFFFFF);
            }
            row++;
        }
        if (row > 0) {
            size[7][0] = 44;
            size[7][1] = row * 18;
        }
    }

    private int count(Deque<Long> clicks) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peek() < cutoff) clicks.poll();
        return clicks.size();
    }

    private void keystrokes(int x, int y) {
        size[2][0] = 64;
        size[2][1] = 64;
        key(mc.gameSettings.keyBindForward, "W", x + 22, y, 20);
        key(mc.gameSettings.keyBindLeft, "A", x, y + 22, 20);
        key(mc.gameSettings.keyBindBack, "S", x + 22, y + 22, 20);
        key(mc.gameSettings.keyBindRight, "D", x + 44, y + 22, 20);
        key(mc.gameSettings.keyBindJump, "SPACE", x, y + 44, 64);
    }

    private void key(KeyBinding bind, String label, int x, int y, int width) {
        boolean down = bind.isKeyDown();
        Gui.drawRect(x, y, x + width, y + 20, down ? 0xAAFFFFFF : 0x77000000);
        int textX = x + (width - mc.fontRendererObj.getStringWidth(label)) / 2;
        mc.fontRendererObj.drawString(label, textX, y + 6, down ? 0x000000 : 0xFFFFFF);
    }
}
