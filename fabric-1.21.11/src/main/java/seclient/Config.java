package seclient;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Module toggles, saved to config/seclient.properties. */
final class Config {
    static final String[] NAMES = {"FPS", "CPS", "Keystrokes", "Coordinates", "Ping", "Armor HUD", "Clock",
            "Toggle Sprint", "Zoom (hold C)"};
    static final int FPS = 0, CPS = 1, KEYS = 2, COORDS = 3, PING = 4, ARMOR = 5, CLOCK = 6, SPRINT = 7, ZOOM = 8;
    private static final boolean[] enabled = {true, true, true, true, true, true, false, false, true};

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("seclient.properties");
    }

    static boolean on(int i) {
        return enabled[i];
    }

    static void toggle(int i) {
        enabled[i] = !enabled[i];
        Properties p = new Properties();
        for (int n = 0; n < NAMES.length; n++) p.setProperty(NAMES[n], String.valueOf(enabled[n]));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "SEclient");
        } catch (IOException e) {
            System.err.println("SEclient could not save settings: " + e);
        }
    }

    static void load() {
        if (!Files.isRegularFile(file())) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("SEclient could not read settings: " + e);
            return;
        }
        for (int n = 0; n < NAMES.length; n++) {
            enabled[n] = Boolean.parseBoolean(p.getProperty(NAMES[n], String.valueOf(enabled[n])));
        }
    }
}
