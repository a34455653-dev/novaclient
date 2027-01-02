package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** Settings for Auto Text (three messages on keys) and the Discord application id. */
public class TextsScreen extends GuiScreen {
    private final GuiScreen parent;
    private final boolean discord;
    private final GuiTextField[] fields = new GuiTextField[3];
    private int waiting = -1;

    TextsScreen(GuiScreen parent, boolean discord) {
        this.parent = parent;
        this.discord = discord;
    }

    private int rows() {
        return discord ? 1 : 3;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        for (int i = 0; i < rows(); i++) {
            String text = fields[i] != null ? fields[i].getText()
                    : discord ? Discord.appId : Utilities.textMessages[i];
            fields[i] = new GuiTextField(i, fontRendererObj, width / 2 - 140, height / 2 - 30 + i * 26, 190, 18);
            fields[i].setMaxStringLength(discord ? 24 : 100);
            fields[i].setText(text);
        }
        rebuild();
    }

    private void rebuild() {
        buttonList.clear();
        for (int i = 0; !discord && i < 3; i++) {
            int key = Utilities.textKeys[i];
            String label = waiting == i ? "Press a key" : key == 0 ? "Set key" : "Key: " + Keyboard.getKeyName(key);
            buttonList.add(new Ui.Button(i, width / 2 + 56, height / 2 - 31 + i * 26, 84, 20, label));
        }
        buttonList.add(new Ui.Button(10, width / 2 - 60, height / 2 + 56, 120, 20, "Done"));
    }

    private void done() {
        if (discord) {
            Discord.setAppId(fields[0].getText());
        } else {
            for (int i = 0; i < 3; i++) Utilities.textMessages[i] = fields[i].getText();
            Utilities.saveTexts();
        }
        mc.displayGuiScreen(parent);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 10) {
            done();
            return;
        }
        waiting = button.id;
        rebuild();
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (waiting >= 0) {
            // Escape clears the key
            Utilities.textKeys[waiting] = key == Keyboard.KEY_ESCAPE ? 0 : key;
            waiting = -1;
            rebuild();
        } else if (key == Keyboard.KEY_ESCAPE) {
            done();
        } else {
            for (int i = 0; i < rows(); i++) fields[i].textboxKeyTyped(c, key);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        for (int i = 0; i < rows(); i++) fields[i].mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xC0000000);
        Ui.round(width / 2 - 154, height / 2 - 66, 308, 150, 10, Ui.bg());
        Type.BOLD.centered(discord ? "Discord application ID" : "Auto Text", width / 2F, height / 2F - 56, 11F,
                0xFFFFFFFF);
        for (int i = 0; i < rows(); i++) fields[i].drawTextBox();
        if (discord) {
            Type.REGULAR.centered("Make an app named Moon Client at discord.com/developers,", width / 2F,
                    height / 2F + 2, 8F, 0xFFBBBBCC);
            Type.REGULAR.centered("then paste its Application ID here. Windows only.", width / 2F, height / 2F + 13,
                    8F, 0xFFBBBBCC);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
