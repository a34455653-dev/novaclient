package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.StringUtils;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Counts quest progress, draws the hit and kill effects (only you see them) and holds the chat key. */
public class Rewards {
    static final int RIPPLE = 91;
    static final int LIGHTNING = 92;
    static final int SOUL = 93;
    static final int CONFETTI = 94;
    /** Effects for hitting, and for killing; one of each can be on. */
    static final int[] HITS = {RIPPLE, 99, 100, 101, 102, 121};
    static final int[] KILLS_FX = {LIGHTNING, SOUL, CONFETTI, 103, 104, 105, 106, 122, 123};

    static boolean contains(int[] group, int module) {
        for (int i : group) {
            if (i == module) return true;
        }
        return false;
    }

    final KeyBinding chatKey = new KeyBinding("Friends chat", Keyboard.KEY_K, "Moon Client");
    private final Minecraft mc = Minecraft.getMinecraft();

    private static final class Effect {
        final int kind;
        final double x, y, z;
        final long born = Minecraft.getSystemTime();

        Effect(int kind, double x, double y, double z) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private final List<Effect> effects = new ArrayList<Effect>();
    /** Things hit in the last few seconds, to notice when one of them dies. */
    private final Map<Entity, Long> targets = new HashMap<Entity, Long>();
    private int ticks;
    private long lastWin;
    private String lastTitle = "";
    private final List<String> recent = new ArrayList<String>();
    static Rewards instance;
    private String lastKill = "";
    private long lastKillAt;

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (chatKey.isPressed()) mc.displayGuiScreen(new NovaFriends(null));
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (mc.thePlayer == null || !event.entityPlayer.getUniqueID().equals(mc.thePlayer.getUniqueID())) return;
        Entity target = event.target;
        if (!(target instanceof EntityLivingBase)) return;
        targets.put(target, Minecraft.getSystemTime());
        for (int kind : HITS) {
            if (NovaClient.enabled[kind]) {
                effects.add(new Effect(kind, target.posX, target.posY + target.height * 0.65, target.posZ));
            }
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) {
            if (mc.theWorld == null) {
                targets.clear();
                effects.clear();
            }
            return;
        }
        if (++ticks % 1200 == 0) Shop.count(Shop.MINUTES);
        if (ticks % 10 == 0) {
            checkTitle();
            checkSidebar();
        }
        long now = Minecraft.getSystemTime();
        for (Iterator<Map.Entry<Entity, Long>> it = targets.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Entity, Long> entry = it.next();
            EntityLivingBase target = (EntityLivingBase) entry.getKey();
            if (target.getHealth() <= 0 || target.deathTime > 0) {
                for (int kind : KILLS_FX) {
                    if (NovaClient.enabled[kind]) effects.add(new Effect(kind, target.posX, target.posY, target.posZ));
                }
                it.remove();
            } else if (now - entry.getValue() > 4000) {
                it.remove();
            }
        }
    }

    /** The big title and subtitle on screen. Found by type, so it works with any name mapping. */
    private List<String> titles() {
        List<String> out = new ArrayList<String>();
        for (Field field : GuiIngame.class.getDeclaredFields()) {
            if (field.getType() != String.class || Modifier.isStatic(field.getModifiers())) continue;
            try {
                field.setAccessible(true);
                String text = (String) field.get(mc.ingameGUI);
                if (text != null) out.add(StringUtils.stripControlCodes(text).trim());
            } catch (IllegalAccessException ignored) {
                // The other checks still work
            }
        }
        return out;
    }

    /** BedWars servers usually announce a win with a big title. */
    private void checkTitle() {
        for (String text : titles()) {
            if (text.isEmpty()) continue;
            lastTitle = text;
            String upper = text.toUpperCase();
            if (upper.contains("VICTORY") || upper.contains("YOU WIN") || upper.contains("YOU WON")
                    || upper.matches("\\W*WINNERS?\\W*")) {
                win();
            }
        }
    }

