package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.ImageBufferDownload;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Shows SEclient players each other's cosmetics, cape and skin. */
public class Sync {
    static final class Remote {
        final Look look;
        ResourceLocation skin;
        ResourceLocation capeImage;
        int capeFrames = 1;

        Remote(Look look) {
            this.look = look;
        }
    }

    static boolean enabled = true;
    /** Recent friend chat, newest last. */
    static final List<String> chat = new java.util.ArrayList<String>();
    private static final java.util.Queue<ChatCode.Line> outbox = new java.util.concurrent.ConcurrentLinkedQueue<ChatCode.Line>();
    static boolean slim;
    static String code = "";
    static volatile String status = "Join a world to start";
    static final Map<String, Remote> players = new ConcurrentHashMap<String, Remote>();

    private static final long REFRESH = 150 * 60 * 1000L;
    private static final SyncNet NET = new SyncNet("https://ntfy.sh");
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "SEclient sync");
            t.setDaemon(true);
            return t;
        }
    });

    private static volatile boolean busy;
    private static volatile boolean reset = true;
    private static byte[] skinBytes;
    private static byte[] capeBytes;
    static ResourceLocation ownSkin;
    private static boolean removed;

    // Only the worker thread touches these
    private String since = "all";
    private boolean firstPoll = true;
    private String sent = "";
    private long sentAt;
    private long uploadedAt;
    private String skinLink = "";
    private String capeLink = "";

    private static long nextRun;

    static void load() {
        enabled = NovaClient.config.get("options", "Sync", true).getBoolean();
        slim = NovaClient.config.get("options", "Slim skin", false).getBoolean();
        code = clean(NovaClient.config.get("options", "Group code", "").getString());
        reloadFiles();
    }

    static String clean(String text) {
        String s = text.toLowerCase().replaceAll("[^a-z0-9_-]", "");
        return s.length() > 24 ? s.substring(0, 24) : s;
    }

    static void setCode(String text) {
        code = clean(text);
        NovaClient.config.get("options", "Group code", "").set(code);
        NovaClient.config.save();
        players.clear();
        reset = true;
    }

    /** Reads skin.png and cape.png from the seclient folder. */
    static void reloadFiles() {
        // Each profile can have its own skin1.png, skin2.png or skin3.png
        skinBytes = file("skin" + (NovaClient.profile + 1) + ".png", 60000);
        if (skinBytes == null) skinBytes = file("skin.png", 60000);
        if (skinBytes != null && !SyncNet.isSkin(skinBytes)) skinBytes = null;
        capeBytes = file("cape.png", 500000);
        if (capeBytes != null && !SyncNet.isCape(capeBytes)) capeBytes = null;
        ResourceLocation next = skinBytes == null ? null : skinTexture(skinBytes);
        removed = ownSkin != null && next == null;
        ownSkin = next;
        reset = true;
    }

    static boolean hasSkin() {
        return skinBytes != null;
    }

    private static byte[] file(String name, int max) {
        File f = new File(Capes.folder(), name);
        try {
            return f.isFile() && f.length() <= max ? Files.readAllBytes(f.toPath()) : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static ResourceLocation skinTexture(byte[] data) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(data));
            // Vanilla's own converter also upgrades old 64x32 skins
            image = new ImageBufferDownload().parseUserSkin(image);
            return texture("seclient_skin", image);
        } catch (Exception e) {
            return null;
        }
    }

    private static ResourceLocation texture(String name, BufferedImage image) {
        return Minecraft.getMinecraft().getTextureManager()
                .getDynamicTextureLocation(name, new DynamicTexture(image));
    }

    /** Queues a chat message to the group, or to one friend. */
    static void say(String to, String text) {
        Minecraft mc = Minecraft.getMinecraft();
        String clean = ChatCode.clean(text);
        if (mc.thePlayer == null || clean.isEmpty()) return;
        if (code.isEmpty() || !enabled) {
            show("\u00a7cTurn on sharing and set a group code in Skins & Sync first");
            return;
        }
        outbox.add(new ChatCode.Line(mc.thePlayer.getName(), to, clean));
        nextRun = 0;
    }

    private static void show(final String line) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(new Runnable() {
            @Override
            public void run() {
                synchronized (chat) {
                    chat.add(line);
                    if (chat.size() > 50) chat.remove(0);
                }
                if (mc.thePlayer != null) {
                    mc.thePlayer.addChatMessage(new net.minecraft.util.ChatComponentText("\u00a7d[Moon]\u00a7r " + line));
                }
            }
        });
    }

    private static final String SHOT = "[screenshot] ";

    static File received() {
        return new File(Capes.folder(), "received");
    }

    /** Shrinks a screenshot, scrambles it with the group code and sends it to the chat. */
    static void sendShot(final String to, final File file) {
        if (code.isEmpty() || !enabled) {
            show("\u00a7cTurn on sharing and set a group code in Skins & Sync first");
            return;
        }
        final String group = code;
        final String name = Minecraft.getMinecraft().getSession().getUsername();
        show("\u00a77Sending screenshot...");
        WORKER.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] small = Pictures.jpeg(file, 1280);
                    String topic = "seclient-v1-g-" + group;
                    String link = NET.upload(topic, ChatCode.lock(group, small), "shot.bin");
                    NET.publish(topic, ChatCode.encode(group, new ChatCode.Line(name, to, SHOT + link)));
                    show("\u00a77me" + (to.isEmpty() ? "" : " to " + to) + ":\u00a7r sent a screenshot");
                } catch (Exception e) {
                    show("\u00a7cCould not send it: " + e.getMessage());
                }
            }
        });
    }

    /** Fetches a friend's screenshot and keeps it in seclient/received. */
    private static void receiveShot(String from, String group, String link) {
        try {
            byte[] data = ChatCode.unlock(group, NET.download(link, 3000000));
            if (!Pictures.isSmallJpeg(data)) throw new IOException("not a picture");
            received().mkdirs();
            Files.write(new File(received(), from + "-" + System.currentTimeMillis() + ".jpg").toPath(), data);
            show("\u00a7b" + from + ":\u00a7r sent a screenshot. Press K, then Screenshots");
        } catch (IOException e) {
            show("\u00a7c" + from + " sent a screenshot that could not be loaded");
        }
    }

    static Look ownLook() {
        Look look = new Look(NovaClient.NAMES.length);
        for (int i = 0; i < look.on.length; i++) {
            look.on[i] = NovaClient.enabled[i] && Look.isCosmetic(i);
            look.size[i] = Style.size[i];
            look.color[i] = Style.color[i];
            look.speed[i] = Style.speed[i];
            look.shape[i] = Style.particle[i];
        }
        look.cape = NovaClient.cape;
        look.slim = slim;
        return look;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null || mc.thePlayer == null
                || mc.getNetHandler() == null) return;
        applySkins(mc);
        long now = System.currentTimeMillis();
        if (!enabled || busy || now < nextRun) return;
        // Chat should feel quick, so look more often when there is a group to chat with
        nextRun = now + (code.isEmpty() ? 20000 : 7000);
        busy = true;
        final boolean fresh = reset;
        reset = false;
        final Look mine = ownLook();
        final String name = mc.thePlayer.getName();
        final String group = code;
        final String topic = "seclient-v1-" + (group.isEmpty() ? "public" : "g-" + group);
        final byte[] skin = skinBytes;
        final byte[] cape = capeBytes != null && NovaClient.cape == Capes.CUSTOM ? capeBytes : null;
        WORKER.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    exchange(fresh, group, topic, name, mine, skin, cape);
                    status = "Connected";
                } catch (Exception e) {
                    status = "Error: " + e.getClass().getSimpleName() + " " + e.getMessage();
                } finally {
                    busy = false;
                }
            }
        });
    }

    private void exchange(boolean fresh, String group, String topic, String name, Look mine, byte[] skin, byte[] cape)
            throws IOException {
        if (fresh) {
            since = "all";
            firstPoll = true;
            sent = "";
            uploadedAt = 0;
            skinLink = capeLink = "";
        }
        ChatCode.Line line;
        while ((line = outbox.peek()) != null) {
            NET.publish(topic, ChatCode.encode(group, line));
            outbox.remove();
            show("\u00a77me" + (line.to.isEmpty() ? "" : " to " + line.to) + ":\u00a7r " + line.text);
        }
        long now = System.currentTimeMillis();
        // Pictures expire on the relay, so they are sent again now and then
        boolean expired = now - uploadedAt > REFRESH;
        if (skin != null && (expired || skinLink.isEmpty())) {
            skinLink = NET.upload(topic, skin, "skin.png");
            uploadedAt = now;
        }
        if (cape != null && (expired || capeLink.isEmpty())) {
            capeLink = NET.upload(topic, cape, "cape.png");
            uploadedAt = now;
        }
        mine.skinLink = skin == null ? "" : skinLink;
        mine.capeLink = cape == null ? "" : capeLink;
        String text = mine.encode(name);
        if (!text.equals(sent) || now - sentAt > REFRESH) {
            NET.publish(topic, text);
            sent = text;
            sentAt = now;
        }
        for (SyncNet.Message message : NET.poll(topic, since)) {
            since = message.id;
            ChatCode.Line said = group.isEmpty() ? null : ChatCode.decode(group, message.text);
            if (said != null) {
                // Old messages from before you joined are not repeated
                if (!firstPoll && !said.from.equalsIgnoreCase(name)
                        && (said.to.isEmpty() || said.to.equalsIgnoreCase(name))) {
                    if (said.text.startsWith(SHOT)) {
                        receiveShot(said.from, group, said.text.substring(SHOT.length()));
                    } else {
                        show("\u00a7b" + said.from + (said.to.isEmpty() ? "" : " (to you)") + ":\u00a7r " + said.text);
                    }
                }
                continue;
            }
            Object[] read = Look.decode(message.text, NovaClient.NAMES.length, Capes.STYLES.length);
            if (read == null || ((String) read[0]).equalsIgnoreCase(name)) continue;
            receive(((String) read[0]).toLowerCase(), (Look) read[1]);
        }
        firstPoll = false;
    }

    private void receive(final String key, Look look) {
        final Remote old = players.get(key);
        final Remote remote = new Remote(look);
        final boolean sameSkin = old != null && old.look.skinLink.equals(look.skinLink);
        final boolean sameCape = old != null && old.look.capeLink.equals(look.capeLink);
        final byte[] skin = sameSkin ? null : picture(look.skinLink, 60000, true);
        final byte[] cape = sameCape ? null : picture(look.capeLink, 500000, false);
        // Textures have to be made on the game thread
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                if (sameSkin) remote.skin = old.skin;
                else if (skin != null) remote.skin = skinTexture(skin);
                if (sameCape) {
                    remote.capeImage = old.capeImage;
                    remote.capeFrames = old.capeFrames;
                } else if (cape != null) {
                    try {
                        BufferedImage image = ImageIO.read(new ByteArrayInputStream(cape));
                        remote.capeFrames = Math.max(1, Math.round(image.getHeight() / (image.getWidth() * 1.6F)));
                        remote.capeImage = texture("seclient_cape", image);
                    } catch (Exception ignored) {
                        remote.capeImage = null;
                    }
                }
                players.put(key, remote);
            }
        });
    }

    private static byte[] picture(String link, int max, boolean skin) {
        if (link.isEmpty()) return null;
        try {
            byte[] data = NET.download(link, max);
            return (skin ? SyncNet.isSkin(data) : SyncNet.isCape(data)) ? data : null;
        } catch (IOException e) {
            return null;
        }
    }

    private void applySkins(Minecraft mc) {
        NetworkPlayerInfo own = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
            String name = info.getGameProfile().getName();
            if (name == null) continue;
            // Some offline servers list you under a different id, so the name counts too
            if (info == own || (own == null && name.equalsIgnoreCase(mc.thePlayer.getName()))) {
                if (ownSkin != null) {
                    apply(info, ownSkin, slim);
                    if (own == null) use(mc.thePlayer, info);
                } else if (removed) {
                    restore(info);
                    removed = false;
                }
            } else if (enabled) {
                Remote remote = players.get(name.toLowerCase());
                if (remote != null && remote.skin != null) apply(info, remote.skin, remote.look.slim);
            }
        }
    }

    /** Points your player at this list entry, which is where the game looks for the skin. */
    private static void use(AbstractClientPlayer player, NetworkPlayerInfo info) {
        try {
            for (Field f : AbstractClientPlayer.class.getDeclaredFields()) {
                if (f.getType() == NetworkPlayerInfo.class) {
                    f.setAccessible(true);
                    f.set(player, info);
                }
            }
        } catch (IllegalAccessException ignored) {
            // The normal skin stays
        }
    }

    /** Makes the game fetch your real skin again. */
    private static void restore(NetworkPlayerInfo info) {
        try {
            for (Field f : NetworkPlayerInfo.class.getDeclaredFields()) {
                Class<?> type = f.getType();
                if (type == ResourceLocation.class || type == String.class) {
                    f.setAccessible(true);
                    f.set(info, null);
                } else if (type == boolean.class) {
                    f.setAccessible(true);
                    f.setBoolean(info, false);
                }
            }
        } catch (IllegalAccessException ignored) {
            // The current skin stays
        }
    }

    /** Sets the skin and arm width. Fields are found by type, so it works with any name mapping. */
    private static void apply(NetworkPlayerInfo info, ResourceLocation skin, boolean thin) {
        try {
            boolean skinSet = false;
            for (Field f : NetworkPlayerInfo.class.getDeclaredFields()) {
                if (!skinSet && f.getType() == ResourceLocation.class) {
                    f.setAccessible(true);
                    f.set(info, skin);
                    skinSet = true;
                } else if (f.getType() == String.class) {
                    f.setAccessible(true);
                    f.set(info, thin ? "slim" : "default");
                }
            }
        } catch (IllegalAccessException ignored) {
            // The normal skin stays
        }
    }
}
