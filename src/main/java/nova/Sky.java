package nova;

import net.minecraft.client.gui.Gui;

/** Vertical night-sky gradient. */
final class Sky extends Gui {
    static void gradient(int width, int height) {
        new Sky().drawGradientRect(0, 0, width, height, 0xFF070B1F, 0xFF2B4A7A);
    }
}