    private List<String> sidebar() {
        List<String> out = new ArrayList<String>();
        Scoreboard board = mc.theWorld.getScoreboard();
        ScoreObjective objective = board.getObjectiveInDisplaySlot(1);
        if (objective == null) return out;
        out.add(StringUtils.stripControlCodes(objective.getDisplayName()));
        for (Score score : board.getSortedScores(objective)) {
            String name = score.getPlayerName();
            ScorePlayerTeam team = board.getPlayersTeam(name);
            out.add(StringUtils.stripControlCodes(ScorePlayerTeam.formatPlayerName(team, name)));
        }
        return out;
    }

    /** Also a win: a BedWars team list where every team but yours is crossed out. */
    private void checkSidebar() {
        List<String> lines = sidebar();
        if (lines.isEmpty() || !lines.get(0).toUpperCase().replace(" ", "").contains("BEDWARS")) return;
        boolean mine = false;
        int others = 0;
        int beaten = 0;
        for (String line : lines) {
            String upper = line.toUpperCase();
            if (!upper.matches(".*\\b(RED|BLUE|GREEN|YELLOW|AQUA|WHITE|PINK|GRAY|GREY)\\b.*:.*")) continue;
            boolean out = upper.matches(".*[\u2717\u2718\u2715\u2716\u274c].*") || upper.matches(".*:\\s*X\\b.*");
            if (upper.contains("YOU")) {
                mine = !out;
            } else {
                others++;
                if (out) beaten++;
            }
        }
        if (mine && others > 0 && beaten == others) win();
    }

    private void win() {
        long now = Minecraft.getSystemTime();
        // The title stays up for a while, so count one win a minute at most
        if (lastWin != 0 && now - lastWin < 60000) return;
        lastWin = now;
        Shop.count(Shop.WINS);
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (mc.thePlayer == null || event.type == 2) return;
        String text = StringUtils.stripControlCodes(event.message.getUnformattedText()).trim();
        if (text.startsWith("[Moon")) return;
        String name = mc.thePlayer.getName();
        String lower = text.toLowerCase();
        // A list of winners with your name in it
        if (lower.matches("(winners?|winning team)\\b.*") && lower.contains(name.toLowerCase())) win();
        // Lines with a colon are players talking, not the server announcing
        if (text.contains(":")) return;
        if (!text.isEmpty()) {
            recent.add(text);
            if (recent.size() > 8) recent.remove(0);
        }
        if (lower.matches("\\W*(victory|you win|you won|your team (has )?won)\\b.*")
                || lower.matches("\\+.*\\((win|victory)\\)")) win();
        if (!text.matches(".*\\bby " + name + "\\b.*") || text.startsWith(name)) return;
        long now = Minecraft.getSystemTime();
        if (text.equals(lastKill) && now - lastKillAt < 3000) return;
        lastKill = text;
        lastKillAt = now;
        Shop.count(Shop.KILLS);
    }

