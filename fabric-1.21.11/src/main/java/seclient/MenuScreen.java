package seclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

class MenuScreen extends Screen {
    MenuScreen() {
        super(Component.literal("SEclient"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < Config.NAMES.length; i++) {
            int module = i;
            addRenderableWidget(Button.builder(label(module), button -> {
                Config.toggle(module);
                button.setMessage(label(module));
            }).bounds(width / 2 - 155 + (i % 2) * 157, height / 2 - 60 + (i / 2) * 24, 153, 20).build());
        }
    }

    private Component label(int i) {
        return Component.literal(Config.NAMES[i] + ": " + (Config.on(i) ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 78, 0xFF9B7CFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
