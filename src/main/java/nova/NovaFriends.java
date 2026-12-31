package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Friends list that uses the current server's /msg and /party commands. */
public class NovaFriends extends GuiScreen {
    private static final int PER_PAGE = 6;

    private final GuiScreen parent;
    private final List<String> friends = new ArrayList<String>();
    private GuiTextField input;
    private int page;

    NovaFriends(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        friends.clear();
        friends.addAll(Arrays.asList(NovaClient.friends()));
        input = new GuiTextField(0, fontRendererObj, width / 2 - 100, 30, 140, 20);
        input.setMaxStringLength(16);
        input.setFocused(true);
        rebuild();
    }

    private void rebuild() {
        buttonList.clear();
        buttonList.add(new Ui.Button(1, width / 2 + 44, 30, 56, 20, "Add"));
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < friends.size(); row++) {
            int y = 56 + row * 22;
            buttonList.add(new Ui.Button(100 + row, width / 2 + 0, y, 44, 20, "Msg"));
            buttonList.add(new Ui.Button(200 + row, width / 2 + 46, y, 60, 20, "Party"));
            buttonList.add(new Ui.Button(300 + row, width / 2 + 108, y, 20, 20, "X"));
        }
        buttonList.add(new Ui.Button(2, width / 2 - 100, height - 28, "Back"));
        buttonList.add(new Ui.Button(3, width / 2 - 154, height - 28, 50, 20, "< Prev"));
        buttonList.add(new Ui.Button(4, width / 2 + 104, height - 28, 50, 20, "Next >"));
    }

    private void add() {
        String name = input.getText().trim();
        if (!name.matches("[A-Za-z0-9_]{1,16}") || friends.contains(name)) return;
        friends.add(name);
        input.setText("");
        save();
    }

    private void save() {
        NovaClient.saveFriends(friends.toArray(new String[0]));
        rebuild();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id == 1) add();
        else if (id == 2) mc.displayGuiScreen(parent);
        else if (id == 3 && page > 0) {
            page--;
            rebuild();
        } else if (id == 4 && (page + 1) * PER_PAGE < friends.size()) {
            page++;
            rebuild();
        } else if (id >= 100) {
            int index = page * PER_PAGE + id % 100;
            String name = friends.get(index);
            if (id >= 300) {
                friends.remove(index);
                save();
            } else if (id >= 200) {
                mc.displayGuiScreen(new GuiChat("/party invite " + name));
            } else {
                mc.displayGuiScreen(new GuiChat("/msg " + name + " "));
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_RETURN) add();
        else if (!input.textboxKeyTyped(c, key)) super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        input.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "Friends", width / 2, 12, 0xFFFFFF);
        input.drawTextBox();
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < friends.size(); row++) {
            String name = friends.get(page * PER_PAGE + row);
            // "Here" means the name is in this server's player list
            boolean here = mc.getNetHandler() != null && mc.getNetHandler().getPlayerInfo(name) != null;
            drawString(fontRendererObj, name, width / 2 - 128, 62 + row * 22, here ? 0x55FF55 : 0xAAAAAA);
        }
        drawCenteredString(fontRendererObj, "Green = on this server", width / 2, height - 40, 0x9999AA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
