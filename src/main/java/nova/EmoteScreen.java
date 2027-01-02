package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Pick an emote. */
public class EmoteScreen extends GuiScreen {
    @Override
    public void initGui() {
        buttonList.clear();
        for (int i = 0; i < Utilities.EMOTE_NAMES.length; i++) {
            buttonList.add(new Ui.Button(i, width / 2 - 166 + i * 84, height / 2 - 14, 80, 28, Utilities.EMOTE_NAMES[i]));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        mc.displayGuiScreen(null);
        mc.setIngameFocus();
        Utilities.play(button.id);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Type.BOLD.centered("Emotes", width / 2F, height / 2F - 34, 12F, 0xFFFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
