package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** Skin file, friend group code and who has been found. */
public class SyncScreen extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField codeField;

    SyncScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int x = width / 2 - 100;
        codeField = new GuiTextField(0, fontRendererObj, x, 46, 200, 16);
        codeField.setMaxStringLength(24);
        codeField.setText(Sync.code);
        buttonList.clear();
        buttonList.add(new Ui.Button(1, x, 68, 200, 18, ""));
        buttonList.add(new Ui.Button(2, x, 90, 98, 18, ""));
        buttonList.add(new Ui.Button(3, x + 102, 90, 98, 18, "Reload skin"));
        buttonList.add(new Ui.Button(4, x, 112, 200, 18, "Open folder (put skin.png here)"));
        buttonList.add(new Ui.Button(5, x + 204, 45, 70, 18, "New code"));
        buttonList.add(new Ui.Button(0, x + 40, height - 26, 120, 20, "Done"));
        labels();
    }

    private void labels() {
        ((GuiButton) buttonList.get(0)).displayString = "Share with SEclient players: " + (Sync.enabled ? "ON" : "OFF");
        ((GuiButton) buttonList.get(1)).displayString = "Arms: " + (Sync.slim ? "Slim" : "Wide");
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) NovaClient.saveOption("Sync", Sync.enabled = !Sync.enabled);
        if (button.id == 2) NovaClient.saveOption("Slim skin", Sync.slim = !Sync.slim);
        if (button.id == 3) Sync.reloadFiles();
        if (button.id == 4) Sys.openURL(Capes.folder().toURI().toString());
        if (button.id == 5) {
            // A random code is much harder to guess than a word
            String letters = "abcdefghjkmnpqrstuvwxyz23456789";
            java.security.SecureRandom random = new java.security.SecureRandom();
            StringBuilder made = new StringBuilder();
            for (int i = 0; i < 10; i++) made.append(letters.charAt(random.nextInt(letters.length())));
            codeField.setText(made.toString());
            Sync.setCode(made.toString());
        }
        if (button.id == 0) mc.displayGuiScreen(parent);
        labels();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (!Sync.clean(codeField.getText()).equals(Sync.code)) Sync.setCode(codeField.getText());
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (!codeField.textboxKeyTyped(c, key)) super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        codeField.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xD0000000);
        drawCenteredString(fontRendererObj, "Skins & Sync", width / 2, 12, NovaClient.accentColor());
        drawCenteredString(fontRendererObj, "Group code (you and your friend type the same)", width / 2, 33, 0xAAAAAA);
        codeField.drawTextBox();
        drawCenteredString(fontRendererObj, Sync.hasSkin() ? "Your skin is loaded" : "No skin.png or skin1/2/3.png found (64x64)",
                width / 2, 136, Sync.hasSkin() ? 0x55DD77 : 0xDDAA55);
        drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(Sync.status, width - 20), width / 2, 148,
                0xAAAAAA);
        StringBuilder found = new StringBuilder();
        for (String name : Sync.players.keySet()) found.append(found.length() == 0 ? "" : ", ").append(name);
        drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(
                "Found: " + (found.length() == 0 ? "nobody yet" : found.toString()), width - 20), width / 2, 160,
                0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
