package nova;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Shows "Playing Moon Client" on your Discord profile, through the Discord app on Windows. */
final class Discord extends Thread {
    static volatile String appId = "";
    private final long started = System.currentTimeMillis() / 1000;
    private RandomAccessFile pipe;
    private String connectedAs = "";
    private String shown = "";

    static void load() {
        appId = NovaClient.config.get("options", "Discord app", "").getString();
        Discord thread = new Discord();
        thread.setName("Moon Client Discord");
        thread.setDaemon(true);
        thread.start();
    }

    static void setAppId(String text) {
        appId = text.replaceAll("[^0-9]", "");
        NovaClient.config.get("options", "Discord app", "").set(appId);
        NovaClient.config.save();
    }

    @Override
    public void run() {
        while (true) {
            try {
                Thread.sleep(15000);
                update();
            } catch (InterruptedException e) {
                return;
            } catch (IOException e) {
                // Discord is closed; try again later
                close();
            } catch (RuntimeException e) {
                close();
            }
        }
    }

    private void update() throws IOException {
        String id = appId;
        if (!NovaClient.enabled[Utilities.DISCORD] || id.isEmpty()) {
            close();
            return;
        }
        if (!id.equals(connectedAs)) close();
        if (pipe == null) {
            open();
            JsonObject hello = new JsonObject();
            hello.addProperty("v", 1);
            hello.addProperty("client_id", id);
            send(0, hello);
            connectedAs = id;
        }
        Minecraft mc = Minecraft.getMinecraft();
        // The server address is left out on purpose
        String what = mc.theWorld == null ? "In the menus" : mc.isSingleplayer() ? "Playing singleplayer"
                : "Playing multiplayer";
        if (what.equals(shown)) return;
        JsonObject activity = new JsonObject();
        activity.addProperty("details", what);
        activity.addProperty("state", "Minecraft 1.8.9");
        JsonObject times = new JsonObject();
        times.addProperty("start", started);
        activity.add("timestamps", times);
        JsonObject args = new JsonObject();
        String process = ManagementFactory.getRuntimeMXBean().getName();
        args.add("pid", new JsonPrimitive(Integer.parseInt(process.substring(0, process.indexOf('@')))));
        args.add("activity", activity);
        JsonObject command = new JsonObject();
        command.addProperty("cmd", "SET_ACTIVITY");
        command.add("args", args);
        command.addProperty("nonce", Long.toString(System.nanoTime()));
        send(1, command);
        shown = what;
    }

    private void open() throws IOException {
        IOException last = new IOException("no Discord");
        for (int i = 0; i < 10; i++) {
            try {
                pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                return;
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }

    /** One message out and Discord's answer back. */
    private void send(int kind, JsonObject json) throws IOException {
        byte[] data = json.toString().getBytes("UTF-8");
        ByteBuffer out = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(kind).putInt(data.length).put(data);
        pipe.write(out.array());
        byte[] head = new byte[8];
        pipe.readFully(head);
        ByteBuffer in = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
        int reply = in.getInt();
        int length = in.getInt();
        if (length < 0 || length > 100000) throw new IOException("odd reply");
        pipe.readFully(new byte[length]);
        // 2 means Discord closed the connection, usually a wrong application id
        if (reply == 2) throw new IOException("Discord said no");
    }

    private void close() {
        shown = "";
        connectedAs = "";
        if (pipe == null) return;
        try {
            pipe.close();
        } catch (IOException ignored) {
            // Already gone
        }
        pipe = null;
    }
}
