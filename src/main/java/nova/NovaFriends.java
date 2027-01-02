package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StringUtils;
import net.minecraft.world.WorldSettings;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Friends list with a chat that works on any server, plus opening your world to friends. */
public class NovaFriends extends GuiScreen {
    private final GuiScreen parent;
    private final List<String> friends = new ArrayList<String>();
    private GuiTextField name;
    private GuiTextField message;
    private String to = "";
    private int page;
    private int x, y, w, h, perPage;
    private boolean picking;
    private int back;
    /** Where each screenshot message was drawn, so it can be clicked. */
    private final List<int[]> spots = new ArrayList<int[]>();
    private final List<java.io.File> spotFiles = new ArrayList<java.io.File>();

    NovaFriends(GuiScreen parent) {
        this.parent = parent;
    }

    /** Friends on the left, chat on the right, buttons along the bottom. */
    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        w = Math.min(width - 12, 430);
        h = Math.min(height - 12, 236);
        x = (width - w) / 2;
        y = (height - h) / 2;
        perPage = Math.max(1, (h - 96) / 20);
        friends.clear();
        friends.addAll(Arrays.asList(NovaClient.friends()));
        String typedName = name == null ? "" : name.getText();
        String typedMessage = message == null ? "" : message.getText();
        name = new GuiTextField(0, fontRendererObj, x + 10, y + 26, 108, 16);
        name.setMaxStringLength(16);
        name.setText(typedName);
        message = new GuiTextField(1, fontRendererObj, x + 180, y + h - 52, w - 260, 16);
        message.setMaxStringLength(180);
        message.setText(typedMessage);
        message.setFocused(true);
        rebuild();
    }

    private void rebuild() {
        page = Math.max(0, Math.min(page, (friends.size() - 1) / perPage));
        buttonList.clear();
        buttonList.add(new Ui.Button(1, x + 122, y + 24, 44, 20, "Add"));
        for (int row = 0; row < perPage && page * perPage + row < friends.size(); row++) {
            int rowY = y + 48 + row * 20;
            buttonList.add(new Ui.Button(100 + row, x + 74, rowY, 34, 18, "Chat"));
            buttonList.add(new Ui.Button(200 + row, x + 110, rowY, 38, 18, "Party"));
            buttonList.add(new Ui.Button(300 + row, x + 150, rowY, 16, 18, "X"));
        }
        buttonList.add(new Ui.Button(3, x + 10, y + h - 52, 20, 18, "<"));
        buttonList.add(new Ui.Button(4, x + 32, y + h - 52, 20, 18, ">"));
        buttonList.add(new Ui.Button(5, x + w - 54, y + h - 54, 46, 20, "Send"));
        buttonList.add(new Ui.Button(9, x + w - 74, y + h - 54, 18, 20, ""));
        buttonList.add(new Ui.Button(2, x + 10, y + h - 26, 60, 20, "Back"));
        buttonList.add(new Ui.Button(8, x + 76, y + h - 26, 92, 20, Sync.unseenShots > 0 ? "New shot!" : "Screenshots"));
        if (!to.isEmpty()) buttonList.add(new Ui.Button(6, x + 180, y + h - 26, 110, 20, "Talk to everyone"));
        if (mc.isSingleplayer()) buttonList.add(new Ui.Button(7, x + w - 88, y + h - 26, 80, 20, "Open world"));
    }

    private void add() {
        String text = name.getText().trim();
        if (!text.matches("[A-Za-z0-9_]{1,16}") || friends.contains(text)) return;
        friends.add(text);
        name.setText("");
        save();
    }

    private void save() {
        NovaClient.saveFriends(friends.toArray(new String[0]));
        rebuild();
    }

    private void send() {
        if (message.getText().trim().isEmpty()) return;
        Sync.say(to, Emoji.convert(message.getText()));
        message.setText("");
        picking = false;
        back = 0;
    }

    /** Vanilla "Open to LAN", then shows the addresses a friend can type in. */
    private void openWorld() {
        String port = mc.getIntegratedServer().shareToLAN(WorldSettings.GameType.SURVIVAL, false);
        if (port == null) {
            say("Could not open the world");
            return;
        }
        say("World is open. Friends on your Wi-Fi or VPN use Direct Connect with:");
        try {
            for (NetworkInterface face : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!face.isUp() || face.isLoopback()) continue;
                for (InetAddress address : Collections.list(face.getInetAddresses())) {
                    if (address instanceof Inet4Address) say("  " + address.getHostAddress() + ":" + port);
                }
            }
        } catch (IOException e) {
            say("  your IP address, port " + port);
        }
        mc.displayGuiScreen(null);
    }

    private void say(String text) {
        mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7d[Moon Client]\u00a7r " + text));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id == 1) add();
        else if (id == 2) mc.displayGuiScreen(parent);
        else if (id == 3 && page > 0) {
            page--;
            rebuild();
        } else if (id == 4 && (page + 1) * perPage < friends.size()) {
            page++;
            rebuild();
        } else if (id == 5) send();
        else if (id == 6) {
            to = "";
            rebuild();
        } else if (id == 7) openWorld();
        else if (id == 9) picking = !picking;
        else if (id == 8) mc.displayGuiScreen(new Gallery(this, to));
        else if (id >= 100) {
            int index = page * perPage + id % 100;
            String friend = friends.get(index);
            if (id >= 300) {
                friends.remove(index);
                save();
            } else if (id >= 200) {
                mc.displayGuiScreen(new GuiChat("/party invite " + friend));
            } else {
                to = friend;
                rebuild();
            }
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (key == Keyboard.KEY_RETURN) {
            if (name.isFocused()) add();
            else send();
        } else if (!name.textboxKeyTyped(c, key)) message.textboxKeyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button == 0 && picking) {
            for (int i = 0; i < Emoji.CODES.length; i++) {
                if (NovaMenu.inside(mouseX, mouseY, pickX(i), pickY(i), 18, 18)) {
                    String text = message.getText();
                    if (text.length() + Emoji.CODES[i].length() < 180) {
                        message.setText(text + (text.isEmpty() || text.endsWith(" ") ? "" : " ") + Emoji.CODES[i] + " ");
                    }
                    message.setFocused(true);
                    return;
                }
            }
        }
        if (button == 0) {
            for (int i = 0; i < spots.size(); i++) {
                int[] s = spots.get(i);
                if (NovaMenu.inside(mouseX, mouseY, s[0], s[1], s[2], s[3]) && spotFiles.get(i).isFile()) {
                    mc.displayGuiScreen(new Gallery(this, spotFiles.get(i)));
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
        name.mouseClicked(mouseX, mouseY, button);
        message.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xA0000000);
        Ui.round(x, y, w, h, 9, Ui.bg());
        Ui.round(x + 174, y + 22, w - 182, h - 82, 5, Ui.side());
        drawString(fontRendererObj, "Friends", x + 10, y + 9, NovaClient.accentColor());
        drawString(fontRendererObj, to.isEmpty() ? "Group chat" : "Chat with " + to, x + 180, y + 9, 0xFFFFFF);
        name.drawTextBox();
        if (friends.isEmpty()) drawString(fontRendererObj, "Type a name, press Add", x + 10, y + 54, 0x888899);
        for (int row = 0; row < perPage && page * perPage + row < friends.size(); row++) {
            String friend = friends.get(page * perPage + row);
            boolean here = Sync.players.containsKey(friend.toLowerCase())
                    || (mc.getNetHandler() != null && mc.getNetHandler().getPlayerInfo(friend) != null);
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(friend, 60), x + 10, y + 53 + row * 20,
                    here ? 0x55FF55 : 0xAAAAAA);
        }
        chat();
        message.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
        Emoji.draw(0, x + w - 71, y + h - 50, 12);
        if (picking) {
            Ui.round(pickX(0) - 5, pickY(0) - 5, 8 * 20 + 8, 3 * 20 + 8, 7, 0xFF101018);
            for (int i = 0; i < Emoji.CODES.length; i++) {
                if (NovaMenu.inside(mouseX, mouseY, pickX(i), pickY(i), 18, 18)) {
                    Ui.round(pickX(i), pickY(i), 18, 18, 4, 0xFF000000 | NovaClient.accentColor());
                }
                Emoji.draw(i, pickX(i) + 2, pickY(i) + 2, 14);
            }
        }
    }

    private int pickX(int i) {
        return x + w - 172 + (i % 8) * 20;
    }

    private int pickY(int i) {
        return y + h - 120 + (i / 8) * 20;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = org.lwjgl.input.Mouse.getEventDWheel();
        if (wheel != 0) back = Math.max(0, back + (wheel > 0 ? 1 : -1));
    }

    /** Messages as bubbles, yours on the right, newest at the bottom. */
    private void chat() {
        spots.clear();
        spotFiles.clear();
        int left = x + 178;
        int right = x + w - 12;
        int top = y + 25;
        int bottom = y + h - 62;
        if (Sync.code.isEmpty()) {
            int row = top + 4;
            for (Object line : fontRendererObj.listFormattedStringToWidth(
                    "To chat, you and your friend set the same group code in Skins & Sync.", w - 194)) {
                drawString(fontRendererObj, (String) line, left + 4, row, 0xFFE49A);
                row += 10;
            }
            return;
        }
        List<String> lines;
        synchronized (Sync.chat) {
            lines = new ArrayList<String>(Sync.chat);
        }
        back = Math.min(back, Math.max(0, lines.size() - 1));
        int at = bottom;
        for (int n = lines.size() - 1 - back; n >= 0; n--) {
            String line = lines.get(n);
            String plain = StringUtils.stripControlCodes(line);
            java.io.File file = Sync.shotLines.get(line);
            int split = plain.indexOf(": ");
            String who = split > 0 ? plain.substring(0, split) : "";
            String text = split > 0 ? plain.substring(split + 2) : plain;
            boolean mine = who.equals("me") || who.startsWith("me to ");
            if (file != null) text = mine ? "Screenshot sent - click to see" : "Screenshot - click to open";
            List<Emoji.Row> rows = Emoji.wrap(text, (right - left) * 3 / 4);
            int wide = 0;
            for (Emoji.Row row : rows) wide = Math.max(wide, row.width);
            boolean named = !mine && !who.isEmpty();
            if (named) wide = Math.max(wide, fontRendererObj.getStringWidth(who));
            int tall = rows.size() * 11 + (named ? 10 : 0) + 5;
            at -= tall + 3;
            if (at < top) break;
            int bx = mine ? right - wide - 10 : left;
            int color = who.isEmpty() ? 0xB0303038 : mine ? 0xE0000000 | (NovaClient.accentColor() & 0xFFFFFF) : 0xE02A2A36;
            if (file != null) color = 0xE0204A7A;
            Ui.round(bx, at, wide + 10, tall, 5, color);
            int row = at + 4;
            if (named) {
                drawString(fontRendererObj, who, bx + 5, row, 0x55FFFF);
                row += 10;
            }
            for (Emoji.Row r : rows) {
                Emoji.draw(r, bx + 5, row, 0xFFFFFF);
                row += 11;
            }
            if (file != null) {
                spots.add(new int[]{bx, at, wide + 10, tall});
                spotFiles.add(file);
            }
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
