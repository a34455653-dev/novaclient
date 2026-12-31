package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Size, colour and outline for one module. The HUD behind shows the result live. */
public class StyleScreen extends GuiScreen {
    private final GuiScreen parent;
    private final int module;

    StyleScreen(GuiScreen parent, int module) {
        this.parent = parent;
        this.module = module;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int x = width / 2 - 75;
        int y = height / 2 - 54;
        buttonList.add(new Ui.Button(0, x, y, 150, 20, NovaClient.enabled[module] ? "Enabled: Yes" : "Enabled: No"));
        buttonList.add(new Ui.Button(1, x, y + 24, 150, 20, "Size: " + (int) (Style.scale(module) * 100) + "%"));
        buttonList.add(new Ui.Button(2, x, y + 48, 150, 20, "Color: " + Style.COLORS[Style.color[module]]));
        if (Style.isHud(module)) {
            buttonList.add(new Ui.Button(3, x, y + 72, 150, 20, "Outline: " + (Style.outline[module] ? "On" : "Off")));
        }
        buttonList.add(new Ui.Button(4, x, y + 100, 150, 20, "Back"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) NovaClient.toggle(module);
        else if (button.id == 1) Style.size[module] = (Style.size[module] + 1) % Style.SIZES.length;
        else if (button.id == 2) Style.color[module] = (Style.color[module] + 1) % Style.COLORS.length;
        else if (button.id == 3) Style.outline[module] = !Style.outline[module];
        else {
            mc.displayGuiScreen(parent);
            return;
        }
        Style.save(module);
        initGui();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Ui.round(width / 2 - 90, height / 2 - 78, 180, 158, 10, Ui.bg());
        drawCenteredString(fontRendererObj, NovaClient.NAMES[module], width / 2, height / 2 - 70, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
