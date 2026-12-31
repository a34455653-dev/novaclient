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
    private static final int PER_PAGE = 3;

    private final GuiScreen parent;
    private final List<String> friends = new ArrayList<String>();
    private GuiTextField name;
    private GuiTextField message;
    private String to = "";
    private int page;

    NovaFriends(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        friends.clear();
        friends.addAll(Arrays.asList(NovaClient.friends()));
        name = new GuiTextField(0, fontRendererObj, width / 2 - 128, 24, 180, 16);
        name.setMaxStringLength(16);
        message = new GuiTextField(1, fontRendererObj, width / 2 - 128, height - 50, 200, 16);
        message.setMaxStringLength(200);
        message.setFocused(true);
        rebuild();
    }

    private void rebuild() {
        buttonList.clear();
        buttonList.add(new Ui.Button(1, width / 2 + 58, 22, 70, 20, "Add friend"));
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < friends.size(); row++) {
            int y = 46 + row * 20;
            buttonList.add(new Ui.Button(100 + row, width / 2 - 4, y, 44, 18, "Chat"));
            buttonList.add(new Ui.Button(200 + row, width / 2 + 44, y, 60, 18, "Party"));
            buttonList.add(new Ui.Button(300 + row, width / 2 + 108, y, 20, 18, "X"));
        }
        buttonList.add(new Ui.Button(5, width / 2 + 76, height - 52, 52, 20, "Send"));
        buttonList.add(new Ui.Button(6, width / 2 - 128, height - 26, 76, 20, to.isEmpty() ? "To: everyone" : "To everyone"));
        buttonList.add(new Ui.Button(2, width / 2 - 48, height - 26, 46, 20, "Back"));
        buttonList.add(new Ui.Button(3, width / 2 + 2, height - 26, 20, 20, "<"));
        buttonList.add(new Ui.Button(4, width / 2 + 24, height - 26, 20, 20, ">"));
        if (mc.isSingleplayer()) {
            buttonList.add(new Ui.Button(7, width / 2 + 48, height - 26, 80, 20, "Open world"));
        }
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
        mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7d[SEclient]\u00a7r " + text));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id == 1) add();
        else if (id == 2) mc.displayGuiScreen(parent);
        else if (id == 3 && page > 0) {
            page--;
            rebuild();
        } else if (id == 4 && (page + 1) * PER_PAGE < friends.size()) {
            page++;
            rebuild();
        } else if (id == 5) send();
        else if (id == 6) {
            to = "";
            rebuild();
        } else if (id == 7) openWorld();
        else if (id >= 100) {
            int index = page * PER_PAGE + id % 100;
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
        if (key == Keyboard.KEY_RETURN) {
            if (name.isFocused()) add();
            else send();
        } else if (!name.textboxKeyTyped(c, key) && !message.textboxKeyTyped(c, key)) {
            super.keyTyped(c, key);
        }
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        name.mouseClicked(x, y, button);
        message.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xC0000000);
        drawCenteredString(fontRendererObj, "Friends", width / 2, 10, NovaClient.accentColor());
        name.drawTextBox();
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < friends.size(); row++) {
            String friend = friends.get(page * PER_PAGE + row);
            boolean here = Sync.players.containsKey(friend.toLowerCase())
                    || (mc.getNetHandler() != null && mc.getNetHandler().getPlayerInfo(friend) != null);
            drawString(fontRendererObj, friend, width / 2 - 128, 51 + row * 20, here ? 0x55FF55 : 0xAAAAAA);
        }
        // Newest messages sit just above the text box
        int bottom = height - 64;
        synchronized (Sync.chat) {
            int shown = 0;
            for (int i = Sync.chat.size() - 1; i >= 0 && bottom - shown * 10 > 108; i--, shown++) {
                drawString(fontRendererObj, fontRendererObj.trimStringToWidth(Sync.chat.get(i), 256), width / 2 - 128,
                        bottom - shown * 10, 0xEEEEEE);
            }
        }
        String hint = Sync.code.isEmpty() ? "Set a group code in Skins & Sync to chat"
                : "Sending to " + (to.isEmpty() ? "everyone in your group" : to) + " - or type /se hi";
        drawString(fontRendererObj, hint, width / 2 - 128, height - 62 + 10 - 9, Sync.code.isEmpty() ? 0xFFAA55 : 0x9999AA);
        message.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