    /** "/se debug": shows what the server displayed, to fix a quest that does not count. */
    void debug() {
        if (mc.thePlayer == null) return;
        List<String> out = new ArrayList<String>();
        out.add("Last title: " + lastTitle);
        for (String line : sidebar()) out.add("Side: " + line);
        for (String line : recent) out.add("Chat: " + line);
        StringBuilder all = new StringBuilder();
        for (String line : out) {
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a77" + line));
            all.append(line).append('\n');
        }
        net.minecraft.client.gui.GuiScreen.setClipboardString(all.toString());
        mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7d[Moon Client]\u00a7r Copied: you can paste it."));
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent event) {
        Entity view = mc.getRenderViewEntity();
        if (view == null || effects.isEmpty()) return;
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.depthMask(false);
        GL11.glLineWidth(2.5F);
        long now = Minecraft.getSystemTime();
        for (Iterator<Effect> it = effects.iterator(); it.hasNext(); ) {
            Effect e = it.next();
            float life = (now - e.born) / (contains(HITS, e.kind) ? 450F : e.kind >= 103 ? 1800F : 1400F);
            if (life >= 1F) {
                it.remove();
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(e.x - px, e.y - py, e.z - pz);
            if (e.kind == RIPPLE) ripple(life, Style.rgb(RIPPLE, 0x8FD8FF));
            else if (e.kind == LIGHTNING) lightning(life, Style.rgb(LIGHTNING, 0x9FD0FF), e.born);
            else if (e.kind == SOUL) soul(life, Style.rgb(SOUL, 0x7FFFE0));
            else if (e.kind == CONFETTI) confetti(life);
            else if (e.kind == 99) slashStrike(life, Style.rgb(99, 0x7FD4FF), e.born);
            else if (e.kind == 100) impact(life, Style.rgb(100, 0xFFC830), e.born);
            else if (e.kind == 101) thunderJab(life, Style.rgb(101, 0x6AB0FF), e.born);
            else if (e.kind == 102) petalCut(life, Style.rgb(102, 0xFF80B8), e.born);
            else if (e.kind == 103) bladeStorm(life, Style.rgb(103, 0xFF3048), e.born);
            else if (e.kind == 104) energyBurst(life, Style.rgb(104, 0x40C8FF));
            else if (e.kind == 105) sakura(life, Style.rgb(105, 0xFF8CC0));
            else if (e.kind == 106) vortex(life, Style.rgb(106, 0x9A30E0));
            else if (e.kind == 121) words(life, Style.rgb(121, 0xFFD020), e.born);
            else if (e.kind == 122) ascension(life, Style.rgb(122, 0x30D8A0));
            else torii(life, Style.rgb(123, 0xE0301E));
            GlStateManager.popMatrix();
        }
        GL11.glLineWidth(1F);
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static void point(WorldRenderer wr, double x, double y, double z, int color, float alpha) {
        wr.pos(x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255,
                (int) (255 * Math.max(0F, Math.min(1F, alpha)))).endVertex();
    }

    private static WorldRenderer begin(int mode) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        return wr;
    }

    private void faceCamera() {
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
    }

    /** A thin tapered cut through (x, y), drawn from one end as life goes from 0 to 1. */
    private void cut(double x, double y, double angle, double length, double width, float life, int color) {
        double head = Math.min(1, life * 2.2);
        double tail = Math.max(0, life * 1.6 - 0.6);
        if (head <= tail) return;
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        for (int pass = 0; pass < 2; pass++) {
            double w = pass == 0 ? width * 3 : width;
            int tint = pass == 0 ? color : 0xFFFFFF;
            float alpha = (pass == 0 ? 0.6F : 1F) * (1F - life * life);
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 16; i++) {
                double f = tail + (head - tail) * i / 16.0;
                double along = (f - 0.5) * length;
                // Bowed like a blade's path
                double bow = Math.sin(f * Math.PI) * length * 0.12;
                double half = Math.sin(f * Math.PI) * w;
                double cx = x + dx * along - dy * bow;
                double cy = y + dy * along + dx * bow;
                point(wr, cx - dy * half, cy + dx * half, 0, tint, alpha);
                point(wr, cx + dy * half, cy - dx * half, 0, tint, alpha);
            }
            Tessellator.getInstance().draw();
        }
    }

    /** Spikes shooting outwards from the middle. */
    private void spikes(int count, double inner, double outer, double width, int color, float alpha, long seed) {
        java.util.Random random = new java.util.Random(seed);
        WorldRenderer wr = begin(GL11.GL_TRIANGLES);
        for (int i = 0; i < count; i++) {
            double a = (i + random.nextDouble() * 0.7) * Math.PI * 2 / count;
            double far = outer * (0.6 + random.nextDouble() * 0.4);
            point(wr, Math.cos(a - width) * inner, Math.sin(a - width) * inner, 0, color, alpha);
            point(wr, Math.cos(a + width) * inner, Math.sin(a + width) * inner, 0, color, alpha);
            point(wr, Math.cos(a) * far, Math.sin(a) * far, 0, color, 0);
        }
        Tessellator.getInstance().draw();
    }

    /** A soft round glow. */
    private void glow(double radius, int color, float alpha) {
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        point(wr, 0, 0, 0, color, alpha);
        for (int i = 0; i <= 24; i++) {
            double a = i * Math.PI / 12;
            point(wr, Math.cos(a) * radius, Math.sin(a) * radius, 0, color, 0);
        }
        Tessellator.getInstance().draw();
    }

