package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StringUtils;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Boss bar, pack display, automatic messages, chat stacking, tints, the debug screen and emotes. */
public class Utilities {
    static final int BOSSBAR = 124;
    static final int PACK = 125;
    static final int AUTO_GG = 126;
    static final int AUTO_TEXT = 127;
    static final int AUTO_FRIEND = 128;
    static final int COMPACT_CHAT = 129;
    static final int DAMAGE_TINT = 130;
    static final int DEBUG = 131;
    static final int DISCORD = 132;
    static final int EMOTES = 133;
    static final int HITBOXES = 134;
    static final int INPUT_FIX = 135;
    static final int ITEMS_2D = 136;
    static final int ITEM_PHYSICS = 137;

    static final String[] EMOTE_NAMES = {"Spin", "Bounce", "Backflip", "Bow"};
    private static final long EMOTE_MILLIS = 2400L;

    static final String[] textMessages = {"gg", "gl hf", "thanks!"};
    static final int[] textKeys = new int[3];

    private static final Pattern REQUEST = Pattern.compile(
            "(?i)friend request from (?:\\[[^\\]]*\\] )?([A-Za-z0-9_]{1,16})|"
                    + "([A-Za-z0-9_]{1,16}) (?:has sent you a friend request|wants to be your friend)");

    final KeyBinding emoteKey = new KeyBinding("Emotes", Keyboard.KEY_G, "Moon Client");
    private static final Minecraft mc = Minecraft.getMinecraft();

    private static int emote = -1;
    private static long emoteStart;
    private static int viewBefore;
    private boolean pushed;

    private long ggAt;
    private long lastGg;
    private long lastText;
    private boolean hadScreen;
    private int ticks;
    private String lastLine = "";
    private int repeats;
    private int lineId = 0x4D4F0000;

    static void load() {
        for (int i = 0; i < 3; i++) {
            textMessages[i] = NovaClient.config.get("options", "Text " + i, textMessages[i]).getString();
            textKeys[i] = NovaClient.config.get("options", "Text key " + i, 0).getInt();
        }
    }

    static void saveTexts() {
        for (int i = 0; i < 3; i++) {
            NovaClient.config.get("options", "Text " + i, "").set(textMessages[i]);
            NovaClient.config.get("options", "Text key " + i, 0).set(textKeys[i]);
        }
        NovaClient.config.save();
    }

    static void play(int which) {
        if (emote < 0) viewBefore = mc.gameSettings.thirdPersonView;
        emote = which;
        emoteStart = Minecraft.getSystemTime();
        // Face the camera so you can watch yourself
        mc.gameSettings.thirdPersonView = 2;
    }

    private static void stopEmote() {
        if (emote < 0) return;
        emote = -1;
        mc.gameSettings.thirdPersonView = viewBefore;
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (emoteKey.isPressed() && NovaClient.enabled[EMOTES]) mc.displayGuiScreen(new EmoteScreen());
        if (!NovaClient.enabled[AUTO_TEXT] || mc.thePlayer == null || !Keyboard.getEventKeyState()
                || Keyboard.isRepeatEvent()) return;
        int key = Keyboard.getEventKey();
        for (int i = 0; i < 3; i++) {
            long now = Minecraft.getSystemTime();
            // A short pause stops a held or mashed key from spamming the server
            if (key != 0 && key == textKeys[i] && !textMessages[i].trim().isEmpty() && now - lastText > 1500) {
                lastText = now;
                mc.thePlayer.sendChatMessage(textMessages[i]);
            }
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.thePlayer == null || mc.theWorld == null) {
            stopEmote();
            ggAt = 0;
            return;
        }
        long now = Minecraft.getSystemTime();
        if (emote >= 0 && (now - emoteStart > EMOTE_MILLIS || mc.thePlayer.moveForward != 0
                || mc.thePlayer.moveStrafing != 0 || mc.thePlayer.hurtTime > 0)) stopEmote();
        if (NovaClient.enabled[HITBOXES] && !mc.getRenderManager().isDebugBoundingBox()) {
            mc.getRenderManager().setDebugBoundingBox(true);
        }
        // Keys still held when a menu closes are picked up again at once
        if (NovaClient.enabled[INPUT_FIX] && hadScreen && mc.currentScreen == null) {
            for (KeyBinding binding : mc.gameSettings.keyBindings) {
                int code = binding.getKeyCode();
                if (code > 0 && code < Keyboard.KEYBOARD_SIZE) {
                    KeyBinding.setKeyBindState(code, Keyboard.isKeyDown(code));
                }
            }
        }
        hadScreen = mc.currentScreen != null;
        if (++ticks % 10 == 0 && NovaClient.enabled[AUTO_GG]) {
            for (String title : Rewards.instance.titles()) {
                String upper = title.toUpperCase();
                if (upper.contains("VICTORY") || upper.contains("GAME OVER") || upper.contains("DEFEAT")
                        || upper.contains("YOU WIN")) gameOver();
            }
        }
        if (ggAt != 0 && now >= ggAt) {
            ggAt = 0;
            mc.thePlayer.sendChatMessage("gg");
        }
    }

