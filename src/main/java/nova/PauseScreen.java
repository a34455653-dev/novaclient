package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiShareToLan;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The Esc menu. */
public class PauseScreen extends GuiScreen {
    private int top;

    @Override
    public void initGui() {
        buttonList.clear();
        List<String> names = new ArrayList<String>(Arrays.asList("Back to Game", "Mod Menu", "Friends", "Edit HUD",
                "Settings", "Achievements", "Statistics"));
        List<Integer> ids = new ArrayList<Integer>(Arrays.asList(0, 1, 3, 4, 2, 5, 6));
        if (mc.isSingleplayer() && !mc.getIntegratedServer().getPublic()) {
            names.add("Open to LAN");
            ids.add(7);
        }
        names.add(mc.isIntegratedServerRunning() ? "Save and Quit" : "Disconnect");
        ids.add(8);
        int step = Math.min(21, (height - 50) / names.size());
        top = Math.max(38, (height - names.size() * step) / 2 + 12);
        for (int i = 0; i < names.size(); i++) {
            buttonList.add(new Item(ids.get(i), width / 2 - 70, top + i * step, 140, step - 1, names.get(i)));
        }
    }

    /** A plain word that lights up in the theme colour. */
    private static final class Item extends GuiButton {
        private float glow;

        Item(int id, int x, int y, int w, int h, String text) {
            super(id, x, y, w, h, text);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            hovered = NovaMenu.inside(mouseX, mouseY, xPosition, yPosition, width, height);
            glow += ((hovered ? 1F : 0F) - glow) * 0.25F;
            float size = Math.min(10F, height * 0.55F) * (1F + glow * 0.12F);
            float cx = xPosition + width / 2F;
            float y = yPosition + (height - size * 0.7F) / 2F;
            Type.REGULAR.centered(displayString, cx + 0.7F, y + 0.7F, size, 0x90000000);
            Type.REGULAR.centered(displayString, cx, y, size,
                    hovered ? 0xFF000000 | NovaClient.accentColor() : 0xFFECECF4);
        }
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
        drawGradientRect(0, 0, width, height, 0x90000000, 0xC8080410);
        String title = "Moon Client";
        float half = (Type.BOLD.width(title, 15F) + 22) / 2;
        Badge.logo(width / 2F - half, top - 29, 18);
        Type.BOLD.draw(title, width / 2F - half + 22, top - 25, 15F, 0xFFFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
