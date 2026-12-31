package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiShareToLan;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;

/** The Esc menu. */
public class PauseScreen extends GuiScreen {
    private int top;

    @Override
    public void initGui() {
        buttonList.clear();
        int x = width / 2 - 100;
        top = Math.max(30, height / 2 - 72);
        buttonList.add(new Ui.Button(0, x, top, 200, 22, "Back to Game"));
        buttonList.add(new Ui.Button(1, x, top + 26, 98, 20, "Mod Menu"));
        buttonList.add(new Ui.Button(2, x + 102, top + 26, 98, 20, "Settings"));
        buttonList.add(new Ui.Button(3, x, top + 50, 98, 20, "Friends"));
        buttonList.add(new Ui.Button(4, x + 102, top + 50, 98, 20, "Edit HUD"));
        buttonList.add(new Ui.Button(5, x, top + 74, 98, 20, "Achievements"));
        buttonList.add(new Ui.Button(6, x + 102, top + 74, 98, 20, "Statistics"));
        int next = top + 98;
        if (mc.isSingleplayer() && !mc.getIntegratedServer().getPublic()) {
            buttonList.add(new Ui.Button(7, x, next, 200, 20, "Open to LAN"));
            next += 24;
        }
        buttonList.add(new Ui.Button(8, x, next, 200, 20, mc.isIntegratedServerRunning() ? "Save and Quit" : "Disconnect"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id == 0) {
            mc.displayGuiScreen(null);
            mc.setIngameFocus();
        } else if (id == 1) mc.displayGuiScreen(new NovaMenu(this));
        else if (id == 2) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
        else if (id == 3) mc.displayGuiScreen(new NovaFriends(this));
        else if (id == 4) mc.displayGuiScreen(new NovaHudEditor(this));
        else if (id == 5) mc.displayGuiScreen(new GuiAchievements(this, mc.thePlayer.getStatFileWriter()));
        else if (id == 6) mc.displayGuiScreen(new GuiStats(this, mc.thePlayer.getStatFileWriter()));
        else if (id == 7) mc.displayGuiScreen(new GuiShareToLan(this));
        else {
            button.enabled = false;
            boolean own = mc.isIntegratedServerRunning();
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld(null);
            mc.displayGuiScreen(own ? new GuiMainMenu() : new GuiMultiplayer(new GuiMainMenu()));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawGradientRect(0, 0, width, height, 0xA0000000, 0xD0100408);
        Ui.round(width / 2 - 112, top - 30, 224, Math.min(height - top + 26, 178), 9, Ui.bg());
        Ui.round(width / 2 - 20, top - 9, 40, 2, 1, NovaClient.accentColor());
        drawCenteredString(fontRendererObj, "SEclient", width / 2, top - 21, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
