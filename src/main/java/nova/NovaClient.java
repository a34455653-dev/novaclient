package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

@Mod(modid = "novaclient", name = "Moon Client", version = "2.0", clientSideOnly = true)
public class NovaClient {
    static final String[] NAMES = {"FPS", "CPS", "Keystrokes", "Coordinates", "Toggle Sprint", "Ping", "Motion Blur",
            "Armor HUD", "Zoom (hold C)", "Halo", "Cone Hat", "Wings", "Crown", "Devil Horns", "Cat Ears", "Cape",
            "Crystals", "Sparkles", "Dragon Wings", "Top Hat", "Headphones", "Flame Aura", "Snow Cloud", "Pet Orb",
            "Custom Scoreboard", "Waypoints", "Cool Title Screen", "Fast Graphics", "No Clouds", "Few Particles",
            "Flat Lighting", "Hide Far Mobs",
            "Toggle Sneak", "Potion Effects", "Reach Display", "Combo Counter", "Custom Crosshair", "Block Overlay",
            "Freelook (hold V)", "Custom Nametags", "Hit Particles",
            "Clock", "Direction", "Biome", "Memory Usage", "Speed", "Arrow Counter", "Potion Counter", "Play Time",
            "Server Address", "Day Counter", "Chat Timestamps", "Low Health Alert", "Tool Break Alert",
            "Static FOV", "Background FPS Saver", "Loading Screen",
            "No Hurt Cam", "Low Fire", "Raw Mouse Input", "Fullbright", "Clear Weather", "Death Location",
            "TNT Timer", "No Pumpkin Blur", "Butterfly Wings", "Rune Circle", "Orbit Swords", "Planet Rings",
            "Bunny Ears", "Phoenix Wings", "Crystal Wings", "Fox Tail", "Back Katanas", "Music Notes",
            "Heart Trail", "Lightning Aura", "Galaxy Orbit", "Jetpack", "Propeller Cap",
            "Hotbar Scroll", "Power Aura", "Frost Aura", "Shadow Aura", "Rainbow Aura", "Sakura Aura",
            "Bandana", "Face Mask", "Robotic Arm", "Crimson Fists", "Astral Orrery", "Ripple Hit",
            "Lightning Kill", "Soul Kill", "Confetti Kill",
            "Inferno Wings", "Seraph Wings", "Void Wings", "Blade Wings", "Slash Strike", "Impact Frames",
            "Thunder Jab", "Petal Cut", "Blade Storm", "Energy Burst", "Sakura Farewell", "Dark Vortex", "Oni Mask",
            "Spirit Flames", "Nine Tails", "Ninja Headband", "Kitsune Mask", "Great Cleaver", "Glowing Eyes",
            "Sky Dragon", "Sword Fan", "Samurai Helmet", "Spirit Wolf", "Magic Seal", "Hero Scarf",
            "Cursed Flames", "Manga Words", "Dragon Ascension", "Torii Gate",
            "Bossbar", "Pack Display", "Auto GG", "Auto Text", "Auto Friend", "Compact Chat", "Damage Tint",
            "Clean Debug Screen", "Discord Status", "Emotes", "Hitboxes", "Input Fix", "2D Items", "Item Physics",
            "Bubble Aura", "Butterfly Swarm", "Meteor Shower", "Angel Feathers"};
    static final boolean[] enabled = new boolean[NAMES.length];
    static Configuration config;
    static File gameDir;

