package seclient;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;

class Hud implements HudElement {
    private final Deque<Long> left = new ArrayDeque<>();
    private final Deque<Long> right = new ArrayDeque<>();
    private boolean leftDown;
    private boolean rightDown;
    private int y;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        boolean attack = mc.options.keyAttack.isDown();
        boolean use = mc.options.keyUse.isDown();
        if (attack && !leftDown) left.add(System.currentTimeMillis());
        if (use && !rightDown) right.add(System.currentTimeMillis());
        leftDown = attack;
        rightDown = use;

        y = 4;
        if (Config.on(Config.FPS)) line(g, "FPS: " + mc.getFps());
        if (Config.on(Config.CPS)) line(g, "CPS: " + count(left) + " | " + count(right));
        if (Config.on(Config.COORDS)) {
            line(g, String.format("XYZ: %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        }
        if (Config.on(Config.PING) && !mc.hasSingleplayerServer() && mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) line(g, "Ping: " + info.getLatency() + " ms");
        }
        if (Config.on(Config.CLOCK)) line(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (Config.on(Config.KEYS)) keys(g, mc, y + 2);
        if (Config.on(Config.ARMOR)) armor(g, mc, y + 72);
    }

    private void line(GuiGraphics g, String text) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(2, y - 2, 6 + mc.font.width(text), y + 9, 0x66000000);
        g.drawString(mc.font, text, 4, y, 0xFFFFFFFF);
        y += 11;
    }

    private static int count(Deque<Long> clicks) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peek() < cutoff) clicks.poll();
        return clicks.size();
    }

    private void keys(GuiGraphics g, Minecraft mc, int top) {
        key(g, mc.options.keyUp, "W", 26, top, 20);
        key(g, mc.options.keyLeft, "A", 4, top + 22, 20);
        key(g, mc.options.keyDown, "S", 26, top + 22, 20);
        key(g, mc.options.keyRight, "D", 48, top + 22, 20);
        key(g, mc.options.keyJump, "-----", 4, top + 44, 64);
    }

    private void key(GuiGraphics g, KeyMapping bind, String label, int x, int top, int width) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(x, top, x + width, top + 20, bind.isDown() ? 0xCC7C5CFF : 0x77000000);
        g.drawString(mc.font, label, x + (width - mc.font.width(label)) / 2, top + 6, 0xFFFFFFFF);
    }

    private void armor(GuiGraphics g, Minecraft mc, int top) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int row = 0;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            g.renderItem(stack, 4, top + row * 18);
            g.renderItemDecorations(mc.font, stack, 4, top + row * 18);
            row++;
        }
    }
}
