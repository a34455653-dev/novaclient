package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;

/** Skin, cosmetic shop, spin wheel and quests, with your character on the left. */
public class Wardrobe extends GuiScreen {
    private static final String[] TABS = {"Skin", "Shop", "Spin Wheel", "Quests"};
    private static final int SEGMENTS = 12;
    // Rarity of each slice; the wheel stops on a slice matching the prize
    private static final int[] SLICES = {0, 1, 0, 2, 0, 1, 3, 0, 1, 2, 0, 4};
    private static int tab;
    private static volatile String status = "";

    private final GuiScreen parent;
    private final Cosmetics cosmetics = new Cosmetics();
    private GuiTextField nameField;
    private int x, y, w, h;
    private int scroll;
    private float turn = -20F;
    private int dragFrom = -1;
    private long spinStart;
    private float spinFrom;
    private float spinTo;
    private float angle;
    private Shop.Item prize;
    private boolean duplicate;

    Wardrobe(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        w = Math.min(width - 12, 440);
        h = Math.min(height - 12, 240);
        x = (width - w) / 2;
        y = (height - h) / 2;
        nameField = new GuiTextField(0, fontRendererObj, x + 130, y + 52, 140, 16);
        nameField.setMaxStringLength(16);
        rebuild();
    }

    private void rebuild() {
        buttonList.clear();
        int tw = (w - 128) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            buttonList.add(new Ui.Button(i, x + 122 + i * tw, y + 24, tw - 3, 18, TABS[i]));
        }
        buttonList.add(new Ui.Button(10, x + 8, y + h - 24, 106, 18, "Back"));
        if (tab == 0) {
            buttonList.add(new Ui.Button(11, x + 274, y + 50, 70, 20, "Download"));
            buttonList.add(new Ui.Button(12, x + 130, y + 76, 140, 20, "Open skin folder"));
            buttonList.add(new Ui.Button(13, x + 274, y + 76, 70, 20, "Reload"));
            buttonList.add(new Ui.Button(14, x + 130, y + 100, 140, 20, "Arms: " + (Sync.slim ? "Slim" : "Wide")));
            buttonList.add(new Ui.Button(15, x + 130, y + 124, 140, 20, "Default skin"));
            buttonList.add(new Ui.Button(16, x + 130, y + 148, 140, 20, "Sharing and group code"));
        } else if (tab == 2) {
            buttonList.add(new Ui.Button(20, x + w - 120, y + h - 30, 110, 22, "SPIN (" + Shop.SPIN_COST + ")"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id < TABS.length) {
            tab = id;
            scroll = 0;
        } else if (id == 10) {
            mc.displayGuiScreen(parent);
            return;
        } else if (id == 11) {
            download(nameField.getText().trim());
        } else if (id == 12) {
            Sys.openURL(Capes.folder().toURI().toString());
        } else if (id == 13) {
            Sync.reloadFiles();
            status = Sync.hasSkin() ? "Skin loaded" : "No 64x64 skin.png found";
        } else if (id == 14) {
            NovaClient.saveOption("Slim skin", Sync.slim = !Sync.slim);
        } else if (id == 15) {
            new File(Capes.folder(), "skin" + (NovaClient.profile + 1) + ".png").delete();
            new File(Capes.folder(), "skin.png").delete();
            Sync.reloadFiles();
            status = "Using your normal skin";
        } else if (id == 16) {
            mc.displayGuiScreen(new SyncScreen(this));
            return;
        } else if (id == 20) {
            spin();
        }
        rebuild();
    }

    /** Fetches a player's skin by name and saves it for this profile. */
    private void download(final String name) {
        if (!name.matches("[A-Za-z0-9_]{1,16}")) {
            status = "Type a Minecraft username";
            return;
        }
        status = "Downloading...";
        final File target = new File(Capes.folder(), "skin" + (NovaClient.profile + 1) + ".png");
        Thread thread = new Thread("SEclient skin") {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL("https://minotar.net/skin/" + name)
                            .openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(15000);
                    c.setRequestProperty("User-Agent", "SEclient/2.4");
                    if (c.getResponseCode() != 200) throw new IOException("site answered " + c.getResponseCode());
                    InputStream in = c.getInputStream();
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    try {
                        byte[] buffer = new byte[4096];
                        for (int n; (n = in.read(buffer)) > 0 && out.size() < 60000; ) out.write(buffer, 0, n);
                    } finally {
                        in.close();
                    }
                    if (!SyncNet.isSkin(out.toByteArray())) throw new IOException("that is not a skin");
                    Capes.makeFolder();
                    Files.write(target.toPath(), out.toByteArray());
                    Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                        @Override
                        public void run() {
                            Sync.reloadFiles();
                            status = "Wearing " + name + "'s skin";
                        }
                    });
                } catch (IOException e) {
                    status = "Failed: " + e.getMessage();
                }
            }
        };
        thread.setDaemon(true);
        thread.start();
    }

    private void spin() {
        if (spinStart != 0) return;
        int coins = Shop.coins();
        java.util.Set<String> had = new java.util.HashSet<String>();
        for (Shop.Item item : Shop.ITEMS) {
            if (Shop.owns(item)) had.add(item.key());
        }
        prize = Shop.spin();
        if (prize == null) {
            status = "You need " + Shop.SPIN_COST + " coins, you have " + coins;
            return;
        }
        duplicate = had.contains(prize.key());
        int slice = (int) (Math.random() * SEGMENTS);
        while (SLICES[slice] != prize.rarity) slice = (slice + 1) % SEGMENTS;
        float size = 360F / SEGMENTS;
        spinFrom = angle % 360F;
        // The pointer is at the top; turn the chosen slice under it after five full turns
        spinTo = 1800F + (360F - (slice + 0.5F) * size) % 360F;
        spinStart = Minecraft.getSystemTime();
        status = "";
    }

    private int listRows() {
        return (h - 80) / 22;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && tab == 1) {
            int max = Math.max(0, sellable() - listRows());
            scroll = Math.max(0, Math.min(max, scroll + (wheel < 0 ? 1 : -1)));
        }
    }

    private int sellable() {
        int n = 0;
        for (Shop.Item item : Shop.ITEMS) {
            if (item.price > 0) n++;
        }
        return n;
    }

    private Shop.Item row(int index) {
        for (Shop.Item item : Shop.ITEMS) {
            if (item.price > 0 && index-- == 0) return item;
        }
        return null;
    }

    private static boolean wearing(Shop.Item item) {
        return item.module >= 0 ? NovaClient.enabled[item.module]
                : NovaClient.enabled[15] && NovaClient.cape == item.cape;
    }

    private static void wear(Shop.Item item) {
        if (item.module >= 0) {
            NovaClient.toggle(item.module);
        } else if (wearing(item)) {
            NovaClient.toggle(15);
        } else {
            NovaClient.cape = item.cape;
            NovaClient.saveOption("Cape style", item.cape);
            if (!NovaClient.enabled[15]) NovaClient.toggle(15);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (tab == 0) nameField.mouseClicked(mouseX, mouseY, button);
        if (button != 0) return;
        if (mouseX > x && mouseX < x + 116 && mouseY > y + 24 && mouseY < y + h - 28) dragFrom = mouseX;
        if (tab == 1) {
            for (int i = 0; i < listRows(); i++) {
                Shop.Item item = row(scroll + i);
                if (item == null || !NovaMenu.inside(mouseX, mouseY, x + w - 82, y + 50 + i * 22, 70, 18)) continue;
                if (Shop.owns(item)) wear(item);
                else if (Shop.buy(item)) wear(item);
                else status = "Not enough coins yet";
            }
        } else if (tab == 2 && prize != null && spinStart == 0
                && NovaMenu.inside(mouseX, mouseY, x + w - 120, y + h - 58, 110, 22)) {
            if (!wearing(prize)) wear(prize);
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragFrom < 0) return;
        turn -= (mouseX - dragFrom) * 2F;
        dragFrom = mouseX;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        dragFrom = -1;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (tab == 0 && key == Keyboard.KEY_RETURN) download(nameField.getText().trim());
        else if (tab == 0) nameField.textboxKeyTyped(c, key);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xA0000000);
        Ui.round(x, y, w, h, 10, Ui.bg());
        Ui.round(x + 6, y + 22, 110, h - 50, 7, Ui.side());
        drawString(fontRendererObj, "Wardrobe", x + 10, y + 9, NovaClient.accentColor());
        String coins = Shop.coins() + " coins";
        drawString(fontRendererObj, coins, x + w - 10 - fontRendererObj.getStringWidth(coins), y + 9, 0xFFD23F);
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        TitleScreen.character(cosmetics, x + 61, y + h - 38, Math.min(60F, (h - 80) / 2.6F), turn, mouseX, mouseY, time);

        if (tab == 0) {
            drawString(fontRendererObj, "Download a skin by username", x + 130, y + 45 - 2, 0xAAAAAA);
            nameField.drawTextBox();
        } else if (tab == 1) {
            shop();
        } else if (tab == 2) {
            wheel(time);
        } else {
            for (int i = 0; i < Shop.QUESTS.length && i * 22 + 50 < h - 20; i++) {
                Shop.Quest quest = Shop.QUESTS[i];
                int rowY = y + 48 + i * 22;
                int done = Shop.progress(quest);
                Ui.round(x + 122, rowY, w - 130, 20, 4, Ui.card());
                drawString(fontRendererObj, quest.name, x + 128, rowY + 3, done >= quest.goal ? 0x55FF77 : 0xFFFFFF);
                Ui.round(x + 128, rowY + 14, w - 220, 3, 1.5F, 0xFF3A3A46);
                Ui.round(x + 128, rowY + 14, Math.max(3F, (w - 220) * done / (float) quest.goal), 3, 1.5F,
                        NovaClient.accentColor());
                String reward = done >= quest.goal ? "DONE" : done + "/" + quest.goal + "  +" + quest.reward;
                drawString(fontRendererObj, reward, x + w - 14 - fontRendererObj.getStringWidth(reward), rowY + 6,
                        0xFFD23F);
            }
        }
        if (!status.isEmpty()) {
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(status, w - 252), x + 124, y + h - 16,
                    0xDDDDAA);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void shop() {
        for (int i = 0; i < listRows(); i++) {
            Shop.Item item = row(scroll + i);
            if (item == null) break;
            int rowY = y + 48 + i * 22;
            Ui.round(x + 122, rowY, w - 130, 20, 4, Ui.card());
            Ui.round(x + 125, rowY + 4, 3, 12, 1, Shop.RARITY_COLORS[item.rarity]);
            drawString(fontRendererObj, item.key(), x + 133, rowY + 6, 0xFFFFFF);
            String text = !Shop.owns(item) ? item.price + " coins" : wearing(item) ? "Take off" : "Wear";
            Ui.round(x + w - 82, rowY + 2, 70, 16, 4, !Shop.owns(item) ? 0xFF8A6A10 : wearing(item) ? 0xFF7A2630 : 0xFF1F7A3A);
            drawCenteredString(fontRendererObj, text, x + w - 47, rowY + 6, 0xFFFFFF);
        }
    }

    private void wheel(float time) {
        float t = spinStart == 0 ? 1F : (Minecraft.getSystemTime() - spinStart) / 4500F;
        if (spinStart != 0) {
            float ease = 1F - (float) Math.pow(1F - Math.min(1F, t), 3);
            angle = spinFrom + (spinTo - spinFrom) * ease;
            if (t >= 1F) spinStart = 0;
        } else if (prize == null) {
            angle = time * 12F % 360F;
        }
        float cx = x + 122 + (w - 250) / 2F;
        float cy = y + 48 + (h - 68) / 2F;
        float r = Math.min((w - 260) / 2F, (h - 76) / 2F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        float size = 360F / SEGMENTS;
        for (int i = 0; i < SEGMENTS; i++) {
            int c = Shop.RARITY_COLORS[SLICES[i]];
            sector(cx, cy, 0, r, angle + i * size, size - 1.5F, i % 2 == 0 ? c : (c & 0xFEFEFE) >>> 1 | 0xFF000000);
        }
        sector(cx, cy, r, r + 4, 0, 360, 0xFFE8E8F0);
        // Lights chasing round the rim
        for (int i = 0; i < 24; i++) {
            boolean lit = ((int) (time * (spinStart != 0 ? 14 : 3)) + i) % 3 == 0;
            double a = i * Math.PI / 12;
            Ui.round(cx + (float) Math.cos(a) * (r + 2) - 1.5F, cy + (float) Math.sin(a) * (r + 2) - 1.5F, 3, 3, 1.5F,
                    lit ? 0xFFFFD23F : 0xFF55555F);
        }
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        sector(cx, cy, 0, r * 0.22F, 0, 360, 0xFF16161C);
        Ui.round(cx - 5, cy - 5, 10, 10, 5, NovaClient.accentColor());
        // Pointer
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        wr.pos(cx - 8, cy - r - 9, 0).color(255, 255, 255, 255).endVertex();
        wr.pos(cx, cy - r + 10, 0).color(255, 60, 90, 255).endVertex();
        wr.pos(cx + 8, cy - r - 9, 0).color(255, 255, 255, 255).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);

        // Odds and the prize
        int panel = x + w - 120;
        int[] odds = {45, 30, 16, 7, 2};
        for (int i = 0; i < 5; i++) {
            drawString(fontRendererObj, Shop.RARITIES[i] + " " + odds[i] + "%", panel, y + 50 + i * 11,
                    Shop.RARITY_COLORS[i]);
        }
        if (prize != null && spinStart == 0) {
            drawString(fontRendererObj, "You got:", panel, y + 112, 0xAAAAAA);
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(prize.key(), 112), panel, y + 123,
                    Shop.RARITY_COLORS[prize.rarity]);
            if (duplicate) drawString(fontRendererObj, "Had it: +" + Shop.refund(prize), panel, y + 134, 0xFFD23F);
            Ui.round(panel, y + h - 58, 110, 22, 5, wearing(prize) ? 0xFF33333C : 0xFF1F7A3A);
            drawCenteredString(fontRendererObj, wearing(prize) ? "Wearing it" : "Wear it", panel + 55, y + h - 51,
                    0xFFFFFF);
        }
    }

    private void sector(float cx, float cy, float inner, float outer, float start, float sweep, int color) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        int steps = Math.max(2, (int) (sweep / 6));
        for (int i = 0; i <= steps; i++) {
            // 0 degrees is straight up, turning clockwise
            double a = Math.toRadians(start + sweep * i / steps - 90);
            wr.pos(cx + Math.cos(a) * outer, cy + Math.sin(a) * outer, 0)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255).endVertex();
            wr.pos(cx + Math.cos(a) * inner, cy + Math.sin(a) * inner, 0)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255).endVertex();
        }
        Tessellator.getInstance().draw();
    }
}