    private void slashStrike(float life, int color, long seed) {
        faceCamera();
        double turn = (seed % 7) * 0.2;
        cut(0, 0, 0.75 + turn, 1.9, 0.045, life, color);
        cut(0, 0, 2.35 + turn, 1.9, 0.045, Math.max(0F, life - 0.18F), color);
        glow(0.5, color, (1 - life) * 0.5F);
    }

    private void impact(float life, int color, long seed) {
        faceCamera();
        float out = 1F - (1F - life) * (1F - life);
        glow(0.3 + out * 0.5, 0xFFFFFF, (1 - life) * 0.8F);
        spikes(11, 0.05, 0.4 + out * 0.7, 0.35, color, 1 - life, seed);
        spikes(30, 0.35 + out * 0.6, 0.9 + out * 1.1, 0.025, 0xFFFFFF, 1 - life, seed + 1);
    }

    private void thunderJab(float life, int color, long seed) {
        faceCamera();
        glow(0.55, color, (1 - life) * 0.7F);
        java.util.Random random = new java.util.Random(seed + (long) (life * 6));
        for (int bolt = 0; bolt < 7; bolt++) {
            double a = bolt * Math.PI * 2 / 7 + random.nextDouble() * 0.5;
            WorldRenderer wr = begin(GL11.GL_LINE_STRIP);
            for (int i = 0; i <= 6; i++) {
                double r = i * (0.18 + life * 0.08);
                double off = i == 0 ? 0 : (random.nextDouble() - 0.5) * 0.28;
                point(wr, Math.cos(a) * r - Math.sin(a) * off, Math.sin(a) * r + Math.cos(a) * off, 0,
                        i < 2 ? 0xFFFFFF : color, (1 - life) * (1 - i / 9F));
            }
            Tessellator.getInstance().draw();
        }
    }

    /** One petal as a small diamond that tumbles. */
    private void petal(double x, double y, double z, double size, double spin, int color, float alpha) {
        double c = Math.cos(spin) * size;
        double s = Math.sin(spin) * size;
        WorldRenderer wr = begin(GL11.GL_QUADS);
        point(wr, x + c, y + s, z, 0xFFF0F6, alpha);
        point(wr, x - s * 0.55, y + c * 0.55, z + s * 0.3, color, alpha);
        point(wr, x - c, y - s, z, color, alpha);
        point(wr, x + s * 0.55, y - c * 0.55, z - s * 0.3, color, alpha);
        Tessellator.getInstance().draw();
    }

    private void petalCut(float life, int color, long seed) {
        faceCamera();
        cut(0, 0, 0.5 + (seed % 5) * 0.5, 1.8, 0.035, life, color);
        for (int i = 0; i < 22; i++) {
            double a = i * 2.39996;
            double r = (0.2 + (i % 5) * 0.16) * Math.sqrt(life) * 1.4;
            petal(Math.cos(a) * r, Math.sin(a) * r - life * life * 0.4, 0, 0.07, life * 9 + i, color, 1 - life);
        }
    }

    private void bladeStorm(float life, int color, long seed) {
        faceCamera();
        java.util.Random random = new java.util.Random(seed);
        for (int i = 0; i < 12; i++) {
            float start = i * 0.055F;
            double x = (random.nextDouble() - 0.5) * 0.9;
            double y = (random.nextDouble() - 0.5) * 1.6 + 0.9;
            double a = random.nextDouble() * Math.PI;
            if (life > start) cut(x, y, a, 2.2, 0.04, Math.min(1F, (life - start) * 3F), color);
        }
        // The final cross
        if (life > 0.68F) {
            float t = (life - 0.68F) / 0.32F;
            GlStateManager.translate(0, 0.9, 0);
            cut(0, 0, 0.8, 4, 0.09, t, color);
            cut(0, 0, 2.34, 4, 0.09, t, color);
        }
    }

