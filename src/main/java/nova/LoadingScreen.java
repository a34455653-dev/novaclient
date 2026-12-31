package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.network.NetHandlerPlayClient;

/** Animated version of the "Downloading terrain" screen. */
public class LoadingScreen extends GuiDownloadTerrain {
    LoadingScreen(NetHandlerPlayClient handler) {
        super(handler);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        Fx.energy(width, height, time);
        drawCenteredString(fontRendererObj, "Loading world", width / 2, height / 2 + 34, 0xFFFFFF);
        // A highlight that sweeps back and forth, since real progress is not known
        int x = width / 2 - 80;
        int y = height / 2 + 50;
        Ui.round(x, y, 160, 5, 2.5F, 0x60FFFFFF);
        Ui.round(x + (float) (Math.sin(time * 2.5) + 1) * 55, y, 50, 5, 2.5F, NovaClient.accentColor());
    }
}
