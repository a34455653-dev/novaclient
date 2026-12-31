package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Every setting for one module. Left click steps forward, right click steps back. */
public class StyleScreen extends GuiScreen {
    private interface Step {
        void by(int direction);
    }

    private final GuiScreen parent;
    private final int module;
    private final List<Supplier<String>> labels = new ArrayList<Supplier<String>>();
    private final List<Step> steps = new ArrayList<Step>();
    private int top;

    StyleScreen(GuiScreen parent, int module) {
        this.parent = parent;
        this.module = module;
    }

    private static int cycle(int value, int direction, int count) {
        return (value + direction + count) % count;
    }

    private void row(Supplier<String> label, Step step) {
        labels.add(label);
        steps.add(step);
    }

    private void pick(String name, String[] values, int[] target) {
        row(() -> name + ": " + values[target[module]], d -> target[module] = cycle(target[module], d, values.length));
    }

    private void flag(String name, boolean[] target) {
        row(() -> name + ": " + (target[module] ? "On" : "Off"), d -> target[module] = !target[module]);
    }

    private void rows() {
        labels.clear();
        steps.clear();
        row(() -> "Enabled: " + (NovaClient.enabled[module] ? "Yes" : "No"), d -> NovaClient.toggle(module));
        boolean hud = Style.isHud(module);
        boolean cosmetic = Style.isCosmetic(module);
        if (hud || cosmetic) {
            row(() -> "Size: " + (int) (Style.scale(module) * 100) + "%",
                    d -> Style.size[module] = cycle(Style.size[module], d, Style.SIZES.length));
        }
        if (hud || cosmetic || module == 36 || module == 37) pick("Color", Style.COLORS, Style.color);
        if (cosmetic) {
            pick("Particle shape", Style.PARTICLE_SHAPES, Style.particle);
            row(() -> "Animation speed: " + Style.SPEEDS[Style.speed[module]] + "x",
                    d -> Style.speed[module] = cycle(Style.speed[module], d, Style.SPEEDS.length));
        }
        if (hud && module != 24) {
            pick("Shape", Style.SHAPES, Style.shape);
            pick("Background", Style.BACKGROUNDS, Style.background);
            flag("Text shadow", Style.shadow);
        }
        if (hud) flag("Outline", Style.outline);
        if (module == 2) {
            row(() -> "Key size: " + new String[]{"Small", "Normal", "Large"}[NovaClient.keySize], d -> {
                NovaClient.keySize = cycle(NovaClient.keySize, d, 3);
                NovaClient.saveOption("Key size", NovaClient.keySize);
            });
            row(() -> "Mouse keys: " + (NovaClient.mouseKeys ? "On" : "Off"),
                    d -> NovaClient.saveOption("Mouse keys", NovaClient.mouseKeys = !NovaClient.mouseKeys));
            row(() -> "Space key: " + (NovaClient.spaceKey ? "On" : "Off"),
                    d -> NovaClient.saveOption("Space key", NovaClient.spaceKey = !NovaClient.spaceKey));
        }
        if (module == 5) {
            row(() -> "Ping style: " + Ping.STYLES[Ping.style], d -> {
                Ping.style = cycle(Ping.style, d, Ping.STYLES.length);
                NovaClient.saveOption("Ping style", Ping.style);
            });
        }
        if (module == 6) row(() -> "Strength: " + NovaClient.BLUR_LEVELS[NovaClient.blur], d -> NovaClient.nextBlurLevel());
        if (module == 8) {
            row(() -> "Zoom level: " + NovaClient.ZOOM_NAMES[NovaClient.zoomLevel], d -> {
                NovaClient.zoomLevel = cycle(NovaClient.zoomLevel, d, NovaClient.ZOOM_NAMES.length);
                NovaClient.saveOption("Zoom level", NovaClient.zoomLevel);
            });
        }
        if (module == 24) {
            row(() -> "Score numbers: " + (NovaClient.scoreNumbers ? "On" : "Off"),
                    d -> NovaClient.saveOption("Score numbers", NovaClient.scoreNumbers = !NovaClient.scoreNumbers));
        }
        if (module == 36) {
            row(() -> "Shape: " + Pvp.CROSSHAIRS[Pvp.crosshair], d -> {
                Pvp.crosshair = cycle(Pvp.crosshair, d, Pvp.CROSSHAIRS.length);
                NovaClient.saveOption("Crosshair", Pvp.crosshair);
            });
        }
        if (module == 39) {
            row(() -> "Tag box: " + (Visuals.tagBackground ? "On" : "Off"),
                    d -> NovaClient.saveOption("Tag background", Visuals.tagBackground = !Visuals.tagBackground));
        }
        if (module == 40) {
            row(() -> "Particle: " + Pvp.PARTICLES[Pvp.particle], d -> {
                Pvp.particle = cycle(Pvp.particle, d, Pvp.PARTICLES.length);
                NovaClient.saveOption("Particle", Pvp.particle);
            });
        }
        if (module == 26) {
            row(() -> "Scene: " + NovaClient.TITLES[NovaClient.titleStyle], d -> {
                NovaClient.titleStyle = cycle(NovaClient.titleStyle, d, NovaClient.TITLES.length);
                NovaClient.saveOption("Start screen", NovaClient.titleStyle);
            });
        }
        if (module == 31) {
            row(() -> "Mob range: " + Extras.MOB_DISTANCES[Extras.mobDistance], d -> {
                Extras.mobDistance = cycle(Extras.mobDistance, d, Extras.MOB_DISTANCES.length);
                NovaClient.saveOption("Mob range", Extras.mobDistance);
            });
        }
    }

    @Override
    public void initGui() {
        rows();
        buttonList.clear();
        int columns = labels.size() > 6 ? 2 : 1;
        int lines = (labels.size() + columns - 1) / columns;
        top = height / 2 - (lines * 22 + 50) / 2;
        for (int i = 0; i < labels.size(); i++) {
            int x = width / 2 - (columns == 2 ? 152 : 75) + (i % columns) * 154;
            buttonList.add(new Ui.Button(i, x, top + 22 + (i / columns) * 22, 150, 20, labels.get(i).get()));
        }
        buttonList.add(new Ui.Button(-1, width / 2 - 75, top + 26 + lines * 22, 150, 20, "Back"));
    }

    private void apply(int row, int direction) {
        steps.get(row).by(direction);
        Style.save(module);
        initGui();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id < 0) mc.displayGuiScreen(parent);
        else apply(button.id, 1);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        if (button == 1) {
            for (GuiButton b : new ArrayList<GuiButton>(buttonList)) {
                if (b.id >= 0 && NovaMenu.inside(x, y, b.xPosition, b.yPosition, b.width, b.height)) {
                    apply(b.id, -1);
                    return;
                }
            }
        }
        super.mouseClicked(x, y, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        int lines = buttonList.size() > 7 ? (buttonList.size()) / 2 : buttonList.size() - 1;
        int w = buttonList.size() > 7 ? 322 : 180;
        Ui.round(width / 2 - w / 2, top, w, lines * 22 + 52, 10, Ui.bg());
        drawCenteredString(fontRendererObj, NovaClient.NAMES[module], width / 2, top + 8, NovaClient.accentColor());
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
