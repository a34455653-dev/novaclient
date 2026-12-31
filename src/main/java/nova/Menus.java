package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Swaps the pause and options screens for the SEclient ones. */
public class Menus {
    /** Set just before opening the real options screen on purpose. */
    static boolean vanillaOnce;

    @SubscribeEvent
    public void onOpen(GuiOpenEvent event) {
        if (!NovaClient.customMenus || event.gui == null) return;
        if (event.gui.getClass() == GuiIngameMenu.class) {
            event.gui = new PauseScreen();
        } else if (event.gui.getClass() == GuiOptions.class) {
            if (vanillaOnce) vanillaOnce = false;
            else event.gui = new OptionsScreen(Minecraft.getMinecraft().currentScreen);
        }
    }
}
