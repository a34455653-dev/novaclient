package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

public class NovaMenu extends GuiScreen {
    @Override
    public void initGui() {
        buttonList.clear();
        for (int i = 0; i < NovaClient.NAMES.length; i++) {
            buttonList.add(new GuiButton(i, width / 2 - 155 + (i % 2) * 157, height / 2 - 70 + (i / 2) * 22, 153, 20, label(i)));
        }
        int bottom = height / 2 - 70 + (NovaClient.NAMES.length + 1) / 2 * 22;
        buttonList.add(new GuiButton(100, width / 2 - 100, bottom, 98, 20, "Get Mods"));
        buttonList.add(new GuiButton(101, width / 2 + 2, bottom, 98, 20, "Get Packs"));
        buttonList.add(new GuiButton(102, width / 2 - 100, bottom + 22, "Move HUD"));
    }

    private String label(int i) {
        return NovaClient.NAMES[i] + ": " + (NovaClient.enabled[i] ? "ON" : "OFF");
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 102) {
            mc.displayGuiScreen(new NovaHudEditor(this));
            return;
        }
        if (button.id >= 100) {
            mc.displayGuiScreen(new NovaStore(this, button.id == 100));
            return;
        }
        NovaClient.toggle(button.id);
        button.displayString = label(button.id);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "Nova Client", width / 2, height / 2 - 86, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