    static final String[] BLUR_LEVELS = {"Low", "Medium", "High"};
    static final String[] COLORS = {"Purple", "Blue", "Red", "Green", "Pink", "Gold", "Rainbow"};
    private static final int[] COLOR_VALUES = {0x7C5CFF, 0x2D8CFF, 0xFF4455, 0x2ECC71, 0xFF66C4, 0xF5B301};
    static int blur;
    static int accent;
    static int cape;
    /** Mod menu size, 50 to 200 percent. */
    static int menuPercent = 100;
    /** Size of the start screen buttons, 70 to 160 percent. */
    static int buttonPercent = 100;
    static boolean customMenus = true;
    static final java.util.List<String> favourites = new ArrayList<String>();
    static final String[] ZOOM_NAMES = {"2x", "3x", "5x"};
    private static final float[] ZOOM_FOVS = {40F, 25F, 15F};
    static int zoomLevel = 1;
    static int titleStyle;
    static int profile;
    static int keySize = 1;
    static boolean mouseKeys = true;
    static boolean spaceKey = true;
    static boolean scoreNumbers = false;

    // HUD position and size per module; a width of 0 means it has nothing on screen
    private Utilities utilities;
    static final int[][] pos = new int[NAMES.length][2];
    static final int[][] size = new int[NAMES.length][2];

    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeyBinding menuKey = new KeyBinding("Open Moon Client menu", Keyboard.KEY_RSHIFT, "Moon Client");
    private final KeyBinding zoomKey = new KeyBinding("Zoom", Keyboard.KEY_C, "Moon Client");
    private final KeyBinding waypointKey = new KeyBinding("Waypoints", Keyboard.KEY_B, "Moon Client");
    private final Pvp pvp = new Pvp();
    private final Visuals visuals = new Visuals();
    private final Extras extras = new Extras();
    private boolean zooming;
    private float oldFov;
    private boolean oldSmooth;
    private ScoreObjective hidden;
    private int hiddenSlot;
    private final Deque<Long> left = new ArrayDeque<Long>();
    private final Deque<Long> right = new ArrayDeque<Long>();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        gameDir = mc.mcDataDir;
        for (int i : new int[]{0, 1, 2, 3, 5, 7, 8, 24, 25, 26, 56, 80}) enabled[i] = true;
        for (int i = 0; i < NAMES.length; i++) {
            enabled[i] = config.get("modules", NAMES[i], enabled[i]).getBoolean();
        }
        int[][] defaults = {{0, 4, 4}, {1, 4, 15}, {2, 4, 62}, {3, 4, 26}, {4, 4, 37}, {5, 4, 48}, {7, 4, 160},
                {24, -1, -1}, {124, -1, -1}, {125, 4, 190}, {32, 4, 72}, {33, 4, 210}, {34, 100, 4}, {35, 100, 15}};
        for (int[] d : defaults) {
            pos[d[0]][0] = config.get("positions", NAMES[d[0]] + " x", d[1]).getInt();
            pos[d[0]][1] = config.get("positions", NAMES[d[0]] + " y", d[2]).getInt();
        }
        // Extra info lines start in their own column
        for (int i = 41; i <= 50; i++) {
            pos[i][0] = config.get("positions", NAMES[i] + " x", 180).getInt();
            pos[i][1] = config.get("positions", NAMES[i] + " y", 4 + (i - 41) * 11).getInt();
        }
        Extras.mobDistance = number("Mob range", 1, Extras.MOB_DISTANCES.length);
        MinecraftForge.EVENT_BUS.register(extras);
        blur = number("Blur level", 0, BLUR_LEVELS.length);
        accent = number("Accent", 0, COLORS.length);
        cape = number("Cape style", 0, Capes.STYLES.length);
        keySize = number("Key size", 1, 3);
        mouseKeys = config.get("options", "Mouse keys", true).getBoolean();
        spaceKey = config.get("options", "Space key", true).getBoolean();
        scoreNumbers = config.get("options", "Score numbers", false).getBoolean();
        Pvp.crosshair = number("Crosshair", 0, Pvp.CROSSHAIRS.length);
        profile = number("Profile", 0, 3);
        Style.load();
        titleStyle = number("Start screen", 0, Themes.NAMES.length);
        menuPercent = Math.max(50, number("Menu percent", 100, 201));
        buttonPercent = Math.max(70, number("Button percent", 100, 161));
        zoomLevel = number("Zoom level", 1, ZOOM_NAMES.length);
        Ping.style = number("Ping style", 0, Ping.STYLES.length);
        MinecraftForge.EVENT_BUS.register(new Qol());
        Ui.theme = number("Theme", 0, Ui.THEMES.length);
        config.save();
        Capes.makeFolder();
        Sync.load();
        customMenus = config.get("options", "Custom menus", true).getBoolean();
        favourites.addAll(java.util.Arrays.asList(config.get("options", "Favorites", new String[0]).getStringList()));
        // The new menu starts out red; the colour can still be changed in Settings
        if (!config.get("options", "Red menu", false).getBoolean()) {
            accent = 2;
            saveOption("Accent", accent);
            saveOption("Red menu", true);
        }
        MinecraftForge.EVENT_BUS.register(new Menus());
        Shop.load();
        Rewards rewards = new Rewards();
        Rewards.instance = rewards;
        ClientRegistry.registerKeyBinding(rewards.chatKey);
        MinecraftForge.EVENT_BUS.register(rewards);
        MinecraftForge.EVENT_BUS.register(new Badge());
        Utilities.load();
        utilities = new Utilities();
        ClientRegistry.registerKeyBinding(utilities.emoteKey);
        MinecraftForge.EVENT_BUS.register(utilities);
        Discord.load();
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                net.minecraft.entity.item.EntityItem.class,
                new net.minecraftforge.fml.client.registry.IRenderFactory<net.minecraft.entity.item.EntityItem>() {
                    @Override
                    public net.minecraft.client.renderer.entity.Render<? super net.minecraft.entity.item.EntityItem>
                            createRenderFor(net.minecraft.client.renderer.entity.RenderManager manager) {
                        return new DroppedItems(manager, Minecraft.getMinecraft().getRenderItem());
                    }
                });
        org.lwjgl.opengl.Display.setTitle("Moon Client 1.8.9");
        // The dark red start screen is the new default; other themes stay in Settings
        if (!config.get("options", "Shadow theme", false).getBoolean()) {
            titleStyle = Themes.NAMES.length - 1;
            saveOption("Start screen", titleStyle);
            saveOption("Shadow theme", true);
        }
        net.minecraftforge.client.ClientCommandHandler.instance.registerCommand(new SeCommand());
        MinecraftForge.EVENT_BUS.register(new Sync());
        MinecraftForge.EVENT_BUS.register(pvp);
        Pvp.particle = number("Particle", 0, Pvp.PARTICLES.length);
        Visuals.tagBackground = config.get("options", "Tag background", true).getBoolean();
        config.save();
        ClientRegistry.registerKeyBinding(visuals.freelookKey);
        MinecraftForge.EVENT_BUS.register(visuals);
        ClientRegistry.registerKeyBinding(menuKey);
        ClientRegistry.registerKeyBinding(zoomKey);
        ClientRegistry.registerKeyBinding(waypointKey);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Cosmetics());
        MinecraftForge.EVENT_BUS.register(new Waypoints());
    }

    private static int number(String key, int fallback, int count) {
        return Math.max(0, Math.min(count - 1, config.get("options", key, fallback).getInt()));
    }

    static void saveOption(String key, int value) {
        config.get("options", key, 0).set(value);
        config.save();
    }

    static void saveOption(String key, boolean value) {
        config.get("options", key, false).set(value);
        config.save();
    }

    static int accentColor() {
        if (accent < COLOR_VALUES.length) return 0xFF000000 | COLOR_VALUES[accent];
        return java.awt.Color.HSBtoRGB((Minecraft.getSystemTime() % 4000L) / 4000F, 0.7F, 1F);
    }

    static void savePositions() {
        for (int i = 0; i < pos.length; i++) {
            if (pos[i][0] == 0 && pos[i][1] == 0) continue;
            config.get("positions", NAMES[i] + " x", 0).set(pos[i][0]);
            config.get("positions", NAMES[i] + " y", 0).set(pos[i][1]);
        }
        config.save();
    }

    static void nextBlurLevel() {
        blur = (blur + 1) % BLUR_LEVELS.length;
        saveOption("Blur level", blur);
        // The tick handler loads the new strength
        if (enabled[6]) Minecraft.getMinecraft().entityRenderer.stopUseShader();
    }

    static void toggleFavourite(String name) {
        if (!favourites.remove(name)) favourites.add(name);
        config.get("options", "Favorites", new String[0]).set(favourites.toArray(new String[0]));
        config.save();
    }

    static String[] friends() {
        return config.get("friends", "list", new String[0]).getStringList();
    }

    static void saveFriends(String[] names) {
        config.get("friends", "list", new String[0]).set(names);
        config.save();
    }

    static void nextProfile() {
        switchProfile((profile + 1) % 3);
    }

    /** Saves what is on now, with its colours, sizes and layout, then loads another profile. */
    static void switchProfile(int target) {
        if (target == profile) return;
        String category = "profile" + profile;
        for (int i = 0; i < NAMES.length; i++) {
            config.get(category, NAMES[i], false).set(enabled[i]);
            config.get(category, NAMES[i] + " x", 0).set(pos[i][0]);
            config.get(category, NAMES[i] + " y", 0).set(pos[i][1]);
        }
        config.get(category, "Cape style", 0).set(cape);
        Style.saveProfile(category);
        profile = target;
        saveOption("Profile", profile);
        category = "profile" + profile;
        // A profile that was never used starts as a copy of the one before it
        for (int i = 0; i < NAMES.length; i++) {
            if (!config.hasKey(category, NAMES[i])) continue;
            // toggle() applies side effects such as video settings
            if (config.get(category, NAMES[i], false).getBoolean() != enabled[i]) toggle(i);
            pos[i][0] = config.get(category, NAMES[i] + " x", 0).getInt();
            pos[i][1] = config.get(category, NAMES[i] + " y", 0).getInt();
        }
        if (config.hasKey(category, "Cape style")) {
            cape = Math.max(0, Math.min(Capes.STYLES.length - 1, config.get(category, "Cape style", 0).getInt()));
            saveOption("Cape style", cape);
        }
        Style.loadProfile(category);
        savePositions();
        Sync.reloadFiles();
    }

    static void toggle(int i) {
        // Locked cosmetics have to be bought or won first
        if (!enabled[i] && Shop.locked(i)) return;
        // Only one hit effect and one kill effect at a time
        for (int[] group : new int[][]{Rewards.HITS, Rewards.KILLS_FX}) {
            if (enabled[i] || !Rewards.contains(group, i)) continue;
            for (int other : group) {
                if (other != i && enabled[other]) toggle(other);
            }
        }
        enabled[i] = !enabled[i];
        config.get("modules", NAMES[i], false).set(enabled[i]);
        Minecraft mc = Minecraft.getMinecraft();
        if (i == Utilities.HITBOXES) mc.getRenderManager().setDebugBoundingBox(enabled[i]);
        if (i == 4 && !enabled[i]) KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
        if (i == 6 && !enabled[i]) mc.entityRenderer.stopUseShader();
        if (i == 32 && !enabled[i]) KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
        if (i >= 27 && i <= 30) performance(i);
        if (i == 60) {
            // Remember the brightness so it can be put back
            if (enabled[i]) {
                config.get("previous", NAMES[i], 0.5).set((double) mc.gameSettings.gammaSetting);
            } else {
                mc.gameSettings.gammaSetting = (float) config.get("previous", NAMES[i], 0.5).getDouble();
                mc.gameSettings.saveOptions();
            }
        }
        config.save();
    }

    /** Changes a video setting and remembers the old value for when it is switched off. */
    private static void performance(int i) {
        GameSettings s = Minecraft.getMinecraft().gameSettings;
        int current = i == 27 ? (s.fancyGraphics ? 1 : 0) : i == 28 ? s.clouds
                : i == 29 ? s.particleSetting : s.ambientOcclusion;
        int value;
        if (enabled[i]) {
            config.get("previous", NAMES[i], current).set(current);
            value = i == 29 ? 2 : 0;
        } else {
            value = config.get("previous", NAMES[i], current).getInt();
        }
        if (i == 27) s.fancyGraphics = value == 1;
        else if (i == 28) s.clouds = value;
        else if (i == 29) s.particleSetting = value;
        else s.ambientOcclusion = value;
        s.saveOptions();
        if (i == 27 || i == 30) Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (enabled[26] && event.gui != null && event.gui.getClass() == GuiMainMenu.class) {
            event.gui = new TitleScreen();
        }
    }

    @SubscribeEvent
    public void onLiving(RenderLivingEvent.Pre event) {
        if (enabled[31] && mc.thePlayer != null && !(event.entity instanceof EntityPlayer)
                && event.entity.getDistanceSqToEntity(mc.thePlayer) > Math.pow(Extras.MOB_DISTANCES[Extras.mobDistance], 2)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (menuKey.isPressed()) mc.displayGuiScreen(new NovaMenu(null));
        if (waypointKey.isPressed()) mc.displayGuiScreen(new WaypointScreen(null));
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        if (!event.buttonstate) return;
        if (event.button == 0) left.add(System.currentTimeMillis());
        if (event.button == 1) right.add(System.currentTimeMillis());
    }

    private void updateZoom() {
        boolean want = enabled[8] && zoomKey.isKeyDown() && mc.currentScreen == null && mc.theWorld != null;
        if (want == zooming) return;
        zooming = want;
        if (want) {
            oldFov = mc.gameSettings.fovSetting;
            oldSmooth = mc.gameSettings.smoothCamera;
            mc.gameSettings.fovSetting = ZOOM_FOVS[zoomLevel];
            mc.gameSettings.smoothCamera = true;
        } else {
            mc.gameSettings.fovSetting = oldFov;
            mc.gameSettings.smoothCamera = oldSmooth;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            updateZoom();
            if (enabled[6] && mc.theWorld != null && OpenGlHelper.shadersSupported
                    && !mc.entityRenderer.isShaderActive()) {
                mc.entityRenderer.loadShader(new ResourceLocation("novaclient", "shaders/post/blur" + blur + ".json"));
            }
        } else if (enabled[4] && mc.thePlayer != null && mc.currentScreen == null) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        }
    }

    // Hide the vanilla sidebar for the moment it would be drawn, then put it back
    @SubscribeEvent
    public void onOverlayStart(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.CHAT) restoreScoreboard();
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        restoreScoreboard();
        if (!enabled[24] || mc.theWorld == null || mc.thePlayer == null) return;
        Scoreboard board = mc.theWorld.getScoreboard();
        int slot = 1;
        ScorePlayerTeam team = board.getPlayersTeam(mc.thePlayer.getName());
        if (team != null) {
            int colour = team.getChatFormat().getColorIndex();
            if (colour >= 0 && board.getObjectiveInDisplaySlot(3 + colour) != null) slot = 3 + colour;
        }
        hidden = board.getObjectiveInDisplaySlot(slot);
        hiddenSlot = slot;
        if (hidden != null) board.setObjectiveInDisplaySlot(slot, null);
    }

    @SubscribeEvent
    public void onOverlayEnd(RenderGameOverlayEvent.Post event) {
        if (event.type == RenderGameOverlayEvent.ElementType.ALL) restoreScoreboard();
    }

    private void restoreScoreboard() {
        if (hidden == null || mc.theWorld == null) return;
        ScoreObjective objective = hidden;
        hidden = null;
        mc.theWorld.getScoreboard().setObjectiveInDisplaySlot(hiddenSlot, objective);
        sidebar(objective);
    }

    private void sidebar(ScoreObjective objective) {
        Scoreboard board = objective.getScoreboard();
        List<Score> scores = new ArrayList<Score>();
        for (Score score : board.getSortedScores(objective)) {
            if (score.getPlayerName() != null && !score.getPlayerName().startsWith("#")) scores.add(score);
        }
        if (scores.size() > 15) scores = scores.subList(scores.size() - 15, scores.size());
        List<String> lines = new ArrayList<String>();
        List<String> numbers = new ArrayList<String>();
        int width = mc.fontRendererObj.getStringWidth(objective.getDisplayName());
        for (int i = scores.size() - 1; i >= 0; i--) {
            String name = scores.get(i).getPlayerName();
            String line = ScorePlayerTeam.formatPlayerName(board.getPlayersTeam(name), name);
            String number = scoreNumbers ? "\u00a7c" + scores.get(i).getScorePoints() : "";
            lines.add(line);
            numbers.add(number);
            width = Math.max(width, mc.fontRendererObj.getStringWidth(line + "  " + number));
        }
        int w = width + 8;
        int h = lines.size() * 9 + 13;
        int x = pos[24][0];
        int y = pos[24][1];
        if (x < 0) {
            net.minecraft.client.gui.ScaledResolution res = new net.minecraft.client.gui.ScaledResolution(mc);
            x = res.getScaledWidth() - w - 2;
            y = res.getScaledHeight() / 2 - h / 2;
            if (mc.currentScreen instanceof NovaHudEditor) {
                pos[24][0] = x;
                pos[24][1] = y;
            }
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(Style.scale(24), Style.scale(24), 1F);
        x = 0;
        y = 0;
        if (Style.outline[24]) {
            Gui.drawRect(-1, -1, w + 1, h + 1, 0xFF000000 | Style.rgb(24, accentColor() & 0xFFFFFF));
        }
        Gui.drawRect(x, y, x + w, y + h, 0x66000000);
        Gui.drawRect(x, y, x + w, y + 11, 0x66000000);
        Gui.drawRect(x, y, x + w, y + 1, 0xFF000000 | Style.rgb(24, accentColor() & 0xFFFFFF));
        mc.fontRendererObj.drawString(objective.getDisplayName(),
                x + (w - mc.fontRendererObj.getStringWidth(objective.getDisplayName())) / 2, y + 2, 0xFFFFFF);
        for (int i = 0; i < lines.size(); i++) {
            mc.fontRendererObj.drawString(lines.get(i), x + 4, y + 12 + i * 9, 0xFFFFFF);
            mc.fontRendererObj.drawString(numbers.get(i),
                    x + w - 3 - mc.fontRendererObj.getStringWidth(numbers.get(i)), y + 12 + i * 9, 0xFFFFFF);
        }
        GlStateManager.popMatrix();
        size[24][0] = (int) (w * Style.scale(24));
        size[24][1] = (int) (h * Style.scale(24));
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Text event) {
        for (int i = 0; i < size.length; i++) {
            if (i != 24) size[i][0] = size[i][1] = 0;
        }
        if (mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        if (enabled[0]) text(0, "FPS: " + Minecraft.getDebugFPS());
        if (enabled[1]) text(1, "CPS: " + count(left) + " | " + count(right));
        if (enabled[2]) keystrokes();
        if (enabled[3]) text(3, String.format("XYZ: %.1f / %.1f / %.1f",
                mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ));
        if (enabled[4]) text(4, "[Sprinting: toggled]");
        if (enabled[5]) Ping.draw(this);
        if (enabled[7]) armor();
        pvp.hud(this);
        extras.hud(this);
        utilities.hud(this);
    }

    void begin(int i) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(pos[i][0], pos[i][1], 0);
        GlStateManager.scale(Style.scale(i), Style.scale(i), 1F);
    }

    void end(int i, int w, int h) {
        GlStateManager.popMatrix();
        size[i][0] = (int) (w * Style.scale(i));
        size[i][1] = (int) (h * Style.scale(i));
    }

    /** HUD text that follows the module's shadow setting. */
    void string(int i, String value, int x, int y, int color) {
        mc.fontRendererObj.drawString(value, x, y, color, Style.shadow[i]);
    }

    void text(int i, String value) {
        int w = mc.fontRendererObj.getStringWidth(value);
        begin(i);
        Style.box(i, -3, -3, w + 6, 14);
        string(i, value, 0, 0, Style.rgb(i, 0xFFFFFF));
        end(i, w, 8);
    }

    private void armor() {
        int pieces = 0;
        for (ItemStack stack : mc.thePlayer.inventory.armorInventory) {
            if (stack != null) pieces++;
        }
        if (pieces == 0) return;
        begin(7);
        Style.box(7, -3, -3, 48, pieces * 18 + 4);
        int row = 0;
        // Slot 3 is the helmet, slot 0 the boots
        for (int slot = 3; slot >= 0; slot--) {
            ItemStack stack = mc.thePlayer.inventory.armorInventory[slot];
            if (stack == null) continue;
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, row * 18);
            RenderHelper.disableStandardItemLighting();
            if (stack.isItemStackDamageable()) {
                String durability = String.valueOf(stack.getMaxDamage() - stack.getItemDamage());
                string(7, durability, 20, row * 18 + 4, Style.rgb(7, 0xFFFFFF));
            }
            row++;
        }
        end(7, 44, row * 18);
    }

    private int count(Deque<Long> clicks) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peek() < cutoff) clicks.poll();
        return clicks.size();
    }

    private void keystrokes() {
        float scale = (0.75F + keySize * 0.25F) * Style.scale(2);
        int height = 42 + (mouseKeys ? 22 : 0) + (spaceKey ? 16 : 0);
        GlStateManager.pushMatrix();
        GlStateManager.translate(pos[2][0], pos[2][1], 0);
        GlStateManager.scale(scale, scale, 1F);
        key(mc.gameSettings.keyBindForward.isKeyDown(), "W", 22, 0, 20, 20);
        key(mc.gameSettings.keyBindLeft.isKeyDown(), "A", 0, 22, 20, 20);
        key(mc.gameSettings.keyBindBack.isKeyDown(), "S", 22, 22, 20, 20);
        key(mc.gameSettings.keyBindRight.isKeyDown(), "D", 44, 22, 20, 20);
        int y = 44;
        if (mouseKeys) {
            key(mc.gameSettings.keyBindAttack.isKeyDown(), "LMB " + count(left), 0, y, 31, 20);
            key(mc.gameSettings.keyBindUseItem.isKeyDown(), "RMB " + count(right), 33, y, 31, 20);
            y += 22;
        }
        if (spaceKey) key(mc.gameSettings.keyBindJump.isKeyDown(), "-----", 0, y, 64, 14);
        if (Style.outline[2]) {
            Ui.outline(-3, -3, 70, height + 5, Style.shape[2] == 0 ? 0 : 4,
                    0xFF000000 | Style.rgb(2, accentColor() & 0xFFFFFF));
        }
        GlStateManager.popMatrix();
        size[2][0] = (int) (64 * scale);
        size[2][1] = (int) (height * scale);
    }

    private void key(boolean down, String label, int x, int y, int w, int h) {
        float r = Style.shape[2] == 0 ? 0F : Style.shape[2] == 1 ? 3F : h / 2F;
        int alpha = Style.background[2] == 0 ? 0x22000000 : Style.background[2] == 1 ? 0x77000000 : 0xCC000000;
        Ui.round(x, y, w, h, r, down ? 0xDD000000 | Style.rgb(2, accentColor() & 0xFFFFFF) : alpha);
        int textX = x + (w - mc.fontRendererObj.getStringWidth(label)) / 2;
        string(2, label, textX, y + (h - 8) / 2, 0xFFFFFF);
    }
}
