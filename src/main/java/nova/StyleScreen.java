package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Every setting for one module: switches on the left (right click steps back),
 * size slider and colour wheel on the right.
 */
public class StyleScreen extends GuiScreen {
    private interface Step {
        void by(int direction);
    }

    private final GuiScreen parent;
    private final int module;
    private final List<Supplier<String>> labels = new ArrayList<Supplier<String>>();
    private final List<Step> steps = new ArrayList<Step>();
    private static final int RADIUS = 38;
    private int top;
    private int panelLeft;
    private int panelWidth;
    private int panelHeight;
    // 0 nothing, 1 size, 2 wheel, 3 brightness
    private int dragging;
    private float hue;
    private float saturation;
    private float brightness = 1F;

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
            row(() -> "Scene: " + Themes.NAMES[NovaClient.titleStyle], d -> {
                NovaClient.titleStyle = cycle(NovaClient.titleStyle, d, Themes.NAMES.length);
                NovaClient.saveOption("Start screen", NovaClient.titleStyle);
            });
        }
        if (module == Utilities.AUTO_TEXT) {
            row(() -> "Messages and keys", d -> mc.displayGuiScreen(new TextsScreen(this, false)));
        }
        if (module == Utilities.DISCORD) {
            row(() -> "Application ID", d -> mc.displayGuiScreen(new TextsScreen(this, true)));
        }
        if (module == 31) {
            row(() -> "Mob range: " + Extras.MOB_DISTANCES[Extras.mobDistance], d -> {
                Extras.mobDistance = cycle(Extras.mobDistance, d, Extras.MOB_DISTANCES.length);
                NovaClient.saveOption("Mob range", Extras.mobDistance);
            });
        }
    }

    private boolean hasSize() {
        return Style.isHud(module) || Style.isCosmetic(module);
    }

    private boolean hasColor() {
        return hasSize() || module == 36 || module == 37 || (module != Rewards.CONFETTI
                && (Rewards.contains(Rewards.HITS, module) || Rewards.contains(Rewards.KILLS_FX, module)));
    }

    private int rightX() {
        return panelLeft + 172;
    }

    private int wheelX() {
        return rightX() + 45;
    }

    private int wheelY() {
        return top + (hasSize() ? 100 : 74);
    }

    @Override
    public void initGui() {
        rows();
        buttonList.clear();
        panelWidth = hasColor() ? 326 : 172;
        panelHeight = Math.max(labels.size() * 20, hasColor() ? 166 : 0) + 56;
        panelLeft = width / 2 - panelWidth / 2;
        top = Math.max(4, height / 2 - panelHeight / 2);
        for (int i = 0; i < labels.size(); i++) {
            buttonList.add(new Ui.Button(i, panelLeft + 8, top + 24 + i * 20, 156, 18, labels.get(i).get()));
        }
        if (hasColor()) {
            buttonList.add(new Ui.Button(-2, rightX() + 96, wheelY() - 20, 50, 18, "Default"));
            buttonList.add(new Ui.Button(-3, rightX() + 96, wheelY() + 2, 50, 18, "Rainbow"));
        }
        buttonList.add(new Ui.Button(-1, width / 2 - 60, top + panelHeight - 26, 120, 20, "Done"));
        if (Style.color[module] >= 0) {
            int c = Style.color[module];
            float[] hsb = java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null);
            // Black has no hue of its own, so keep the marker where it was
            if (hsb[2] > 0) {
                hue = hsb[0];
                saturation = hsb[1];
            }
            brightness = hsb[2];
        }
    }

    private void apply(int row, int direction) {
        steps.get(row).by(direction);
        Style.save(module);
        initGui();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == -1) mc.displayGuiScreen(parent);
        else if (button.id == -2 || button.id == -3) {
            Style.color[module] = button.id == -2 ? Style.DEFAULT : Style.RAINBOW;
            Style.save(module);
        } else apply(button.id, 1);
    }

    private void drag(int x, int y) {
        if (dragging == 1) {
            float part = Math.max(0F, Math.min(1F, (x - rightX()) / 146F));
            Style.size[module] = Style.clampSize(50 + Math.round(part * 150));
            return;
        }
        if (dragging == 2) {
            float dx = x - wheelX();
            float dy = y - wheelY();
            hue = (float) (Math.atan2(dy, dx) / (Math.PI * 2));
            if (hue < 0) hue += 1F;
            saturation = Math.min(1F, (float) Math.sqrt(dx * dx + dy * dy) / RADIUS);
            if (brightness < 0.1F) brightness = 1F;
        } else {
            brightness = Math.max(0F, Math.min(1F, (x - rightX()) / 146F));
        }
        Style.color[module] = java.awt.Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF;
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
        if (button == 0) {
            if (hasSize() && NovaMenu.inside(x, y, rightX() - 4, top + 34, 154, 14)) dragging = 1;
            else if (hasColor() && Math.hypot(x - wheelX(), y - wheelY()) <= RADIUS + 2) dragging = 2;
            else if (hasColor() && NovaMenu.inside(x, y, rightX() - 4, wheelY() + RADIUS + 6, 154, 14)) dragging = 3;
            if (dragging != 0) {
                drag(x, y);
                return;
            }
        }
        super.mouseClicked(x, y, button);
    }

    @Override
    protected void mouseClickMove(int x, int y, int button, long time) {
        if (dragging != 0) drag(x, y);
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        super.mouseReleased(x, y, button);
        // Saved once when the drag ends, not on every movement
        if (dragging != 0) Style.save(module);
        dragging = 0;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        Ui.round(panelLeft, top, panelWidth, panelHeight, 10, Ui.bg());
        drawCenteredString(fontRendererObj, NovaClient.NAMES[module], width / 2, top + 8, NovaClient.accentColor());
        int accent = NovaClient.accentColor();
        if (hasSize()) {
            drawString(fontRendererObj, "Size: " + Style.size[module] + "%", rightX(), top + 26, 0xFFFFFF);
            float part = (Style.size[module] - 50) / 150F;
            Ui.round(rightX(), top + 39, 146, 4, 2, 0xFF3A3A46);
            Ui.round(rightX(), top + 39, Math.max(4F, 146 * part), 4, 2, accent);
            Ui.round(rightX() + 146 * part - 4, top + 36, 8, 10, 3, 0xFFFFFFFF);
        }
        if (hasColor()) {
            wheel(wheelX(), wheelY());
            double angle = hue * Math.PI * 2;
            float mx = wheelX() + (float) Math.cos(angle) * saturation * RADIUS;
            float my = wheelY() + (float) Math.sin(angle) * saturation * RADIUS;
            Ui.round(mx - 4, my - 4, 8, 8, 4, 0xFF000000);
            Ui.round(mx - 3, my - 3, 6, 6, 3,
                    0xFF000000 | java.awt.Color.HSBtoRGB(hue, saturation, brightness));
            int barY = wheelY() + RADIUS + 8;
            int full = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, saturation, 1F);
            for (int i = 0; i < 146; i += 2) {
                drawRect(rightX() + i, barY, rightX() + i + 2, barY + 8,
                        0xFF000000 | java.awt.Color.HSBtoRGB(hue, saturation, i / 144F));
            }
            Ui.round(rightX() + 146 * brightness - 3, barY - 2, 6, 12, 2, 0xFFFFFFFF);
            // Swatch of what is chosen now
            Ui.round(rightX() + 96, wheelY() + 24, 50, 12, 4,
                    0xFF000000 | Style.rgb(module, Style.isCosmetic(module) ? full & 0xFFFFFF : 0xFFFFFF));
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void wheel(int cx, int cy) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        int shade = (int) (255 * brightness);
        wr.pos(cx, cy, 0).color(shade, shade, shade, 255).endVertex();
        for (int i = 0; i <= 60; i++) {
            double angle = i * Math.PI / 30;
            int c = java.awt.Color.HSBtoRGB(i / 60F, 1F, brightness);
            wr.pos(cx + Math.cos(angle) * RADIUS, cy + Math.sin(angle) * RADIUS, 0)
                    .color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
