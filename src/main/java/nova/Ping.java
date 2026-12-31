package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ServerAddress;
import net.minecraft.client.network.NetworkPlayerInfo;

import java.net.InetSocketAddress;
import java.net.Socket;

/** Live ping: times a connection to the server, instead of the tab list's slow number. */
final class Ping {
    static final String[] STYLES = {"Bars", "Graph", "Number"};
    static int style;

    private static volatile int measured = -1;
    private static volatile String server = "";
    private static volatile boolean busy;
    private static long next;
    private static final int[] history = new int[30];
    private static int count;

    private static void measure(final String address) {
        long now = System.currentTimeMillis();
        if (!address.equals(server)) {
            server = address;
            measured = -1;
            count = 0;
            next = 0;
        }
        if (busy || now < next) return;
        next = now + 8000;
        busy = true;
        Thread thread = new Thread("SEclient ping") {
            @Override
            public void run() {
                try {
                    ServerAddress a = ServerAddress.fromString(address);
                    Socket socket = new Socket();
                    try {
                        InetSocketAddress target = new InetSocketAddress(a.getIP(), a.getPort());
                        long start = System.nanoTime();
                        socket.connect(target, 3000);
                        int ms = (int) Math.max(1, (System.nanoTime() - start) / 1000000);
                        if (address.equals(server)) {
                            measured = ms;
                            synchronized (history) {
                                history[count % history.length] = ms;
                                count++;
                            }
                        }
                    } finally {
                        socket.close();
                    }
                } catch (Exception e) {
                    measured = -1;
                } finally {
                    busy = false;
                }
            }
        };
        thread.setDaemon(true);
        thread.start();
    }

    static void draw(NovaClient client) {
        Minecraft mc = Minecraft.getMinecraft();
        int ms = -1;
        if (!mc.isSingleplayer()) {
            if (mc.getCurrentServerData() != null) measure(mc.getCurrentServerData().serverIP);
            ms = measured;
            if (ms < 0 && mc.getNetHandler() != null) {
                NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
                if (info != null && info.getResponseTime() > 0) ms = info.getResponseTime();
            }
        }
        String text = mc.isSingleplayer() ? "Ping: local" : ms < 0 ? "Ping: ..." : ms + " ms";
        int quality = mc.isSingleplayer() ? 0x46E08A : ms < 0 ? 0x999999 : ms < 80 ? 0x46E08A
                : ms < 150 ? 0xFFD23F : ms < 250 ? 0xFF8A1E : 0xFF4455;
        int bars = mc.isSingleplayer() ? 4 : ms < 0 ? 0 : ms < 80 ? 4 : ms < 150 ? 3 : ms < 250 ? 2 : 1;
        int textX = style == 0 ? 17 : 0;
        int w = textX + mc.fontRendererObj.getStringWidth(text);
        int h = 8;
        if (style == 1) {
            w = Math.max(w, history.length * 2);
            h = 28;
        }
        client.begin(5);
        Style.box(5, -3, -3, w + 6, h + 6);
        if (style == 0) {
            for (int i = 0; i < 4; i++) {
                Gui.drawRect(i * 4, 6 - i * 2, i * 4 + 3, 8, i < bars ? 0xFF000000 | quality : 0x66FFFFFF);
            }
        } else if (style == 1) {
            synchronized (history) {
                int samples = Math.min(count, history.length);
                int max = 100;
                for (int i = 0; i < samples; i++) max = Math.max(max, history[i]);
                for (int i = 0; i < samples; i++) {
                    int value = history[(count - samples + i) % history.length];
                    int tall = Math.max(1, value * 17 / max);
                    Gui.drawRect(i * 2, 28 - tall, i * 2 + 1, 28, 0xFF000000 | quality);
                }
            }
        }
        client.string(5, text, textX, 0, Style.rgb(5, quality));
        client.end(5, w, h);
    }
}
