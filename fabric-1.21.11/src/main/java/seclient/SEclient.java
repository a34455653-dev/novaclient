package seclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class SEclient implements ClientModInitializer {
    private KeyMapping menuKey;
    private KeyMapping zoomKey;
    private Integer oldFov;
    private boolean sprinting;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("seclient", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.seclient.menu",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.seclient.zoom",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("seclient", "hud"), new Hud());
    }

    private void tick(Minecraft mc) {
        while (menuKey.consumeClick()) mc.setScreen(new MenuScreen());

        boolean zoom = Config.on(Config.ZOOM) && zoomKey.isDown() && mc.screen == null;
        if (zoom && oldFov == null) {
            oldFov = mc.options.fov().get();
            mc.options.fov().set(30);
        } else if (!zoom && oldFov != null) {
            mc.options.fov().set(oldFov);
            oldFov = null;
        }

        boolean sprint = Config.on(Config.SPRINT) && mc.player != null && mc.screen == null;
        if (sprint) mc.options.keySprint.setDown(true);
        else if (sprinting) mc.options.keySprint.setDown(false);
        sprinting = sprint;
    }
}
