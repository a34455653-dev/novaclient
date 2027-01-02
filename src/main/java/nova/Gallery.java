package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Your screenshots and the ones friends sent, inside the game, with a button to send them on. */
public class Gallery extends GuiScreen {
    private static final class Picture {
        ResourceLocation texture;
        int width;
        int height;
    }

    private static final Map<String, Picture> thumbs = new HashMap<String, Picture>();
    private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "SEclient gallery");
            t.setDaemon(true);
            return t;
        }
    });

    private final GuiScreen parent;
    private String to = "";
    private boolean fromFriends;
    private final List<File> files = new ArrayList<File>();
    private int scroll;
    private int open = -1;
    private Picture full;
    private File fullFile;
    private boolean sure;

    Gallery(GuiScreen parent) {
        this.parent = parent;
    }

    private File wanted;

    Gallery(GuiScreen parent, String to) {
        this.parent = parent;
        this.to = to;
    }

    /** Opens straight on one picture. */
    Gallery(GuiScreen parent, File file) {
        this.parent = parent;
        this.wanted = file;
        this.fromFriends = file.getParentFile().equals(Sync.received());
    }

    @Override
    public void initGui() {
        // Something new from a friend is shown first
        if (Sync.unseenShots > 0 && wanted == null) fromFriends = true;
        list();
        if (wanted != null) {
            int at = files.indexOf(wanted);
            if (at >= 0) show(at);
            wanted = null;
        }
        if (fromFriends) Sync.unseenShots = 0;
        rebuild();
    }

    private int ticks;

    @Override
    public void updateScreen() {
        // Pictures that arrive while you look appear by themselves
        if (fromFriends && open < 0 && ++ticks % 40 == 0) {
            list();
            Sync.unseenShots = 0;
        }
    }

    private void list() {
        files.clear();
        File[] found = (fromFriends ? Sync.received() : new File(NovaClient.gameDir, "screenshots")).listFiles();
        if (found == null) return;
        for (File f : found) {
            String name = f.getName().toLowerCase();
            if (f.isFile() && (name.endsWith(".png") || name.endsWith(".jpg"))) files.add(f);
        }
        // Newest first
        java.util.Collections.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
    }

    private void rebuild() {
        buttonList.clear();
        int y = height - 26;
        if (open < 0) {
            buttonList.add(new Ui.Button(0, width / 2 - 150, y, 70, 20, "Back"));
            buttonList.add(new Ui.Button(1, width / 2 - 76, y, 100, 20, fromFriends ? "Show mine" : "From friends"));
            buttonList.add(new Ui.Button(2, width / 2 + 28, y, 122, 20, "Open the folder"));
        } else {
            buttonList.add(new Ui.Button(3, width / 2 - 178, y, 50, 20, "Back"));
            buttonList.add(new Ui.Button(4, width / 2 - 124, y, 24, 20, "<"));
            buttonList.add(new Ui.Button(5, width / 2 - 96, y, 24, 20, ">"));
            buttonList.add(new Ui.Button(6, width / 2 - 68, y, 110, 20, "To: " + (to.isEmpty() ? "Everyone" : to)));
            buttonList.add(new Ui.Button(7, width / 2 + 46, y, 66, 20, "Send"));
            buttonList.add(new Ui.Button(8, width / 2 + 116, y, 62, 20, sure ? "Sure?" : "Delete"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id != 8) sure = false;
        if (id == 0) {
            mc.displayGuiScreen(parent);
            return;
        } else if (id == 1) {
            fromFriends = !fromFriends;
            scroll = 0;
            list();
        } else if (id == 2) {
            File folder = fromFriends ? Sync.received() : new File(NovaClient.gameDir, "screenshots");
            folder.mkdirs();
            Sys.openURL(folder.toURI().toString());
        } else if (id == 3) {
            close();
        } else if (id == 4) {
            show(open - 1);
        } else if (id == 5) {
            show(open + 1);
        } else if (id == 6) {
            String[] friends = NovaClient.friends();
            int next = Arrays.asList(friends).indexOf(to) + 1;
            to = next < friends.length ? friends[next] : "";
        } else if (id == 7) {
            Sync.sendShot(to, files.get(open));
        } else if (id == 8) {
            if (!sure) sure = true;
            else {
                sure = false;
                File gone = files.get(open);
                if (gone.delete()) {
                    thumbs.remove(gone.getPath());
                    close();
                    list();
                }
            }
        }
        rebuild();
    }

    private void show(int index) {
        if (files.isEmpty()) return;
        open = (index + files.size()) % files.size();
        free();
        fullFile = files.get(open);
        full = load(fullFile, 1920);
    }

    private void close() {
        open = -1;
        free();
    }

    /** Big pictures are let go as soon as they are not on screen. */
    private void free() {
        if (full != null && full.texture != null) mc.getTextureManager().deleteTexture(full.texture);
        full = null;
        fullFile = null;
    }

    @Override
    public void onGuiClosed() {
        free();
    }

    /** Reads a picture on another thread; its texture appears when ready. */
    private Picture load(final File file, final int width) {
        final Picture picture = new Picture();
        LOADER.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    BufferedImage image = ImageIO.read(file);
                    if (image == null) return;
                    final BufferedImage small = Pictures.shrink(image, width);
                    Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                        @Override
                        public void run() {
                            // A big picture that is no longer wanted is not uploaded
                            if (width > 300 && picture != full) return;
                            picture.width = small.getWidth();
                            picture.height = small.getHeight();
                            picture.texture = Minecraft.getMinecraft().getTextureManager()
                                    .getDynamicTextureLocation("seshot", new DynamicTexture(small));
                        }
                    });
                } catch (IOException ignored) {
                    // The box stays empty
                }
            }
        });
        return picture;
    }

    private int columns() {
        return Math.max(2, (width - 20) / 110);
    }

    private int visibleRows() {
        return Math.max(1, (height - 60) / 80);
    }

    private int cellX(int n) {
        return (width - columns() * 110) / 2 + (n % columns()) * 110 + 3;
    }

    private int cellY(int n) {
        return 28 + (n / columns() - scroll) * 80;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0 || open >= 0) return;
        int max = Math.max(0, (files.size() + columns() - 1) / columns() - visibleRows());
        scroll = Math.max(0, Math.min(max, scroll + (wheel < 0 ? 1 : -1)));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0 || open >= 0) return;
        for (int n = scroll * columns(); n < files.size() && n < (scroll + visibleRows()) * columns(); n++) {
            if (NovaMenu.inside(mouseX, mouseY, cellX(n), cellY(n), 104, 74)) {
                // The strip along the bottom of a picture sends it straight away
                if (mouseY >= cellY(n) + 58) Sync.sendShot(to, files.get(n));
                else {
                    show(n);
                    rebuild();
                }
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            if (open >= 0) {
                close();
                rebuild();
            } else mc.displayGuiScreen(parent);
        } else if (open >= 0 && (key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT)) {
            show(open + (key == Keyboard.KEY_LEFT ? -1 : 1));
            sure = false;
            rebuild();
        }
    }

    private void picture(Picture p, int bx, int by, int bw, int bh) {
        if (p == null || p.texture == null) {
            Type.REGULAR.centered("Loading...", bx + bw / 2F, by + bh / 2F - 3, 8F, 0xFF888899);
            return;
        }
        float scale = Math.min(bw / (float) p.width, bh / (float) p.height);
        int w = (int) (p.width * scale);
        int h = (int) (p.height * scale);
        GlStateManager.color(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(p.texture);
        Gui.drawModalRectWithCustomSizedTexture(bx + (bw - w) / 2, by + (bh - h) / 2, 0, 0, w, h, w, h);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (mc.theWorld == null) TitleScreen.scene(width, height);
        drawRect(0, 0, width, height, 0xD0000000);
        Type.BOLD.centered(fromFriends ? "Screenshots from friends" : "My screenshots", width / 2F, 10, 12F, 0xFFFFFFFF);
        if (open >= 0 && open < files.size()) {
            picture(full, 10, 26, width - 20, height - 74);
            Type.REGULAR.centered(fullFile.getName(), width / 2F, height - 44, 8F, 0xFFAAAABB);
        } else {
            for (int n = scroll * columns(); n < files.size() && n < (scroll + visibleRows()) * columns(); n++) {
                int cx = cellX(n);
                int cy = cellY(n);
                boolean hover = NovaMenu.inside(mouseX, mouseY, cx, cy, 104, 74);
                Ui.round(cx, cy, 104, 74, 6, hover ? 0xFF000000 | NovaClient.accentColor() : Ui.card());
                String key = files.get(n).getPath();
                Picture p = thumbs.get(key);
                if (p == null) thumbs.put(key, p = load(files.get(n), 256));
                picture(p, cx + 2, cy + 2, 100, 70);
                if (hover) {
                    Gui.drawRect(cx + 2, cy + 58, cx + 102, cy + 72,
                            mouseY >= cy + 58 ? 0xFF000000 | NovaClient.accentColor() : 0xD0000000);
                    Type.BOLD.centered("Send to " + (to.isEmpty() ? "everyone" : to), cx + 52, cy + 62, 7.5F, 0xFFFFFFFF);
                }
            }
            if (files.isEmpty()) {
                Type.REGULAR.centered(fromFriends ? "Nothing sent to you yet" : "No screenshots yet - press F2 in game",
                        width / 2F, height / 2F - 4, 10F, 0xFF9999AA);
            }
        }
        // What happened to a screenshot you sent
        synchronized (Sync.chat) {
            if (!Sync.chat.isEmpty()) {
                Type.REGULAR.centered(net.minecraft.util.StringUtils.stripControlCodes(Sync.chat.get(Sync.chat.size() - 1)),
                        width / 2F, height - 36, 8F, 0xFFFFE49A);
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