    private void gameOver() {
        long now = Minecraft.getSystemTime();
        if (lastGg != 0 && now - lastGg < 60000) return;
        lastGg = now;
        ggAt = now + 1000;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ClientChatReceivedEvent event) {
        if (mc.thePlayer == null || event.type == 2) return;
        String text = StringUtils.stripControlCodes(event.message.getUnformattedText()).trim();
        String lower = text.toLowerCase();
        if (NovaClient.enabled[AUTO_GG] && !text.contains(":")
                && (lower.contains("1st killer") || lower.matches("\\W*(you won|victory|game over)\\b.*"))) gameOver();
        if (NovaClient.enabled[AUTO_FRIEND] && !text.contains(":")) {
            Matcher m = REQUEST.matcher(text);
            if (m.find()) {
                String from = m.group(1) != null ? m.group(1) : m.group(2);
                // Only people you added to your own friends list
                for (String friend : NovaClient.friends()) {
                    if (friend.equalsIgnoreCase(from)) mc.thePlayer.sendChatMessage("/friend accept " + friend);
                }
            }
        }
        if (NovaClient.enabled[COMPACT_CHAT] && !text.isEmpty()) stack(event, text);
    }

    /** The same line again and again becomes one line with a count. */
    private void stack(ClientChatReceivedEvent event, String text) {
        // The time stamp is not part of the message
        String key = text.replaceFirst("^\\[?\\d\\d:\\d\\d(:\\d\\d)?\\]?\\s*", "");
        IChatComponent line = event.message.createCopy();
        if (key.equals(lastLine)) {
            repeats++;
            line.appendSibling(new ChatComponentText(" \u00a77(x" + repeats + ")"));
        } else {
            lastLine = key;
            repeats = 1;
            lineId++;
        }
        event.setCanceled(true);
        mc.ingameGUI.getChatGUI().printChatMessageWithOptionalDeletion(line, lineId);
    }

    @SubscribeEvent
    public void onBossBar(RenderGameOverlayEvent.Pre event) {
        if (NovaClient.enabled[BOSSBAR] && event.type == RenderGameOverlayEvent.ElementType.BOSSHEALTH) {
            event.setCanceled(true);
        }
    }

    /** Called with the other HUD elements. */
    void hud(NovaClient client) {
        if (NovaClient.enabled[BOSSBAR]) bossBar(client);
        if (NovaClient.enabled[PACK]) pack(client);
    }

