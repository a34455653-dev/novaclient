package nova;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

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
import java.util.List;

/** Searches Modrinth and downloads 1.8.9 mods or resource packs. */
public class NovaStore extends GuiScreen {
    private static final String API = "https://api.modrinth.com/v2/";

    private final GuiScreen parent;
    private final boolean mods;
    private final List<String> ids = new ArrayList<String>();
    private final List<String> titles = new ArrayList<String>();
    private GuiTextField search;
    private String status = "";
    private boolean busy;
    private int page;

    NovaStore(GuiScreen parent, boolean mods) {
        this.parent = parent;
        this.mods = mods;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        String text = search == null ? "" : search.getText();
        search = new GuiTextField(0, fontRendererObj, width / 2 - 100, 30, 140, 20);
        search.setText(text);
        search.setFocused(true);
        rebuild();
        if (ids.isEmpty()) runSearch();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private void rebuild() {
        buttonList.clear();
        buttonList.add(new Ui.Button(100, width / 2 + 44, 30, 56, 20, "Search"));
        for (int i = 0; i < titles.size(); i++) {
            buttonList.add(new Ui.Button(i, width / 2 - 100, 56 + i * 22, titles.get(i)));
        }
        buttonList.add(new Ui.Button(101, width / 2 - 100, height - 28, "Back"));
        buttonList.add(new Ui.Button(102, width / 2 - 154, height - 28, 50, 20, "< Prev"));
        buttonList.add(new Ui.Button(103, width / 2 + 104, height - 28, 50, 20, "Next >"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 101) mc.displayGuiScreen(parent);
        else if (button.id == 100) {
            page = 0;
            runSearch();
        } else if (button.id == 102 || button.id == 103) {
            if (busy) return;
            if (button.id == 102 && page > 0) page--;
            else if (button.id == 103 && ids.size() == 6) page++;
            else return;
            runSearch();
        }
        else if (button.id < ids.size()) download(ids.get(button.id), titles.get(button.id));
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_RETURN) {
            page = 0;
            runSearch();
        }
        else if (!search.textboxKeyTyped(c, key)) super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        search.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, mods ? "Mods (1.8.9 Forge)" : "Texture Packs (1.8.9)",
                width / 2, 12, 0xFFFFFF);
        drawCenteredString(fontRendererObj, status, width / 2, height - 40, 0xFFFF55);
        search.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setRequestProperty("User-Agent", "NovaClient/1.0");
        con.setConnectTimeout(10000);
        con.setReadTimeout(20000);
        return con;
    }

    private static JsonElement json(String url) throws IOException {
        InputStream in = open(url).getInputStream();
        try {
            return new JsonParser().parse(new InputStreamReader(in, "UTF-8"));
        } finally {
            in.close();
        }
    }

    private void runSearch() {
        if (busy) return;
        busy = true;
        status = "Searching...";
        final String query = search.getText();
        new Thread() {
            @Override
            public void run() {
                try {
                    String facets = mods
                            ? "[[\"project_type:mod\"],[\"categories:forge\"],[\"versions:1.8.9\"]]"
                            : "[[\"project_type:resourcepack\"],[\"versions:1.8.9\"]]";
                    // Six results fit between the search box and the Back button
                    JsonArray hits = json(API + "search?limit=6&offset=" + (page * 6) + "&query=" + URLEncoder.encode(query, "UTF-8")
                            + "&facets=" + URLEncoder.encode(facets, "UTF-8"))
                            .getAsJsonObject().getAsJsonArray("hits");
                    final List<String> newIds = new ArrayList<String>();
                    final List<String> newTitles = new ArrayList<String>();
                    for (JsonElement hit : hits) {
                        newIds.add(hit.getAsJsonObject().get("project_id").getAsString());
                        newTitles.add(hit.getAsJsonObject().get("title").getAsString());
                    }
                    mc.addScheduledTask(new Runnable() {
                        @Override
                        public void run() {
                            ids.clear();
                            ids.addAll(newIds);
                            titles.clear();
                            titles.addAll(newTitles);
                            rebuild();
                            status = newIds.isEmpty() ? "No results" : "Page " + (page + 1) + " - click one to download";
                            busy = false;
                        }
                    });
                } catch (Exception e) {
                    status = "Search failed: " + e.getClass().getSimpleName();
                    busy = false;
                }
            }
        }.start();
    }

    private void download(final String id, final String title) {
        if (busy) return;
        busy = true;
        status = "Downloading " + title + "...";
        final File dir = mods ? new File(mc.mcDataDir, "mods")
                : mc.getResourcePackRepository().getDirResourcepacks();
        new Thread() {
            @Override
            public void run() {
                try {
                    JsonArray versions = json(API + "project/" + id + "/version?game_versions=%5B%221.8.9%22%5D"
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
            }
        }.start();
    }

    private void save(JsonObject file, File dir) throws Exception {
        // Keep only the base name so a download cannot escape the target folder
        String name = new File(file.get("filename").getAsString()).getName();
        if (!name.endsWith(mods ? ".jar" : ".zip")) throw new IOException("Unexpected file type");
        File target = new File(dir, name);
        if (target.exists()) return;
        dir.mkdirs();
        File temp = File.createTempFile("nova", ".part", dir);
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            InputStream in = new DigestInputStream(open(file.get("url").getAsString()).getInputStream(), sha1);
            try {
                Files.copy(in, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } finally {
                in.close();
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
