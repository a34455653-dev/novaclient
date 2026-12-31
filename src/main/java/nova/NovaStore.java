package nova;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Searches Modrinth and shows 1.8.9 mods or resource packs as picture cards. */
public class NovaStore extends GuiScreen {
    private static final String API = "https://api.modrinth.com/v2/";
    private static final ExecutorService IMAGES = Executors.newFixedThreadPool(3, runnable -> {
        Thread thread = new Thread(runnable, "SEclient images");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<String, ResourceLocation> PICTURES = new HashMap<String, ResourceLocation>();

    private static final class Entry {
        String id;
        String title;
        String picture;
    }

    private final GuiScreen parent;
    private final boolean mods;
    private final List<Entry> entries = new ArrayList<Entry>();
    private GuiTextField search;
    private String status = "";
    private boolean busy;
    private int page;
    private int columns, rows, cardWidth, cardHeight;

    NovaStore(GuiScreen parent, boolean mods) {
        this.parent = parent;
        this.mods = mods;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        columns = Math.max(2, Math.min(4, (width - 20) / 108));
        rows = 2;
        cardWidth = 102;
        cardHeight = Math.max(56, Math.min(96, (height - 106) / rows));
        String text = search == null ? "" : search.getText();
        search = new GuiTextField(0, fontRendererObj, width / 2 - 100, 24, 140, 18);
        search.setText(text);
        search.setFocused(true);
        buttonList.clear();
        buttonList.add(new Ui.Button(100, width / 2 + 44, 23, 56, 20, "Search"));
        buttonList.add(new Ui.Button(101, width / 2 - 50, height - 26, 100, 20, "Back"));
        buttonList.add(new Ui.Button(102, width / 2 - 108, height - 26, 54, 20, "< Prev"));
        buttonList.add(new Ui.Button(103, width / 2 + 54, height - 26, 54, 20, "Next >"));
        if (entries.isEmpty()) runSearch();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 101) {
            mc.displayGuiScreen(parent);
        } else if (button.id == 100) {
            page = 0;
            runSearch();
        } else if (!busy && button.id == 102 && page > 0) {
            page--;
            runSearch();
        } else if (!busy && button.id == 103 && entries.size() == columns * rows) {
            page++;
            runSearch();
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_RETURN) {
            page = 0;
            runSearch();
        } else if (!search.textboxKeyTyped(c, key)) {
            super.keyTyped(c, key);
        }
    }

    private int cardX(int i) {
        return width / 2 - (columns * (cardWidth + 6) - 6) / 2 + (i % columns) * (cardWidth + 6);
    }

    private int cardY(int i) {
        return 48 + (i / columns) * (cardHeight + 6);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        search.mouseClicked(x, y, button);
        for (int i = 0; button == 0 && i < entries.size() && i < columns * rows; i++) {
            if (NovaMenu.inside(x, y, cardX(i), cardY(i), cardWidth, cardHeight)) {
                download(entries.get(i));
                return;
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xE008080C);
        drawCenteredString(fontRendererObj, mods ? "Mods (1.8.9 Forge)" : "Texture Packs (1.8.9)",
                width / 2, 9, 0xFFFFFF);
        search.drawTextBox();
        for (int i = 0; i < entries.size() && i < columns * rows; i++) {
            Entry entry = entries.get(i);
            int x = cardX(i);
            int y = cardY(i);
            boolean over = NovaMenu.inside(mouseX, mouseY, x, y, cardWidth, cardHeight);
            if (over) Ui.round(x - 1, y - 1, cardWidth + 2, cardHeight + 2, 8, NovaClient.accentColor());
            Ui.round(x, y, cardWidth, cardHeight, 7, Ui.card());
            ResourceLocation picture = PICTURES.get(entry.picture);
            int pictureHeight = cardHeight - 20;
            if (picture != null) {
                GlStateManager.color(1F, 1F, 1F, 1F);
                mc.getTextureManager().bindTexture(picture);
                drawModalRectWithCustomSizedTexture(x + 4, y + 4, 0, 0, cardWidth - 8, pictureHeight - 2,
                        cardWidth - 8, pictureHeight - 2);
            } else {
                drawCenteredString(fontRendererObj, "No preview", x + cardWidth / 2, y + pictureHeight / 2 - 2,
                        0x666677);
            }
            drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(entry.title, cardWidth - 8),
                    x + cardWidth / 2, y + cardHeight - 13, 0xFFFFFF);
        }
        drawCenteredString(fontRendererObj, status, width / 2, height - 38, 0xFFFF55);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setRequestProperty("User-Agent", "SEclient/2.0");
        con.setConnectTimeout(10000);
        con.setReadTimeout(20000);
        return con;
    }

    private static JsonElement json(String url) throws IOException {
        try (InputStream in = open(url).getInputStream()) {
            return new JsonParser().parse(new InputStreamReader(in, "UTF-8"));
        }
    }

    /** Java 8 cannot read WebP, so the wsrv.nl image service converts previews to PNG. */
    private static void loadPicture(final String url) {
        if (url.isEmpty() || PICTURES.containsKey(url)) return;
        PICTURES.put(url, null);
        IMAGES.submit(() -> {
            try (InputStream in = open("https://wsrv.nl/?w=256&h=144&fit=cover&output=png&url="
                    + URLEncoder.encode(url, "UTF-8")).getInputStream()) {
                final BufferedImage image = ImageIO.read(in);
                if (image == null || image.getWidth() > 512 || image.getHeight() > 512) return;
                Minecraft mc = Minecraft.getMinecraft();
                mc.addScheduledTask(() -> PICTURES.put(url,
                        mc.getTextureManager().getDynamicTextureLocation("sepreview", new DynamicTexture(image))));
            } catch (IOException ignored) {
                // The card keeps its "No preview" text
            }
        });
    }

    private static String text(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    /** A screenshot if the project has one, otherwise its icon. */
    private static String picture(JsonObject hit) {
        String featured = text(hit, "featured_gallery");
        if (!featured.isEmpty()) return featured;
        JsonElement gallery = hit.get("gallery");
        if (gallery != null && gallery.isJsonArray() && gallery.getAsJsonArray().size() > 0) {
            return gallery.getAsJsonArray().get(0).getAsString();
        }
        return text(hit, "icon_url");
    }

    private void runSearch() {
        if (busy) return;
        busy = true;
        status = "Searching...";
        final String query = search.getText();
        final int limit = columns * rows;
        new Thread(() -> {
            try {
                String facets = mods
                        ? "[[\"project_type:mod\"],[\"categories:forge\"],[\"versions:1.8.9\"]]"
                        : "[[\"project_type:resourcepack\"],[\"versions:1.8.9\"]]";
                JsonArray hits = json(API + "search?limit=" + limit + "&offset=" + (page * limit)
                        + "&query=" + URLEncoder.encode(query, "UTF-8")
                        + "&facets=" + URLEncoder.encode(facets, "UTF-8"))
                        .getAsJsonObject().getAsJsonArray("hits");
                final List<Entry> found = new ArrayList<Entry>();
                for (JsonElement hit : hits) {
                    Entry entry = new Entry();
                    entry.id = text(hit.getAsJsonObject(), "project_id");
                    entry.title = text(hit.getAsJsonObject(), "title");
                    entry.picture = picture(hit.getAsJsonObject());
                    found.add(entry);
                }
                mc.addScheduledTask(() -> {
                    entries.clear();
                    entries.addAll(found);
                    for (Entry entry : found) loadPicture(entry.picture);
                    status = found.isEmpty() ? "No results" : "Page " + (page + 1) + " - click a card to download";
                    busy = false;
                });
            } catch (Exception e) {
                status = "Search failed: " + e.getClass().getSimpleName();
                busy = false;
            }
        }).start();
    }

    private void download(final Entry entry) {
        if (busy) return;
        busy = true;
        status = "Downloading " + entry.title + "...";
        final File dir = mods ? new File(mc.mcDataDir, "mods")
                : mc.getResourcePackRepository().getDirResourcepacks();
        new Thread(() -> {
            try {
                JsonArray versions = json(API + "project/" + entry.id + "/version?game_versions=%5B%221.8.9%22%5D"
                        + (mods ? "&loaders=%5B%22forge%22%5D" : "")).getAsJsonArray();
                JsonArray files = versions.get(0).getAsJsonObject().getAsJsonArray("files");
                JsonObject file = files.get(0).getAsJsonObject();
                for (JsonElement f : files) {
                    if (f.getAsJsonObject().get("primary").getAsBoolean()) file = f.getAsJsonObject();
                }
                save(file, dir);
                status = mods ? "Installed. Restart the game." : "Installed. Enable it in Resource Packs.";
            } catch (Exception e) {
                status = "Download failed: " + e.getClass().getSimpleName();
            }
            busy = false;
        }).start();
    }

    private void save(JsonObject file, File dir) throws Exception {
        // Keep only the base name so a download cannot escape the target folder
        String name = new File(file.get("filename").getAsString()).getName();
        if (!name.endsWith(mods ? ".jar" : ".zip")) throw new IOException("Unexpected file type");
        File target = new File(dir, name);
        if (target.exists()) return;
        dir.mkdirs();
        File temp = File.createTempFile("seclient", ".part", dir);
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            try (InputStream in = new DigestInputStream(open(file.get("url").getAsString()).getInputStream(), sha1)) {
                Files.copy(in, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : sha1.digest()) hex.append(String.format("%02x", b & 0xff));
            if (!hex.toString().equals(file.getAsJsonObject("hashes").get("sha1").getAsString())) {
                throw new IOException("Checksum mismatch");
            }
            Files.move(temp.toPath(), target.toPath());
        } finally {
            temp.delete();
        }
    }
}