    private void bossBar(NovaClient client) {
        boolean editing = mc.currentScreen instanceof NovaHudEditor;
        boolean boss = BossStatus.bossName != null && BossStatus.statusBarTime > 0;
        if (!boss && !editing) return;
        int[] at = NovaClient.pos[BOSSBAR];
        if (at[0] < 0) {
            at[0] = (int) ((new ScaledResolution(mc).getScaledWidth() - 182 * Style.scale(BOSSBAR)) / 2);
            at[1] = 2;
        }
        float health = boss ? BossStatus.healthScale : 0.7F;
        String name = boss ? BossStatus.bossName : "Boss Bar";
        // Vanilla counts this down while it draws the bar, which we replaced
        if (boss) BossStatus.statusBarTime--;
        client.begin(BOSSBAR);
        client.string(BOSSBAR, name, 91 - mc.fontRendererObj.getStringWidth(name) / 2, 0,
                Style.rgb(BOSSBAR, 0xFFFFFF));
        GlStateManager.color(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(Gui.icons);
        Gui gui = new Gui();
        gui.drawTexturedModalRect(0, 10, 0, 74, 182, 5);
        if (health > 0) gui.drawTexturedModalRect(0, 10, 0, 79, (int) (health * 182), 5);
        client.end(BOSSBAR, 182, 15);
    }

    private void pack(NovaClient client) {
        List<ResourcePackRepository.Entry> packs = mc.getResourcePackRepository().getRepositoryEntries();
        ResourcePackRepository.Entry top = packs.isEmpty() ? null : packs.get(packs.size() - 1);
        String name = top == null ? "Default" : top.getResourcePackName().replace(".zip", "");
        int width = mc.fontRendererObj.getStringWidth(name) + (top == null ? 0 : 20);
        client.begin(PACK);
        Style.box(PACK, -3, -3, width + 6, 22);
        if (top != null) {
            GlStateManager.color(1F, 1F, 1F, 1F);
            top.bindTexturePackIcon(mc.getTextureManager());
            Gui.drawModalRectWithCustomSizedTexture(0, 0, 0, 0, 16, 16, 16, 16);
        }
        client.string(PACK, name, top == null ? 0 : 20, 4, Style.rgb(PACK, 0xFFFFFF));
        client.end(PACK, width, 16);
    }

    /** Red round the edges when hurt or nearly dead. */
    @SubscribeEvent
    public void onTint(RenderGameOverlayEvent.Text event) {
        if (!NovaClient.enabled[DAMAGE_TINT] || mc.thePlayer == null || mc.thePlayer.capabilities.isCreativeMode) return;
        float strength = mc.thePlayer.hurtTime / 10F * 0.7F;
        if (mc.thePlayer.getHealth() <= 8) {
            float low = 1F - mc.thePlayer.getHealth() / 10F;
            strength = Math.max(strength, low * (0.75F + 0.25F * MathHelper.sin(Minecraft.getSystemTime() / 180F)));
        }
        if (strength <= 0.01F) return;
        ScaledResolution res = new ScaledResolution(mc);
        float w = res.getScaledWidth();
        float h = res.getScaledHeight();
        float in = h * 0.28F;
        float[][] outer = {{0, 0}, {w, 0}, {w, h}, {0, h}, {0, 0}};
        float[][] inner = {{in, in}, {w - in, in}, {w - in, h - in}, {in, h - in}, {in, in}};
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 5; i++) {
            wr.pos(outer[i][0], outer[i][1], 0).color(200, 0, 0, (int) (210 * Math.min(1F, strength))).endVertex();
            wr.pos(inner[i][0], inner[i][1], 0).color(200, 0, 0, 0).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    /** A short, readable F3 screen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDebug(RenderGameOverlayEvent.Text event) {
        if (!NovaClient.enabled[DEBUG] || !mc.gameSettings.showDebugInfo || mc.thePlayer == null) return;
        BlockPos at = new BlockPos(mc.thePlayer);
        String[] facing = {"South", "West", "North", "East"};
        Runtime r = Runtime.getRuntime();
        event.left.clear();
        event.right.clear();
        event.left.add("FPS: " + Minecraft.getDebugFPS());
        event.left.add(String.format("XYZ: %.1f / %.1f / %.1f", mc.thePlayer.posX, mc.thePlayer.posY,
                mc.thePlayer.posZ));
        event.left.add("Chunk: " + (at.getX() >> 4) + " " + (at.getZ() >> 4));
        event.left.add("Facing: " + facing[MathHelper.floor_double(mc.thePlayer.rotationYaw / 90 + 0.5) & 3]);
        event.left.add("Biome: " + mc.theWorld.getBiomeGenForCoords(at).biomeName);
        event.right.add("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
        event.right.add("Moon Client 1.8.9");
    }

    // Lowest priority, so nothing can cancel the drawing after the matrix is pushed
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beforePlayer(RenderPlayerEvent.Pre event) {
        if (emote < 0 || event.entityPlayer != mc.thePlayer) return;
        float t = Math.min(1F, (Minecraft.getSystemTime() - emoteStart) / (float) EMOTE_MILLIS);
        GlStateManager.pushMatrix();
        pushed = true;
        GlStateManager.translate(event.x, event.y + 0.9, event.z);
        if (emote == 0) {
            GlStateManager.rotate(t * 1440F, 0F, 1F, 0F);
        } else if (emote == 1) {
            double hop = Math.abs(Math.sin(t * Math.PI * 4));
            GlStateManager.translate(0, hop * 0.6, 0);
            GlStateManager.rotate(MathHelper.sin(t * (float) Math.PI * 8) * 10F, 0F, 0F, 1F);
        } else {
            GlStateManager.rotate(-mc.thePlayer.renderYawOffset, 0F, 1F, 0F);
            if (emote == 2) {
                GlStateManager.translate(0, Math.sin(t * Math.PI) * 1.1, 0);
                GlStateManager.rotate(-360F * t, 1F, 0F, 0F);
            } else {
                GlStateManager.translate(0, -0.9, 0);
                GlStateManager.rotate((float) Math.sin(t * Math.PI) * 60F, 1F, 0F, 0F);
                GlStateManager.translate(0, 0.9, 0);
            }
            GlStateManager.rotate(mc.thePlayer.renderYawOffset, 0F, 1F, 0F);
        }
        GlStateManager.translate(-event.x, -event.y - 0.9, -event.z);
    }

    // After the cosmetics are drawn, so they move with you
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void afterPlayer(RenderPlayerEvent.Post event) {
        if (!pushed) return;
        pushed = false;
        GlStateManager.popMatrix();
    }
}
