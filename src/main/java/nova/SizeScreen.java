package nova;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

/** Two sliders: mod menu size and start screen button size. */
public class SizeScreen extends GuiScreen {
    private static final String[] NAMES = {"Mod menu size", "Start screen button size"};
    private static final int[] MIN = {50, 70};
    private static final int[] MAX = {200, 160};

    private final GuiScreen parent;
    private int dragging = -1;

    SizeScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(new Ui.Button(0, width / 2 - 60, height / 2 + 52, 120, 20, "Done"));
    }

    @Override
    protected void actionPerformed(net.minecraft.client.gui.GuiButton button) {
        mc.displayGuiScreen(parent);
    }

    private static int value(int i) {
        return i == 0 ? NovaClient.menuPercent : NovaClient.buttonPercent;
    }

    private void set(int i, int mouseX) {
        float part = Math.max(0F, Math.min(1F, (mouseX - (width / 2 - 100)) / 200F));
        int value = Math.round((MIN[i] + part * (MAX[i] - MIN[i])) / 5F) * 5;
        if (i == 0) NovaClient.menuPercent = value;
        else NovaClient.buttonPercent = value;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        for (int i = 0; i < 2; i++) {
            if (button == 0 && NovaMenu.inside(mouseX, mouseY, width / 2 - 106, height / 2 - 32 + i * 40, 212, 14)) {
                dragging = i;
                set(i, mouseX);
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragging >= 0) set(dragging, mouseX);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (dragging < 0) return;
        dragging = -1;
        NovaClient.saveOption("Menu percent", NovaClient.menuPercent);
        NovaClient.saveOption("Button percent", NovaClient.buttonPercent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xA0000000);
        Ui.round(width / 2 - 124, height / 2 - 78, 248, 158, 10, Ui.bg());
        Type.BOLD.centered("Sizes", width / 2F, height / 2F - 68, 12F, 0xFFFFFFFF);
        for (int i = 0; i < 2; i++) {
            int y = height / 2 - 28 + i * 40;
            float part = (value(i) - MIN[i]) / (float) (MAX[i] - MIN[i]);
            Type.REGULAR.draw(NAMES[i], width / 2 - 100, y - 13, 8.5F, 0xFFCCCCD8);
            Type.REGULAR.right(value(i) + "%", width / 2 + 100, y - 13, 8.5F, 0xFFFFFFFF);
            Ui.round(width / 2 - 100, y, 200, 5, 2.5F, Ui.cardHover());
            Ui.round(width / 2 - 100, y, Math.max(5F, 200 * part), 5, 2.5F, NovaClient.accentColor());
            Ui.round(width / 2 - 105 + 200 * part, y - 2.5F, 10, 10, 5, 0xFFFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