    private void sphere(double radius, int color, float alpha) {
        for (int ring = 0; ring < 8; ring++) {
            double a1 = -Math.PI / 2 + ring * Math.PI / 8;
            double a2 = a1 + Math.PI / 8;
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 20; i++) {
                double b = i * Math.PI / 10;
                point(wr, Math.cos(a1) * Math.cos(b) * radius, Math.sin(a1) * radius,
                        Math.cos(a1) * Math.sin(b) * radius, color, alpha);
                point(wr, Math.cos(a2) * Math.cos(b) * radius, Math.sin(a2) * radius,
                        Math.cos(a2) * Math.sin(b) * radius, color, alpha);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void flatRing(double y, double radius, double width, int color, float alpha) {
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 40; i++) {
            double a = i * Math.PI / 20;
            point(wr, Math.cos(a) * radius, y, Math.sin(a) * radius, color, alpha);
            point(wr, Math.cos(a) * Math.max(0, radius - width), y, Math.sin(a) * Math.max(0, radius - width), color, 0);
        }
        Tessellator.getInstance().draw();
    }

    private void energyBurst(float life, int color) {
        GlStateManager.translate(0, 1, 0);
        if (life < 0.4F) {
            // Gathering: sparks rush in to a growing ball
            float t = life / 0.4F;
            sphere(0.1 + t * 0.25, color, 0.5F);
            sphere(0.06 + t * 0.14, 0xFFFFFF, 0.8F);
            WorldRenderer wr = begin(GL11.GL_LINES);
            for (int i = 0; i < 40; i++) {
                double y = 1 - (i + 0.5) / 20.0;
                double a = i * 2.39996;
                double side = Math.sqrt(1 - y * y);
                double r = 2.2 * (1 - t) + 0.2;
                point(wr, Math.cos(a) * side * r, y * r, Math.sin(a) * side * r, color, t);
                point(wr, Math.cos(a) * side * (r + 0.4), y * (r + 0.4), Math.sin(a) * side * (r + 0.4), color, 0);
            }
            Tessellator.getInstance().draw();
        } else {
            float t = (life - 0.4F) / 0.6F;
            float out = 1F - (1F - t) * (1F - t);
            sphere(0.35 + out * 2.2, color, (1 - t) * 0.22F);
            sphere(0.2 + out * 1.1, 0xFFFFFF, (1 - t) * (1 - t) * 0.5F);
            flatRing(-0.9, out * 3.5, 0.7, color, 1 - t);
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 20; i++) {
                double a = i * Math.PI / 10;
                double r = 0.5 * (1 - t);
                point(wr, Math.cos(a) * r, -1, Math.sin(a) * r, color, 1 - t);
                point(wr, Math.cos(a) * r, 7, Math.sin(a) * r, color, 0);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void sakura(float life, int color) {
        flatRing(0.05, 0.3 + life * 1.4, 0.5, color, 1 - life);
        for (int i = 0; i < 110; i++) {
            double f = (i % 55) / 55.0;
            double a = i * 2.39996 + life * 7;
            double r = 0.3 + f * 0.5 + life * life * (i % 4) * 0.5;
            double y = (f * 2.6 + life * 2.2) * Math.min(1, life * 2) - (i % 7) * life * 0.15;
            float alpha = life < 0.6F ? 1F : (1 - life) / 0.4F;
            petal(Math.cos(a) * r, y, Math.sin(a) * r, 0.07, life * 11 + i, color, alpha);
        }
    }

    private void vortex(float life, int color) {
        float alpha = life < 0.75F ? 1F : (1 - life) * 4F;
        double size = Math.sin(Math.min(1F, life * 1.15F) * Math.PI) * 1.5;
        GlStateManager.translate(0, 1, 0);
        GlStateManager.pushMatrix();
        faceCamera();
        // A dark heart, drawn normally so that it really is dark
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        glow(size * 0.9, 0x000000, alpha);
        glow(size * 0.5, 0x000000, alpha);
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        for (int arm = 0; arm < 5; arm++) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 24; i++) {
                double f = i / 24.0;
                double a = arm * Math.PI * 2 / 5 + f * 3.5 + life * 14;
                double r = size * (0.15 + f * 1.1);
                double w = 0.09 * (1 - f);
                point(wr, Math.cos(a) * (r - w), Math.sin(a) * (r - w), 0, color, alpha * (float) (1 - f));
                point(wr, Math.cos(a) * (r + w), Math.sin(a) * (r + w), 0, color, alpha * (float) (1 - f));
            }
            Tessellator.getInstance().draw();
        }
        GlStateManager.popMatrix();
        flatRing(-0.95, size * 1.6, 0.4, color, alpha);
    }

    /** A comic burst with a shouted word. */
    private void words(float life, int color, long seed) {
        String[] shouts = {"BAM!", "POW!", "WHAM!", "SMASH!", "KRAK!"};
        String word = shouts[(int) (seed % shouts.length)];
        faceCamera();
        GlStateManager.translate((seed % 3 - 1) * 0.35, 0.35, 0);
        float pop = Math.min(1F, life * 4);
        float alpha = life < 0.6F ? 1F : (1 - life) / 0.4F;
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        spikes(14, 0.18 * pop, 0.75 * pop, 0.24, 0xFFFFFF, alpha, seed);
        spikes(14, 0.14 * pop, 0.55 * pop, 0.22, color, alpha, seed);
        GlStateManager.enableTexture2D();
        GlStateManager.scale(-0.022F * pop, -0.022F * pop, 0.022F);
        int a = Math.max(5, (int) (alpha * 255));
        int x = -mc.fontRendererObj.getStringWidth(word) / 2;
        GlStateManager.enableAlpha();
        mc.fontRendererObj.drawString(word, x + 1, -3, a << 24);
        mc.fontRendererObj.drawString(word, x, -4, a << 24 | 0xD01010);
        GlStateManager.disableAlpha();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
    }

    private void ascension(float life, int color) {
        float alpha = life < 0.7F ? 1F : (1 - life) / 0.3F;
        flatRing(0.05, life * 2, 0.7, color, 1 - life);
        for (int i = 34; i >= 0; i--) {
            double y = life * 8 - i * 0.14;
            if (y < 0) continue;
            double a = y * 2.2;
            double r = 0.65;
            double size = i == 0 ? 0.3 : 0.22 * (1 - i / 42.0);
            GlStateManager.pushMatrix();
            GlStateManager.translate(Math.cos(a) * r, y, Math.sin(a) * r);
            sphere(size, i % 3 == 0 ? 0xFFE27A : color, alpha * 0.55F);
            if (i == 0) {
                faceCamera();
                glow(0.7, color, alpha * 0.7F);
                cut(-0.25, 0.25, 2.2, 0.8, 0.03, 0.5F, 0xFFE27A);
                cut(0.25, 0.25, 0.95, 0.8, 0.03, 0.5F, 0xFFE27A);
            }
            GlStateManager.popMatrix();
        }
    }

    private void box(double x1, double y1, double x2, double y2, int color, float alpha) {
        WorldRenderer wr = begin(GL11.GL_QUADS);
        point(wr, x1, y1, 0, color, alpha);
        point(wr, x2, y1, 0, color, alpha);
        point(wr, x2, y2, 0, color, alpha);
        point(wr, x1, y2, 0, color, alpha);
        Tessellator.getInstance().draw();
    }

    private void torii(float life, int color) {
        float alpha = life < 0.75F ? Math.min(1F, life * 5) : (1 - life) * 4;
        flatRing(0.05, 0.4 + life * 1.6, 0.6, 0xFFD27A, 1 - life);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        double drop = Math.max(0, 0.25 - life) * 8;
        GlStateManager.translate(0, drop, 0);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        for (int side = -1; side <= 1; side += 2) {
            box(side * 0.85 - 0.1, 0, side * 0.85 + 0.1, 2.5, color, alpha);
            box(side * 0.85 - 0.14, 0, side * 0.85 + 0.14, 0.18, 0x201010, alpha);
        }
        box(-1.15, 1.95, 1.15, 2.12, color, alpha);
        box(-1.35, 2.42, 1.35, 2.62, color, alpha);
        box(-1.42, 2.62, 1.42, 2.74, 0x201010, alpha);
        box(-0.09, 2.12, 0.09, 2.42, color, alpha);
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.translate(0, 1.1, 0);
        glow(1.1 + life, 0xFFE8B0, alpha * 0.45F);
        spikes(16, 0.2, 2.2, 0.03, 0xFFE8B0, alpha * 0.5F, 7L);
    }

    /** Hexagons of bent space spreading from the point of impact, facing the camera. */
    private void ripple(float life, int color) {
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1F, 0F, 0F);
        for (int ring = 0; ring < 3; ring++) {
            float t = life - ring * 0.16F;
            if (t <= 0) continue;
            double r = 0.1 + t * 0.9;
            WorldRenderer wr = begin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + ring * 0.5 + t;
                point(wr, Math.cos(a) * r, Math.sin(a) * r, 0, ring == 1 ? 0xFFFFFF : color, 1 - t);
            }
            Tessellator.getInstance().draw();
            wr = begin(GL11.GL_TRIANGLE_FAN);
            point(wr, 0, 0, 0, color, 0);
            for (int i = 0; i <= 6; i++) {
                double a = i * Math.PI / 3 + ring * 0.5 + t;
                point(wr, Math.cos(a) * r, Math.sin(a) * r, 0, color, (1 - t) * 0.3F);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void lightning(float life, int color, long seed) {
        java.util.Random random = new java.util.Random(seed + (long) (life * 14));
        for (int bolt = 0; bolt < 3; bolt++) {
            WorldRenderer wr = begin(GL11.GL_LINE_STRIP);
            double x = 0;
            double z = 0;
            for (int i = 0; i <= 14; i++) {
                point(wr, x, 7 - i * 0.5, z, bolt == 0 ? 0xFFFFFF : color, 1 - life);
                x += (random.nextDouble() - 0.5) * 0.45;
                z += (random.nextDouble() - 0.5) * 0.45;
                if (i == 13) x = z = 0;
            }
            Tessellator.getInstance().draw();
        }
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 32; i++) {
            double a = i * Math.PI / 16;
            point(wr, Math.cos(a) * life * 2, 0.05, Math.sin(a) * life * 2, color, 1 - life);
            point(wr, Math.cos(a) * life, 0.05, Math.sin(a) * life, color, 0);
        }
        Tessellator.getInstance().draw();
    }

    private void soul(float life, int color) {
        for (int strand = 0; strand < 3; strand++) {
            WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 20; i++) {
                double f = i / 20.0;
                double y = life * 3 - f * 1.2;
                double a = y * 3 + strand * Math.PI * 2 / 3;
                double r = 0.45 * (1 - life * 0.5);
                float alpha = (float) ((1 - f) * (1 - life));
                point(wr, Math.cos(a) * r, Math.max(0, y), Math.sin(a) * r, color, alpha);
                point(wr, Math.cos(a) * r, Math.max(0, y) + 0.12, Math.sin(a) * r, 0xFFFFFF, alpha);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void confetti(float life) {
        WorldRenderer wr = begin(GL11.GL_QUADS);
        for (int i = 0; i < 90; i++) {
            double a = i * 2.39996;
            double out = (0.6 + (i % 7) * 0.2) * life * 1.6;
            double x = Math.cos(a) * out;
            double z = Math.sin(a) * out;
            double y = 1 + (1.5 + (i % 5) * 0.5) * life - 3.5 * life * life;
            double flip = Math.sin(life * 25 + i) * 0.06;
            int color = java.awt.Color.HSBtoRGB(i / 17F, 0.8F, 1F) & 0xFFFFFF;
            point(wr, x - 0.05, y, z, color, 1 - life);
            point(wr, x, y + flip, z + 0.05, color, 1 - life);
            point(wr, x + 0.05, y, z, color, 1 - life);
            point(wr, x, y - flip, z - 0.05, color, 1 - life);
        }
        Tessellator.getInstance().draw();
    }
}
