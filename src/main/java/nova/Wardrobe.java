package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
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
import java.util.ArrayList;
import java.util.List;

/** The locker: categories on the left, cards in the middle, your character on the right. */
public class Wardrobe extends GuiScreen {
    private static final String[] CATEGORIES = {"All cosmetics", "Capes", "Wings", "Headwear", "Bodywear", "Auras",
            "Hit effects", "Kill effects", "Anime", "Skin changer", "Spin wheel", "Quests"};
    private static final char[] SYMBOLS = {Icons.SHIRT, Icons.FLAG, Icons.DOVE, Icons.HAT_COWBOY_SIDE, Icons.USER,
            Icons.FIRE, Icons.MODULES[99], Icons.MODULES[34], Icons.STAR, Icons.IMAGE, Icons.DICE_D20, Icons.TROPHY};
    private static final int ANIME = 8;
    private static final int SKIN = 9;
    private static final int WHEEL = 10;
    private static final int QUESTS = 11;
    private static final String[] SHOW = {"Everything", "Owned", "Locked"};
    private static final int[] WINGS = {11, 18, 65, 70, 71, 95, 96, 97, 98};
    private static final int[] HEAD = {9, 10, 12, 13, 14, 19, 20, 69, 79, 86, 87, 90, 107, 110,
            111, 113, 116};
    private static final int[] AURAS = {16, 17, 21, 22, 66, 67, 68, 74, 75, 76, 77, 81, 82, 83, 84, 85, 108, 114,
            118, 120, 138, 139, 140, 141};
    // Rarity of each slice; the wheel stops on a slice matching the prize
    private static final int[] SLICES = {0, 1, 0, 2, 0, 1, 3, 0, 1, 2, 0, 1, 0, 4, 2, 3};
    private static final float SPIN_MILLIS = 5200F;
    private static int page;
    private static int show;
    private static volatile String status = "";

    private final GuiScreen parent;
    private final Cosmetics cosmetics = new Cosmetics();
    private final Cosmetics small = new Cosmetics();
    private final List<Shop.Item> entries = new ArrayList<Shop.Item>();
    private Shop.Item selected;
    private GuiTextField nameField;
    private GuiTextField search;
    private int x, y, w, h;
    private int gridX, gridY, gridW, gridH, columns, cardW, panelX, panelW;
    private static final int CARD_H = 92;
    private float scroll;
    private float scrollTarget;
    private float turn = -20F;
    private int dragFrom = -1;
    private boolean draggingBar;
    private long spinStart;
    private float spinFrom;
    private float spinTo;
    private float angle;
    private int tick;
    private float kick;
    private Shop.Item prize;
    private long revealedAt;

    Wardrobe(GuiScreen parent) {
        this.parent = parent;
        small.coarse = true;
    }

    static void showCapes() {
        page = 1;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        w = Math.min(width - 8, 620);
        h = Math.min(height - 8, 340);
        x = (width - w) / 2;
        y = (height - h) / 2;
        panelW = Math.max(100, Math.min(160, w / 4));
        panelX = x + w - panelW - 6;
        gridX = x + 100;
        gridY = y + 48;
        gridW = panelX - 6 - gridX;
        gridH = h - 54;
        columns = Math.max(2, (gridW - 6) / 72);
        cardW = (gridW - 8 - (columns - 1) * 5) / columns;
        nameField = new GuiTextField(0, fontRendererObj, gridX + 8, gridY + 22, Math.min(150, gridW - 16), 16);
        nameField.setMaxStringLength(16);
        String query = search == null ? "" : search.getText();
        search = new GuiTextField(1, fontRendererObj, 0, 0, 80, 10);
        search.setEnableBackgroundDrawing(false);
        search.setText(query);
        build();
    }

    private static boolean in(int[] values, int value) {
        for (int v : values) {
            if (v == value) return true;
        }
        return false;
    }

    private static int category(Shop.Item item) {
        if (item.cape >= 0) return 1;
        if (in(WINGS, item.module)) return 2;
        if (in(HEAD, item.module)) return 3;
        if (in(AURAS, item.module)) return 5;
        if (Rewards.contains(Rewards.HITS, item.module)) return 6;
        if (Rewards.contains(Rewards.KILLS_FX, item.module)) return 7;
        return 4;
    }

    private static String title(Shop.Item item) {
        return item.cape >= 0 ? Capes.STYLES[item.cape] + " Cape" : NovaClient.NAMES[item.module];
    }

