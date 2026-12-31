package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class WaypointScreen extends GuiScreen {
    private static final int PER_PAGE = 6;
    private final GuiScreen parent;
    private final List<String> shown = new ArrayList<String>();
    private GuiTextField input;
    private int page;

    WaypointScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        input = new GuiTextField(0, fontRendererObj, width / 2 - 100, 30, 130, 20);
        input.setMaxStringLength(20);
        input.setFocused(true);
        rebuild();
    }

    private void rebuild() {
        shown.clear();
        for (String entry : Waypoints.all()) {
            if (entry.startsWith(Waypoints.here())) shown.add(entry);
        }
        buttonList.clear();
        buttonList.add(new Ui.Button(1, width / 2 + 34, 30, 66, 20, "Add here"));
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < shown.size(); row++) {
            buttonList.add(new Ui.Button(100 + row, width / 2 + 108, 56 + row * 22, 20, 20, "X"));
        }
        buttonList.add(new Ui.Button(2, width / 2 - 100, height - 28, "Back"));
        buttonList.add(new Ui.Button(3, width / 2 - 154, height - 28, 50, 20, "< Prev"));
        buttonList.add(new Ui.Button(4, width / 2 + 104, height - 28, 50, 20, "Next >"));
    }

    private void add() {
        String name = input.getText().trim().replace('|', ' ');
        if (name.isEmpty()) name = "Waypoint";
        List<String> list = Waypoints.all();
        list.add(Waypoints.here() + (int) Math.floor(mc.thePlayer.posX) + "|" + (int) Math.floor(mc.thePlayer.posY)
                + "|" + (int) Math.floor(mc.thePlayer.posZ) + "|" + name);
        Waypoints.save(list);
        input.setText("");
        rebuild();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) add();
        else if (button.id == 2) mc.displayGuiScreen(parent);
        else if (button.id == 3 && page > 0) {
            page--;
            rebuild();
        } else if (button.id == 4 && (page + 1) * PER_PAGE < shown.size()) {
            page++;
            rebuild();
        } else if (button.id >= 100) {
            List<String> list = Waypoints.all();
            list.remove(shown.get(page * PER_PAGE + button.id - 100));
            Waypoints.save(list);
            rebuild();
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
        drawCenteredString(fontRendererObj, "Waypoints", width / 2, 12, 0xFFFFFF);
        input.drawTextBox();
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < shown.size(); row++) {
            String[] p = shown.get(page * PER_PAGE + row).split("\\|", 6);
            if (p.length < 6) continue;
            drawString(fontRendererObj, p[5] + "  (" + p[2] + ", " + p[3] + ", " + p[4] + ")",
                    width / 2 - 128, 62 + row * 22, 0xFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
