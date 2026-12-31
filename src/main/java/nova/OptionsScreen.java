package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiCustomizeSkin;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenOptionsSounds;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.gui.ScreenChatOptions;
import net.minecraft.client.settings.GameSettings;

import java.io.IOException;

/** Minecraft settings: the common sliders up front, the other pages one click away. */
public class OptionsScreen extends GuiScreen {
    private static final String[] PAGES = {"Video", "Controls", "Sounds", "Chat", "Skin", "Resource Packs",
            "Language", "More"};
    private static final String[] SLIDERS = {"FOV", "Sensitivity", "Max FPS", "Render Distance", "Brightness"};
    private static final float[][] RANGES = {{30, 110, 1}, {0, 200, 1}, {30, 260, 10}, {2, 16, 1}, {0, 100, 1}};

    private final GuiScreen parent;
    private int top;
    private int dragging = -1;

    OptionsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        top = Math.max(24, height / 2 - 108);
        for (int i = 0; i < PAGES.length; i++) {
            buttonList.add(new Ui.Button(i, width / 2 - 154 + (i % 4) * 78, top + 122 + (i / 4) * 22, 74, 18, PAGES[i]));
        }
        buttonList.add(new Ui.Button(20, width / 2 - 154, top + 168, 150, 18, "GUI Scale: "
                + new String[]{"Auto", "Small", "Normal", "Large"}[mc.gameSettings.guiScale & 3]));
        buttonList.add(new Ui.Button(21, width / 2 + 4, top + 168, 150, 18, "Done"));
    }

    private float value(int i) {
        GameSettings s = mc.gameSettings;
        if (i == 0) return s.fovSetting;
        if (i == 1) return s.mouseSensitivity * 200F;
        if (i == 2) return s.limitFramerate;
        if (i == 3) return s.renderDistanceChunks;
        return Math.min(100F, s.gammaSetting * 100F);
    }

    private void set(int i, float v) {
        GameSettings s = mc.gameSettings;
        if (i == 0) s.fovSetting = v;
        else if (i == 1) s.mouseSensitivity = v / 200F;
        else if (i == 2) s.limitFramerate = (int) v;
        else if (i == 3) s.renderDistanceChunks = (int) v;
        else s.gammaSetting = v / 100F;
    }

    private String text(int i) {
        int v = Math.round(value(i));
        if (i == 1 || i == 4) return v + "%";
        if (i == 2 && v >= 260) return "Unlimited";
        return String.valueOf(v);
    }

    private void drag(int mouseX) {
        float[] range = RANGES[dragging];
        float part = Math.max(0F, Math.min(1F, (mouseX - (width / 2 - 40)) / 180F));
        float v = range[0] + Math.round(part * (range[1] - range[0]) / range[2]) * range[2];
        set(dragging, v);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xA0000000);
        Ui.round(width / 2 - 166, top - 20, 332, 214, 9, Ui.bg());
        drawCenteredString(fontRendererObj, "Settings", width / 2, top - 12, 0xFFFFFF);
        int accent = NovaClient.accentColor();
        for (int i = 0; i < SLIDERS.length; i++) {
            int y = top + 6 + i * 22;
            Ui.round(width / 2 - 154, y, 308, 19, 4, Ui.card());
            drawString(fontRendererObj, SLIDERS[i], width / 2 - 146, y + 6, 0xFFFFFF);
            float part = Math.max(0F, Math.min(1F, (value(i) - RANGES[i][0]) / (RANGES[i][1] - RANGES[i][0])));
            Ui.round(width / 2 - 40, y + 8, 180, 3, 1.5F, 0xFF3A3A46);
            Ui.round(width / 2 - 40, y + 8, Math.max(3F, 180 * part), 3, 1.5F, accent);
            Ui.round(width / 2 - 44 + 180 * part, y + 5, 8, 9, 3, 0xFFFFFFFF);
            drawString(fontRendererObj, text(i), width / 2 - 48 - fontRendererObj.getStringWidth(text(i)), y + 6,
                    0xAAAAAA);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        for (int i = 0; i < SLIDERS.length; i++) {
            if (button == 0 && NovaMenu.inside(x, y, width / 2 - 46, top + 6 + i * 22, 192, 19)) {
                dragging = i;
                drag(x);
            }
        }
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long time) {
        if (dragging >= 0) drag(x);
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        super.mouseReleased(x, y, button);
        // Reloading chunks is slow, so it waits until the slider is let go
        if (dragging == 3 && mc.theWorld != null) mc.renderGlobal.loadRenderers();
        if (dragging >= 0) mc.gameSettings.saveOptions();
        dragging = -1;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        GameSettings s = mc.gameSettings;
        int id = button.id;
        s.saveOptions();
        if (id == 0) mc.displayGuiScreen(new GuiVideoSettings(this, s));
        else if (id == 1) mc.displayGuiScreen(new GuiControls(this, s));
        else if (id == 2) mc.displayGuiScreen(new GuiScreenOptionsSounds(this, s));
        else if (id == 3) mc.displayGuiScreen(new ScreenChatOptions(this, s));
        else if (id == 4) mc.displayGuiScreen(new GuiCustomizeSkin(this));
        else if (id == 5) mc.displayGuiScreen(new GuiScreenResourcePacks(this));
        else if (id == 6) mc.displayGuiScreen(new GuiLanguage(this, s, mc.getLanguageManager()));
        else if (id == 7) {
            // Difficulty, snooper and anything other mods add
            Menus.vanillaOnce = true;
            mc.displayGuiScreen(new GuiOptions(this, s));
        } else if (id == 20) {
            s.guiScale = (s.guiScale + 1) & 3;
            s.saveOptions();
            mc.displayGuiScreen(this);
        } else {
            mc.displayGuiScreen(parent);
            if (parent == null) mc.setIngameFocus();
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key != 1) return;
        mc.gameSettings.saveOptions();
        mc.displayGuiScreen(parent);
        if (parent == null) mc.setIngameFocus();
    }
}