    /** Fills the grid for the chosen category, filter and search text. */
    private void build() {
        entries.clear();
        scroll = scrollTarget = 0;
        if (page >= SKIN) return;
        List<Shop.Item> all = new ArrayList<Shop.Item>();
        // Free for everyone
        for (int cape : new int[]{0, 6, Capes.CUSTOM}) all.add(new Shop.Item(-1, cape, 0, -1));
        all.addAll(Shop.ITEMS);
        String query = search.getText().trim().toLowerCase();
        for (Shop.Item item : all) {
            if (page == ANIME) {
                boolean anime = (item.cape >= 24 && item.cape <= 27) || (item.module >= 99 && item.module <= 123) || item.module == 81 || item.module == 85;
                if (!anime) continue;
            } else if (page != 0 && category(item) != page) continue;
            if (show == 1 && !Shop.owns(item)) continue;
            if (show == 2 && Shop.owns(item)) continue;
            if (!title(item).toLowerCase().contains(query)) continue;
            entries.add(item);
        }
        if (!entries.isEmpty() && (selected == null || !entries.contains(selected))) selected = entries.get(0);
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

    /** What the button under the big preview says and does. */
    private String action(Shop.Item item) {
        if (Shop.owns(item)) return wearing(item) ? "Unequip" : "Equip";
        return item.price > 0 ? "Buy for " + item.price : "Win it on the wheel";
    }

    private void act(Shop.Item item) {
        if (Shop.owns(item)) {
            wear(item);
        } else if (item.price > 0) {
            if (Shop.buy(item)) {
                wear(item);
                sound("random.orb", 1F);
            } else status = "Not enough coins yet";
        } else {
            open(WHEEL);
        }
    }

    private void open(int target) {
        page = target;
        status = "";
        build();
    }

    private void sound(String name, float pitch) {
        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation(name), pitch));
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
                // A second site is tried if the first one cannot be reached
                String[] sites = {"https://minotar.net/skin/", "https://mc-heads.net/skin/"};
                for (String site : sites) {
                    try {
                        byte[] data = fetch(site + name);
                        if (!SyncNet.isSkin(data)) throw new IOException("that is not a skin");
                        Capes.makeFolder();
                        Files.write(target.toPath(), data);
                        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                            @Override
                            public void run() {
                                Sync.reloadFiles();
                                status = Sync.hasSkin() ? "Wearing " + name + "'s skin" : "That skin could not be used";
                            }
                        });
                        return;
                    } catch (IOException e) {
                        status = "Failed: " + e.getClass().getSimpleName() + " " + e.getMessage();
                    }
                }
            }
        };
        thread.setDaemon(true);
        thread.start();
    }

    private static byte[] fetch(String link) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(link).openConnection();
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
        return out.toByteArray();
    }

    /** The newest skin picture you put in the folder, whatever it is called, becomes this profile's skin. */
    private void pickFile() {
        File mine = new File(Capes.folder(), "skin" + (NovaClient.profile + 1) + ".png");
        File newest = null;
        byte[] found = null;
        File[] files = Capes.folder().listFiles();
        if (files != null) {
            for (File file : files) {
                String name = file.getName().toLowerCase();
                if (!name.endsWith(".png") || name.equals("cape.png") || name.matches("skin[123]\\.png")
                        || file.length() > 60000 || (newest != null && file.lastModified() <= newest.lastModified())) {
                    continue;
                }
                try {
                    byte[] data = Files.readAllBytes(file.toPath());
                    if (SyncNet.isSkin(data)) {
                        newest = file;
                        found = data;
                    }
                } catch (IOException ignored) {
                    // Skip a file that cannot be read
                }
            }
        }
        try {
            if (found != null) Files.write(mine.toPath(), found);
            Sync.reloadFiles();
            status = newest != null ? "Wearing " + newest.getName()
                    : Sync.hasSkin() ? "Skin loaded" : "Put a 64x64 skin .png in the folder first";
        } catch (IOException e) {
            status = "Could not save the skin";
        }
    }

    private void spin() {
        if (spinStart != 0) return;
        if (Shop.wheelComplete()) {
            status = "You have everything on the wheel!";
            return;
        }
        Shop.Item won = Shop.spin();
        if (won == null) {
            status = "You need " + Shop.SPIN_COST + " coins, you have " + Shop.coins();
            return;
        }
        prize = won;
        int slice = (int) (Math.random() * SLICES.length);
        while (SLICES[slice] != prize.rarity) slice = (slice + 1) % SLICES.length;
        float size = 360F / SLICES.length;
        spinFrom = angle % 360F;
        // The pointer is at the top; turn the chosen slice under it after six full turns
        spinTo = 2160F + (360F - (slice + 0.2F + (float) Math.random() * 0.6F) * size) % 360F;
        spinStart = Minecraft.getSystemTime();
        revealedAt = 0;
        status = "";
    }

    private int rows() {
        return (entries.size() + columns - 1) / columns;
    }

    private float maxScroll() {
        return Math.max(0, rows() * (CARD_H + 5) - 5 - gridH);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollTarget = Math.max(0, Math.min(maxScroll(), scrollTarget + (wheel < 0 ? 48 : -48)));
    }

    private void dragBar(int mouseY) {
        float bar = Math.max(20F, gridH * gridH / (gridH + maxScroll()));
        float part = Math.max(0F, Math.min(1F, (mouseY - gridY - bar / 2) / (gridH - bar)));
        scroll = scrollTarget = part * maxScroll();
    }

    private static boolean over(int mx, int my, float bx, float by, float bw, float bh) {
        return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
    }

    private int cardX(int i) {
        return gridX + (i % columns) * (cardW + 5);
    }

    private float cardY(int i) {
        return gridY + (i / columns) * (CARD_H + 5) - scroll;
    }

    private int categoryY(int i) {
        // A gap separates the cosmetics from the other pages
        float step = Math.min(21F, (h - 64) / (CATEGORIES.length + 0.4F));
        return (int) (y + 30 + i * step + (i >= SKIN ? step * 0.4F : 0));
    }

    private float rowHeight() {
        return Math.min(18F, (h - 64) / (CATEGORIES.length + 0.4F) - 0.5F);
    }

    private float[] revealButton(int i) {
        return new float[]{width / 2F - 104 + i * 70, height / 2F + 66, 68, 18};
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) return;
        if (page == WHEEL && revealedAt != 0) {
            for (int i = 0; i < 3; i++) {
                float[] b = revealButton(i);
                if (!over(mouseX, mouseY, b[0], b[1], b[2], b[3])) continue;
                if (i == 0 && !wearing(prize)) wear(prize);
                if (i == 1) {
                    revealedAt = 0;
                    spin();
                } else {
                    selected = prize;
                    revealedAt = 0;
                }
            }
            return;
        }
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (over(mouseX, mouseY, x + 4, categoryY(i), 92, rowHeight())) {
                sound("gui.button.press", 1.2F);
                open(i);
                return;
            }
        }
        if (over(mouseX, mouseY, x + 4, y + h - 24, 92, 18)) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (page < SKIN) {
            search.setFocused(over(mouseX, mouseY, gridX, y + 26, gridW - 78, 16));
            if (over(mouseX, mouseY, gridX + gridW - 72, y + 26, 72, 16)) {
                show = (show + 1) % SHOW.length;
                build();
                return;
            }
            if (maxScroll() > 0 && over(mouseX, mouseY, gridX + gridW - 7, gridY, 9, gridH)) {
                draggingBar = true;
                dragBar(mouseY);
                return;
            }
            if (over(mouseX, mouseY, gridX, gridY, gridW - 8, gridH)) {
                for (int i = 0; i < entries.size(); i++) {
                    if (over(mouseX, mouseY, cardX(i), cardY(i), cardW, CARD_H)) {
                        Shop.Item item = entries.get(i);
                        // A second click on the chosen card puts it on or takes it off
                        if (item == selected && Shop.owns(item)) wear(item);
                        selected = item;
                        sound("gui.button.press", 1.4F);
                        return;
                    }
                }
            }
        } else if (page == SKIN) {
            nameField.mouseClicked(mouseX, mouseY, button);
            for (int i = 0; i < 6; i++) {
                if (!over(mouseX, mouseY, gridX + 8, gridY + 44 + i * 23, Math.min(150, gridW - 16), 20)) continue;
                sound("gui.button.press", 1.2F);
                skinButton(i);
                return;
            }
        } else if (page == WHEEL) {
            if (over(mouseX, mouseY, gridX + (x + w - 8 - gridX) / 2F - 55, y + h - 30, 110, 22)) spin();
            return;
        }
        if (page < SKIN && selected != null && over(mouseX, mouseY, panelX + 8, y + h - 30, panelW - 16, 22)) {
            act(selected);
            return;
        }
        if (over(mouseX, mouseY, panelX, gridY - 20, panelW, h - 60)) dragFrom = mouseX;
    }

    private void skinButton(int i) {
        if (i == 0) {
            download(nameField.getText().trim());
        } else if (i == 1) {
            Sys.openURL(Capes.folder().toURI().toString());
        } else if (i == 2) {
            pickFile();
        } else if (i == 3) {
            NovaClient.saveOption("Slim skin", Sync.slim = !Sync.slim);
        } else if (i == 4) {
            new File(Capes.folder(), "skin" + (NovaClient.profile + 1) + ".png").delete();
            new File(Capes.folder(), "skin.png").delete();
            Sync.reloadFiles();
            status = "Using your normal skin";
        } else {
            mc.displayGuiScreen(new SyncScreen(this));
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (draggingBar) dragBar(mouseY);
        if (dragFrom < 0) return;
        turn -= (mouseX - dragFrom) * 2F;
        dragFrom = mouseX;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragFrom = -1;
        draggingBar = false;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) {
            if (revealedAt != 0) revealedAt = 0;
            else mc.displayGuiScreen(parent);
        } else if (page == SKIN) {
            if (key == Keyboard.KEY_RETURN) download(nameField.getText().trim());
            else nameField.textboxKeyTyped(c, key);
        } else if (page < SKIN && search.textboxKeyTyped(c, key)) {
            build();
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    /** Limits drawing to a box, so cards scroll out of sight cleanly. */
    private void clip(float bx, float by, float bw, float bh) {
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (bx * f), (int) (mc.displayHeight - (by + bh) * f), Math.max(0, (int) (bw * f)),
                Math.max(0, (int) (bh * f)));
    }

    /** The character wearing your outfit plus this item, or only this item. */
    private Look tryOn(Shop.Item item, boolean only) {
        Look look = Sync.ownLook();
        if (only) java.util.Arrays.fill(look.on, false);
        if (item != null) {
            if (item.cape >= 0) {
                look.on[15] = true;
                look.cape = item.cape;
            } else if (Look.isCosmetic(item.module)) {
                look.on[item.module] = true;
            }
        }
        return look;
    }

    /** A character wearing one item, or a big icon for effects, feet at (cx, feet). */
    private void picture(Shop.Item item, float cx, float feet, float s, float time) {
        if (item.module >= 0 && !Look.isCosmetic(item.module)) {
            float cy = feet - s * 1.1F;
            float pulse = 1F + (float) Math.sin(time * 3 + item.module) * 0.05F;
            int color = Shop.RARITY_COLORS[item.rarity] & 0xFFFFFF;
            Ui.round(cx - s * 0.8F * pulse, cy - s * 0.8F * pulse, s * 1.6F * pulse, s * 1.6F * pulse,
                    s * 0.8F * pulse, 0x30000000 | color);
            Ui.round(cx - s * 0.55F, cy - s * 0.55F, s * 1.1F, s * 1.1F, s * 0.55F, 0x50000000 | color);
            Type.icon(Icons.MODULES[item.module], cx, cy, s * 0.75F * pulse, 0xFFFFFFFF);
            return;
        }
        // Back view for the things worn on the back
        float facing = category(item) == 1 || category(item) == 2 ? 155F : -20F;
        TitleScreen.character(small, tryOn(item, true), (int) cx, feet, s, facing, (int) cx,
                (int) (feet - s * 1.6F), time);
    }

    private void button(int mouseX, int mouseY, float bx, float by, float bw, float bh, String text, int color) {
        boolean hover = over(mouseX, mouseY, bx, by, bw, bh);
        Ui.round(bx, by, bw, bh, 6, hover ? NovaClient.accentColor() : color);
        Type.REGULAR.centered(Type.REGULAR.trim(text, 8.5F, bw - 6), bx + bw / 2, by + bh / 2 - 3, 8.5F, 0xFFFFFFFF);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        int accent = NovaClient.accentColor();
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xB0000000);
        Ui.round(x, y, w, h, 12, Ui.bg());
        Ui.round(x + 2, y + 2, 96, h - 4, 10, Ui.side());

        Type.BOLD.draw("Wardrobe", x + 10, y + 10, 12F, 0xFFFFFFFF);
        for (int i = 0; i < CATEGORIES.length; i++) {
            int rowY = categoryY(i);
            boolean hover = over(mouseX, mouseY, x + 4, rowY, 92, rowHeight());
            if (page == i) Ui.round(x + 4, rowY, 92, rowHeight(), 6, accent);
            else if (hover) Ui.round(x + 4, rowY, 92, rowHeight(), 6, Ui.cardHover());
            Type.icon(SYMBOLS[i], x + 15, rowY + rowHeight() / 2, 8.5F, page == i ? 0xFFFFFFFF : 0xFFB8B8C8);
            Type.REGULAR.draw(CATEGORIES[i], x + 25, rowY + rowHeight() / 2 - 3, 7.5F, page == i ? 0xFFFFFFFF : 0xFFC8C8D6);
        }
        button(mouseX, mouseY, x + 4, y + h - 24, 92, 18, "Back", Ui.card());

        Type.BOLD.draw(CATEGORIES[page], gridX, y + 10, 11F, 0xFFFFFFFF);
        String coins = Shop.coins() + " coins";
        float coinW = Type.BOLD.width(coins, 9F) + 24;
        Ui.round(x + w - coinW - 8, y + 6, coinW, 16, 8, 0x40FFC830);
        Type.icon(Icons.COINS, x + w - coinW + 1, y + 14, 9F, 0xFFFFD23F);
        Type.BOLD.draw(coins, x + w - coinW + 10, y + 11, 9F, 0xFFFFD23F);

        if (page < SKIN) grid(mouseX, mouseY, time, accent);
        else if (page == SKIN) skinPage(mouseX, mouseY);
        else if (page == WHEEL) wheelPage(mouseX, mouseY, time);
        else questPage(accent);
        if (page != WHEEL && page != QUESTS) panel(mouseX, mouseY, time);
        if (!status.isEmpty() && page != QUESTS) {
            Type.REGULAR.draw(Type.REGULAR.trim(status, 8F, page == WHEEL ? w - 110 : gridW), gridX, y + h - (page == WHEEL ? 42 : 12), 8F,
                    0xFFFFE49A);
        }
        if (page == WHEEL && revealedAt != 0) reveal(mouseX, mouseY, time);
    }

    private void grid(int mouseX, int mouseY, float time, int accent) {
        Ui.round(gridX, y + 26, gridW - 78, 16, 6, Ui.card());
        Type.icon(Icons.MAGNIFYING_GLASS, gridX + 9, y + 34, 8F, 0xFF8888A0);
        search.xPosition = gridX + 18;
        search.yPosition = y + 30;
        search.width = gridW - 100;
        search.drawTextBox();
        if (search.getText().isEmpty() && !search.isFocused()) {
            Type.REGULAR.draw("Search", gridX + 18, y + 31, 8F, 0xFF70708A);
        }
        button(mouseX, mouseY, gridX + gridW - 72, y + 26, 72, 16, SHOW[show], Ui.card());

        scrollTarget = Math.max(0, Math.min(maxScroll(), scrollTarget));
        scroll += (scrollTarget - scroll) * 0.3F;
        clip(gridX, gridY, gridW, gridH);
        for (int i = 0; i < entries.size(); i++) {
            float cy = cardY(i);
            if (cy + CARD_H < gridY || cy > gridY + gridH) continue;
            Shop.Item item = entries.get(i);
            int cx = cardX(i);
            boolean hover = over(mouseX, mouseY, cx, cy, cardW, CARD_H)
                    && over(mouseX, mouseY, gridX, gridY, gridW, gridH);
            boolean on = wearing(item) && Shop.owns(item);
            Ui.round(cx, cy, cardW, CARD_H, 7, on ? 0xFF16402A : hover || item == selected ? Ui.cardHover() : Ui.card());
            if (item == selected) Ui.round(cx + 8, cy + CARD_H - 2.5F, cardW - 16, 2, 1, accent);
            Ui.round(cx + 4, cy + 4, 5, 5, 2.5F, Shop.RARITY_COLORS[item.rarity]);
            // The preview stays inside both its card and the list
            float top = Math.max(gridY, cy + 2);
            clip(cx, top, cardW, Math.min(gridY + gridH, cy + CARD_H - 22) - top);
            picture(item, cx + cardW / 2F, cy + CARD_H - 25, 25F, time);
            clip(gridX, gridY, gridW, gridH);
            Type.REGULAR.centered(Type.REGULAR.trim(title(item), 7.5F, cardW - 6), cx + cardW / 2F, cy + CARD_H - 20,
                    7.5F, 0xFFFFFFFF);
            String note = on ? "Equipped" : Shop.owns(item) ? "Owned" : item.price > 0 ? item.price + " coins" : "Wheel only";
            Type.REGULAR.centered(note, cx + cardW / 2F, cy + CARD_H - 11, 7F,
                    on ? 0xFF6CFF9C : Shop.owns(item) ? 0xFF9A9AB0 : 0xFFFFD23F);
            if (!Shop.owns(item)) Type.icon(Icons.LOCK, cx + cardW - 8, cy + 8, 7F, 0xFFFFD23F);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        if (entries.isEmpty()) {
            Type.REGULAR.centered("Nothing here", gridX + gridW / 2F, gridY + 30, 10F, 0xFF888899);
        }
        if (maxScroll() > 0) {
            float bar = Math.max(20F, gridH * gridH / (gridH + maxScroll()));
            Ui.round(gridX + gridW - 5, gridY, 4, gridH, 2, Ui.card());
            Ui.round(gridX + gridW - 5, gridY + (gridH - bar) * scroll / maxScroll(), 4, bar, 2, accent);
        }
    }

    /** The big preview: what you have on, trying the chosen item too. */
    private void panel(int mouseX, int mouseY, float time) {
        Ui.round(panelX, y + 26, panelW, h - 32, 9, Ui.side());
        Shop.Item item = page < SKIN ? selected : null;
        float feet = y + h - (item != null ? 66 : 20);
        float s = Math.min(62F, (h - 110) / 2.6F);
        boolean back = item != null && (category(item) == 1 || category(item) == 2);
        clip(panelX, y + 27, panelW, h - 34);
        TitleScreen.character(cosmetics, tryOn(item, false), panelX + panelW / 2, feet, s,
                back ? turn + 180F : turn, mouseX, mouseY, time);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        if (item == null) return;
        float mid = panelX + panelW / 2F;
        Type.BOLD.centered(Type.BOLD.trim(title(item), 9.5F, panelW - 8), mid, y + h - 54, 9.5F, 0xFFFFFFFF);
        Type.REGULAR.centered(Shop.RARITIES[item.rarity], mid, y + h - 42, 8F, Shop.RARITY_COLORS[item.rarity]);
        button(mouseX, mouseY, panelX + 8, y + h - 30, panelW - 16, 22, action(item),
                Shop.owns(item) ? wearing(item) ? 0xFF6A1E28 : 0xFF1F7A3A : 0xFF7A5A10);
    }

    private void skinPage(int mouseX, int mouseY) {
        Type.REGULAR.draw("Download a skin by username", gridX + 8, gridY + 10, 8.5F, 0xFFBBBBCC);
        nameField.drawTextBox();
        String[] labels = {"Download", "Open skin folder", "Use file from folder", "Arms: " + (Sync.slim ? "Slim" : "Wide"),
                "Default skin", "Sharing and group code"};
        for (int i = 0; i < labels.length; i++) {
            button(mouseX, mouseY, gridX + 8, gridY + 44 + i * 23, Math.min(150, gridW - 16), 20, labels[i], Ui.card());
        }
    }

    private void questPage(int accent) {
        int wide = x + w - 8 - gridX;
        float step = Math.min(34F, (h - 40) / (float) Shop.QUESTS.length);
        for (int i = 0; i < Shop.QUESTS.length; i++) {
            Shop.Quest quest = Shop.QUESTS[i];
            float rowY = y + 30 + i * step;
            int done = Shop.progress(quest);
            boolean finished = done >= quest.goal;
            Ui.round(gridX, rowY, wide, step - 3, 6, finished ? 0xFF16402A : Ui.card());
            Type.icon(finished ? Icons.CHECK : Icons.TROPHY, gridX + 12, rowY + (step - 3) / 2, 10F,
                    finished ? 0xFF6CFF9C : 0xFFFFD23F);
            Type.REGULAR.draw(quest.name, gridX + 24, rowY + 5, 8.5F, 0xFFFFFFFF);
            Ui.round(gridX + 24, rowY + step - 11, wide - 124, 3, 1.5F, 0x30FFFFFF);
            Ui.round(gridX + 24, rowY + step - 11, Math.max(3F, (wide - 124) * done / (float) quest.goal), 3, 1.5F, accent);
            Type.BOLD.right(finished ? "DONE" : done + "/" + quest.goal + "    +" + quest.reward, gridX + wide - 10,
                    rowY + step / 2 - 4, 8.5F, 0xFFFFD23F);
        }
    }

    private void wheelPage(int mouseX, int mouseY, float time) {
        int area = x + w - 8 - gridX;
        float t = spinStart == 0 ? 1F : (Minecraft.getSystemTime() - spinStart) / SPIN_MILLIS;
        if (spinStart != 0) {
            float ease = 1F - (float) Math.pow(1F - Math.min(1F, t), 4);
            angle = spinFrom + (spinTo - spinFrom) * ease;
        } else if (prize == null) {
            angle = time * 10F % 360F;
        }
        float size = 360F / SLICES.length;
        int under = (int) (angle / size);
        if (spinStart != 0 && under != tick) {
            tick = under;
            kick = 1F;
            sound("gui.button.press", 1.6F + t * 0.4F);
        }
        kick *= 0.82F;
        if (spinStart != 0 && t >= 1F) {
            spinStart = 0;
            revealedAt = Minecraft.getSystemTime();
            sound(prize.rarity >= 3 ? "random.levelup" : "random.orb", 1F);
        }

        float cx = gridX + area / 2F;
        float r = Math.max(30F, Math.min((h - 86) / 2F, area / 2F - 78));
        float cy = y + 38 + r;
        // Layers of glow behind the wheel
        for (int i = 5; i > 0; i--) {
            disc(cx, cy, r + i * 5, (NovaClient.accentColor() & 0xFFFFFF) | 0x10000000);
        }
        disc(cx, cy + 3, r + 7, 0x80000000);
        disc(cx, cy, r + 7, 0xFFC99A2E);
        disc(cx, cy, r + 4, 0xFF1A1A22);
        for (int i = 0; i < SLICES.length; i++) {
            int c = Shop.RARITY_COLORS[SLICES[i]];
            int dark = 0xFF000000 | ((c >> 1) & 0x7F7F7F);
            sector(cx, cy, r * 0.2F, r, angle + i * size, size - 0.8F, dark, i % 2 == 0 ? c : mix(c, 0xFFFFFFFF, 0.18F));
        }
        for (int i = 0; i < SLICES.length; i++) {
            double a = Math.toRadians(angle + (i + 0.5F) * size - 90);
            int rarity = SLICES[i];
            char symbol = rarity == 0 ? Icons.SHIRT : rarity == 1 ? Icons.STAR : rarity == 2 ? Icons.FIRE
                    : rarity == 3 ? Icons.TROPHY : Icons.MODULES[18];
            Type.icon(symbol, cx + (float) Math.cos(a) * r * 0.74F, cy + (float) Math.sin(a) * r * 0.74F, r * 0.13F,
                    0xFFFFFFFF);
        }
        // Lights chasing round the rim
        for (int i = 0; i < 32; i++) {
            boolean lit = ((int) (time * (spinStart != 0 ? 16 : 3)) + i) % 4 == 0;
            double a = i * Math.PI / 16;
            disc(cx + (float) Math.cos(a) * (r + 5.5F), cy + (float) Math.sin(a) * (r + 5.5F), lit ? 2.2F : 1.4F,
                    lit ? 0xFFFFFFFF : 0xFF8A6A20);
        }
        disc(cx, cy, r * 0.23F, 0xFFC99A2E);
        disc(cx, cy, r * 0.19F, 0xFF16161C);
        Badge.logo(cx - r * 0.17F, cy - r * 0.17F, r * 0.34F);
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy - r - 10, 0);
        GlStateManager.rotate(-kick * 22F, 0F, 0F, 1F);
        triangle(-9, -5, 0, 18, 9, -5, 0xFFFFFFFF);
        triangle(-6, -3, 0, 13, 6, -3, 0xFFFF3D6E);
        GlStateManager.popMatrix();

        int[] odds = Shop.chances();
        int total = Math.max(1, odds[0] + odds[1] + odds[2] + odds[3] + odds[4]);
        for (int i = 0; i < 5; i++) {
            float rowY = y + 40 + i * 16;
            Ui.round(x + w - 76, rowY - 3, 68, 13, 5, Ui.card());
            Ui.round(x + w - 72, rowY + 1, 5, 5, 2.5F, Shop.RARITY_COLORS[i]);
            Type.REGULAR.draw(Shop.RARITIES[i], x + w - 64, rowY + 1, 7F, 0xFFFFFFFF);
            Type.REGULAR.right(odds[i] == 0 ? "done" : Math.round(odds[i] * 100F / total) + "%", x + w - 11, rowY + 1, 7F, 0xFFAAAABB);
        }
        int[] left = {Shop.legendaryIn(), Shop.mythicIn()};
        boolean[] any = {odds[3] + odds[4] > 0, odds[4] > 0};
        for (int i = 0; i < 2; i++) {
            float rowY = y + 130 + i * 30;
            int color = Shop.RARITY_COLORS[3 + i];
            int goal = i == 0 ? Shop.LEGENDARY_PITY : Shop.MYTHIC_PITY;
            Ui.round(x + w - 76, rowY - 3, 68, 26, 5, Ui.card());
            Type.REGULAR.draw(i == 0 ? "Legendary in" : "Mythic in", x + w - 72, rowY + 1, 6.5F, 0xFFBBBBCC);
            Type.BOLD.right(any[i] ? String.valueOf(left[i]) : "done", x + w - 11, rowY + 1, 7.5F, color);
            Ui.round(x + w - 72, rowY + 14, 60, 3, 1.5F, 0x30FFFFFF);
            Ui.round(x + w - 72, rowY + 14, Math.max(3F, 60F * (goal - left[i] + 1) / goal), 3, 1.5F, color);
        }
        button(mouseX, mouseY, cx - 55, y + h - 30, 110, 22,
                spinStart != 0 ? "Spinning..." : "SPIN  " + Shop.SPIN_COST, 0xFF8A6A10);
    }

    /** The prize, shown big over everything with turning rays and confetti. */
    private void reveal(int mouseX, int mouseY, float time) {
        float in = Math.min(1F, (Minecraft.getSystemTime() - revealedAt) / 350F);
        float grow = 1F + (float) Math.sin(in * Math.PI) * 0.08F - (1F - in) * 0.4F;
        int color = Shop.RARITY_COLORS[prize.rarity];
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 500);
        drawRect(0, 0, width, height, (int) (in * 200) << 24);
        float cx = width / 2F;
        float cy = height / 2F;
        for (int i = 0; i < 14; i++) {
            sector(cx, cy - 10, 0, 240, time * 25 + i * 360F / 14, 11, (color & 0xFFFFFF), (color & 0xFFFFFF) | 0x55000000);
        }
        Ui.round(cx - 75 * grow, cy - 88 * grow, 150 * grow, 176 * grow, 12, Ui.bg());
        Ui.round(cx - 40 * grow, cy - 88 * grow, 80 * grow, 3, 1.5F, color);
        Type.BOLD.centered(Shop.RARITIES[prize.rarity].toUpperCase(), cx, cy - 78, 11F, color);
        GlStateManager.popMatrix();

        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 500);
        picture(prize, cx, cy + 26, 34F, time);
        Type.BOLD.centered(title(prize), cx, cy + 34, 10F, 0xFFFFFFFF);
        Type.REGULAR.centered("New in your wardrobe", cx, cy + 49, 8F, 0xFF6CFF9C);
        String[] labels = {wearing(prize) ? "Wearing it" : "Wear it", "Spin again", "Close"};
        for (int i = 0; i < 3; i++) {
            float[] b = revealButton(i);
            button(mouseX, mouseY, b[0], b[1], b[2], b[3], labels[i], i == 0 ? 0xFF1F7A3A : 0xFF33333F);
        }
        float age = (Minecraft.getSystemTime() - revealedAt) / 1000F;
        for (int i = 0; i < 20 + prize.rarity * 25 && age < 3F; i++) {
            float px = cx + (float) Math.cos(i * 2.39996) * (40 + (i % 9) * 22) * Math.min(1F, age * 2F);
            float py = cy - 40 + (float) Math.sin(i * 2.39996) * 60 * Math.min(1F, age * 2F) + age * age * (20 + i % 5 * 9);
            Ui.round(px, py, 3, 4, 1, java.awt.Color.HSBtoRGB(i / 13F, 0.7F, 1F));
        }
        GlStateManager.popMatrix();
    }

    private static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            out |= (int) (from + ((b >> shift & 255) - from) * t) << shift;
        }
        return out;
    }

    private static void beginShapes() {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    private static void endShapes() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static void vertex(WorldRenderer wr, double px, double py, int color) {
        wr.pos(px, py, 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    private static void disc(float cx, float cy, float r, int color) {
        Ui.round(cx - r, cy - r, r * 2, r * 2, r, color);
        if (r < 12) return;
        // Big circles need more corners than a rounded box gives
        beginShapes();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, cx, cy, color);
        for (int i = 0; i <= 96; i++) {
            double a = i * Math.PI / 48;
            vertex(wr, cx + Math.cos(a) * r, cy + Math.sin(a) * r, color);
        }
        Tessellator.getInstance().draw();
        endShapes();
    }

    private static void triangle(float ax, float ay, float bx, float by, float cx, float cy, int color) {
        beginShapes();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, ax, ay, color);
        vertex(wr, bx, by, color);
        vertex(wr, cx, cy, color);
        Tessellator.getInstance().draw();
        endShapes();
    }

    /** Part of a ring; 0 degrees is straight up, turning clockwise. */
    private static void sector(float cx, float cy, float inner, float outer, float start, float sweep, int near,
                               int far) {
        beginShapes();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        int steps = Math.max(3, (int) (sweep / 4));
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(start + sweep * i / steps - 90);
            vertex(wr, cx + Math.cos(a) * outer, cy + Math.sin(a) * outer, far);
            vertex(wr, cx + Math.cos(a) * inner, cy + Math.sin(a) * inner, near);
        }
        Tessellator.getInstance().draw();
        endShapes();
    }
}
