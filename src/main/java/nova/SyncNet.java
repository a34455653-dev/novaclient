package nova;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** Talks to the relay that shares looks between SEclient players. No Minecraft code in here. */
final class SyncNet {
    static final class Message {
        final String id;
        final String text;

        Message(String id, String text) {
            this.id = id;
            this.text = text;
        }
    }

    private final String base;

    SyncNet(String base) {
        this.base = base;
    }

    void publish(String topic, String text) throws IOException {
        send("POST", topic, text.getBytes("UTF-8"), null);
    }

    /** Stores a picture on the relay for a few hours and returns its link. */
    String upload(String topic, byte[] data, String fileName) throws IOException {
        String reply = send("PUT", topic, data, fileName);
        try {
            return new JsonParser().parse(reply).getAsJsonObject().getAsJsonObject("attachment").get("url")
                    .getAsString();
        } catch (RuntimeException e) {
            throw new IOException("relay did not return a link");
        }
    }

    /** Messages newer than the given id, oldest first. */
    List<Message> poll(String topic, String since) throws IOException {
        HttpURLConnection c = open(base + "/" + topic + "/json?poll=1&since=" + since);
        List<Message> out = new ArrayList<Message>();
        String body = new String(read(c, 2000000), "UTF-8");
        for (String line : body.split("\n")) {
            try {
                JsonObject o = new JsonParser().parse(line).getAsJsonObject();
                JsonElement event = o.get("event");
                if (event == null || !"message".equals(event.getAsString())) continue;
                out.add(new Message(o.get("id").getAsString(), o.get("message").getAsString()));
            } catch (RuntimeException ignored) {
                // Not one of ours
            }
        }
        return out;
    }

    /** Only fetches files stored on the relay itself, so nobody can point players at another site. */
    byte[] download(String link, int max) throws IOException {
        if (link == null || !link.startsWith(base + "/file/")) throw new IOException("link not allowed");
        return read(open(link), max);
    }

    private String send(String method, String topic, byte[] data, String fileName) throws IOException {
        HttpURLConnection c = open(base + "/" + topic);
        c.setRequestMethod(method);
        c.setDoOutput(true);
        if (fileName != null) c.setRequestProperty("Filename", fileName);
        OutputStream out = c.getOutputStream();
        try {
            out.write(data);
        } finally {
            out.close();
        }
        return new String(read(c, 100000), "UTF-8");
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent", "SEclient/2.0");
        return c;
    }

    private static byte[] read(HttpURLConnection c, int max) throws IOException {
        int code = c.getResponseCode();
        if (code >= 300 && code < 400) {
            // The relay may keep files on a second server
            String to = c.getHeaderField("Location");
            if (to != null && to.startsWith("https://") && c.getRequestMethod().equals("GET")) {
                return read(open(to), max);
            }
        }
        if (code != 200) throw new IOException("relay answered " + code + reason(c));
        InputStream in = c.getInputStream();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int n; (n = in.read(buffer)) > 0; ) {
                out.write(buffer, 0, n);
                if (out.size() > max) throw new IOException("reply too big");
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    /** The relay's own words about a refusal. */
    private static String reason(HttpURLConnection c) {
        try {
            InputStream in = c.getErrorStream();
            if (in == null) return "";
            byte[] buffer = new byte[300];
            int n = in.read(buffer);
            in.close();
            String body = new String(buffer, 0, Math.max(0, n), "UTF-8");
            return ": " + new JsonParser().parse(body).getAsJsonObject().get("error").getAsString();
        } catch (Exception e) {
            return "";
        }
    }

    /** Width and height from a PNG header, or null. Checked before the picture is decoded. */
    static int[] pngSize(byte[] d) {
        if (d == null || d.length < 24 || (d[0] & 255) != 0x89 || d[1] != 'P' || d[2] != 'N' || d[3] != 'G') return null;
        return new int[]{number(d, 16), number(d, 20)};
    }

    private static int number(byte[] d, int at) {
        return (d[at] & 255) << 24 | (d[at + 1] & 255) << 16 | (d[at + 2] & 255) << 8 | (d[at + 3] & 255);
    }

    static boolean isSkin(byte[] d) {
        int[] s = pngSize(d);
        return s != null && s[0] == 64 && (s[1] == 64 || s[1] == 32);
    }

    static boolean isCape(byte[] d) {
        int[] s = pngSize(d);
        return s != null && s[0] > 0 && s[0] <= 512 && s[1] > 0 && s[1] <= 2048;
    }
}
