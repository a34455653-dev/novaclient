package nova;

import net.minecraft.client.Minecraft;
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
    private String sent = "";
    private long sentAt;
    private long uploadedAt;
    private String skinLink = "";
    private String capeLink = "";

    private long nextRun;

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
        nextRun = now + 20000;
        busy = true;
        final boolean fresh = reset;
        reset = false;
        final Look mine = ownLook();
        final String name = mc.thePlayer.getName();
        final String topic = "seclient-v1-" + (code.isEmpty() ? "public" : "g-" + code);
        final byte[] skin = skinBytes;
        final byte[] cape = capeBytes != null && NovaClient.cape == Capes.STYLES.length - 1 ? capeBytes : null;
        WORKER.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    exchange(fresh, topic, name, mine, skin, cape);
                    status = "Connected";
                } catch (Exception e) {
                    status = "Error: " + e.getClass().getSimpleName() + " " + e.getMessage();
                } finally {
                    busy = false;
                }
            }
        });
    }

    private void exchange(boolean fresh, String topic, String name, Look mine, byte[] skin, byte[] cape)
            throws IOException {
        if (fresh) {
            since = "all";
            sent = "";
            uploadedAt = 0;
            skinLink = capeLink = "";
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
            Object[] read = Look.decode(message.text, NovaClient.NAMES.length, Style.SIZES.length,
                    Style.COLORS.length, Capes.STYLES.length);
            if (read == null || ((String) read[0]).equalsIgnoreCase(name)) continue;
            receive(((String) read[0]).toLowerCase(), (Look) read[1]);
        }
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
        for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
            String name = info.getGameProfile().getName();
            if (name == null) continue;
            if (info.getGameProfile().getId().equals(mc.thePlayer.getUniqueID())) {
                if (ownSkin != null) {
                    apply(info, ownSkin, slim);
                } else if (removed) {
                    apply(info, net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(mc.thePlayer.getUniqueID()), false);
                    removed = false;
                }
            } else if (enabled) {
                Remote remote = players.get(name.toLowerCase());
                if (remote != null && remote.skin != null) apply(info, remote.skin, remote.look.slim);
            }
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
