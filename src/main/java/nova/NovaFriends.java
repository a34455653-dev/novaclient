package nova;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ChatComponentText;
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
        message = new GuiTextField(1, fontRendererObj, x + 180, y + h - 52, w - 238, 16);
        message.setMaxStringLength(200);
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
        buttonList.add(new Ui.Button(2, x + 10, y + h - 26, 60, 20, "Back"));
        buttonList.add(new Ui.Button(8, x + 76, y + h - 26, 92, 20, "Screenshots"));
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
        Sync.say(to, message.getText());
        message.setText("");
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
        // Wrapped messages, newest at the bottom of the box
        List<String> lines = new ArrayList<String>();
        synchronized (Sync.chat) {
            for (String line : Sync.chat) lines.addAll(fontRendererObj.listFormattedStringToWidth(line, w - 194));
        }
        if (Sync.code.isEmpty()) {
            lines.addAll(fontRendererObj.listFormattedStringToWidth(
                    "To chat, you and your friend set the same group code in Skins & Sync.", w - 194));
        }
        int fit = (h - 90) / 10;
        int first = Math.max(0, lines.size() - fit);
        for (int i = first; i < lines.size(); i++) {
            drawString(fontRendererObj, lines.get(i), x + 180, y + 26 + (i - first) * 10, 0xEEEEEE);
        }
        message.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
