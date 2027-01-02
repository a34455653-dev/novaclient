package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Coins, what has been unlocked, quests and the spin wheel. Coins are free and only exist in this client. */
final class Shop {
    static final String[] RARITIES = {"Common", "Rare", "Epic", "Legendary", "Mythic"};
    static final int[] RARITY_COLORS = {0xFFB8BCC8, 0xFF4DA3FF, 0xFFB060FF, 0xFFFFB020, 0xFFFF3D6E};
    private static final int[] WEIGHTS = {45, 30, 16, 7, 2};
    static final int SPIN_COST = 250;

    static final class Item {
        final int module;
        final int cape;
        final int rarity;
        /** 0 means it can only be won on the wheel. */
        final int price;

        Item(int module, int cape, int rarity, int price) {
            this.module = module;
            this.cape = cape;
            this.rarity = rarity;
            this.price = price;
        }

        String key() {
            return module >= 0 ? NovaClient.NAMES[module] : "Cape: " + Capes.STYLES[cape];
        }
    }

    static final class Quest {
        final String name;
        final int stat;
        final int goal;
        final int reward;

        Quest(String name, int stat, int goal, int reward) {
            this.name = name;
            this.stat = stat;
            this.goal = goal;
            this.reward = reward;
        }
    }

    static final int MINUTES = 0;
    static final int WINS = 1;
    static final int KILLS = 2;
    private static final String[] STATS = {"minutes", "wins", "kills"};
    static final Quest[] QUESTS = {
            new Quest("Play for 10 minutes", MINUTES, 10, 100), new Quest("Play for 30 minutes", MINUTES, 30, 200),
            new Quest("Play for 1 hour", MINUTES, 60, 350), new Quest("Win 1 BedWars game", WINS, 1, 150),
            new Quest("Win 5 BedWars games", WINS, 5, 500), new Quest("Win 25 BedWars games", WINS, 25, 2500),
            new Quest("Get 10 kills", KILLS, 10, 150), new Quest("Get 25 kills", KILLS, 25, 400)};

    static final List<Item> ITEMS = new ArrayList<Item>();
    private static final Set<String> owned = new HashSet<String>();
    private static final Random RANDOM = new Random();

    static {
        // Sold for coins (and the common ones can also drop from the wheel)
        sell(86, 0, 150);
        sell(87, 0, 150);
        sell(10, 0, 150);
        sell(14, 0, 200);
        sell(74, 0, 200);
        int[] plain = {9, 13, 16, 17, 19, 20, 22, 23, 69, 75, 79};
        for (int m : plain) sell(m, 1, 300);
        int[] fancy = {12, 21, 66, 68, 72, 73, 78, 82, 84, 85};
        for (int m : fancy) sell(m, 2, 500);
        int[] best = {11, 18, 65, 67, 70, 71, 76, 77, 81, 83};
        for (int m : best) sell(m, 3, 900);
        for (int cape = 1; cape <= 10; cape++) {
            if (cape != 6) ITEMS.add(new Item(-1, cape, 1, 250));
        }
        // Only on the spin wheel
        ITEMS.add(new Item(-1, 12, 1, 0));
        ITEMS.add(new Item(-1, 13, 1, 0));
        ITEMS.add(new Item(94, -1, 1, 0));
        ITEMS.add(new Item(-1, 14, 2, 0));
        ITEMS.add(new Item(-1, 15, 2, 0));
        ITEMS.add(new Item(93, -1, 2, 0));
        ITEMS.add(new Item(88, -1, 3, 0));
        ITEMS.add(new Item(89, -1, 3, 0));
        ITEMS.add(new Item(92, -1, 3, 0));
        ITEMS.add(new Item(90, -1, 4, 0));
        ITEMS.add(new Item(91, -1, 4, 0));
        int[][] modules = {{99, 1}, {102, 1}, {100, 2}, {105, 2}, {108, 2}, {96, 2}, {101, 3}, {103, 3}, {107, 3},
                {95, 3}, {97, 4}, {98, 4}, {104, 4}, {106, 4}};
        for (int[] m : modules) ITEMS.add(new Item(m[0], -1, m[1], 0));
        int[][] capes = {{17, 1}, {18, 1}, {16, 2}, {21, 2}, {19, 3}, {20, 3}, {22, 4}, {23, 4}};
        for (int[] c : capes) ITEMS.add(new Item(-1, c[0], c[1], 0));
        int[][] anime = {{110, 0}, {119, 0}, {121, 0}, {111, 1}, {113, 1}, {112, 2}, {116, 2}, {117, 2},
                {109, 3}, {115, 3}, {118, 3}, {120, 3}, {123, 3}, {114, 4}, {122, 4}};
        for (int[] m : anime) ITEMS.add(new Item(m[0], -1, m[1], 0));
        int[][] animeCapes = {{26, 0}, {24, 1}, {25, 1}, {27, 2}};
        for (int[] c : animeCapes) ITEMS.add(new Item(-1, c[0], c[1], 0));
        int[][] newest = {{138, 1}, {139, 2}, {141, 3}, {140, 4}};
        for (int[] m : newest) ITEMS.add(new Item(m[0], -1, m[1], 0));
        int[][] newCapes = {{29, 0}, {33, 0}, {30, 1}, {32, 1}, {34, 2}, {35, 2}, {28, 3}, {31, 4}};
        for (int[] c : newCapes) ITEMS.add(new Item(-1, c[0], c[1], 0));
    }

    private static void sell(int module, int rarity, int price) {
        ITEMS.add(new Item(module, -1, rarity, price));
    }

    static void load() {
        owned.clear();
        for (String s : NovaClient.config.get("shop", "Owned", new String[0]).getStringList()) owned.add(s);
        if (!NovaClient.config.get("shop", "Started", false).getBoolean()) {
            // Whatever was already being worn stays yours
            for (Item item : ITEMS) {
                if (item.price == 0) continue;
                boolean used = (item.module >= 0 && NovaClient.enabled[item.module]) || item.cape == NovaClient.cape;
                // including what the other profiles were wearing
                for (int p = 0; p < 3 && !used; p++) {
                    String category = "profile" + p;
                    if (item.module >= 0) {
                        String name = NovaClient.NAMES[item.module];
                        used = NovaClient.config.hasKey(category, name)
                                && NovaClient.config.get(category, name, false).getBoolean();
                    } else {
                        used = NovaClient.config.hasKey(category, "Cape style")
                                && NovaClient.config.get(category, "Cape style", 0).getInt() == item.cape;
                    }
                }
                if (used) owned.add(item.key());
            }
            NovaClient.config.get("shop", "Coins", 500).set(500);
            NovaClient.config.get("shop", "Started", false).set(true);
            save();
        }
        refund();
        // A locked cosmetic left on in the settings file is switched off
        for (Item item : ITEMS) {
            if (item.module >= 0 && !owned.contains(item.key())) NovaClient.enabled[item.module] = false;
        }
    }

    /** Spins used to take the fee twice. Gives the extra back once and never leaves a balance below zero. */
    private static void refund() {
        if (NovaClient.config.get("shop", "Refunded", false).getBoolean()) return;
        int back = 0;
        for (Item item : ITEMS) {
            // These can only have come from a spin
            if (item.price == 0 && owned.contains(item.key())) back += SPIN_COST;
        }
        NovaClient.config.get("shop", "Coins", 500).set(Math.max(0, coins() + back));
        NovaClient.config.get("shop", "Refunded", false).set(true);
        NovaClient.config.save();
    }

    private static void save() {
        NovaClient.config.get("shop", "Owned", new String[0]).set(owned.toArray(new String[0]));
        NovaClient.config.save();
    }

    static int coins() {
        return NovaClient.config.get("shop", "Coins", 500).getInt();
    }

    private static void addCoins(int amount) {
        NovaClient.config.get("shop", "Coins", 500).set(coins() + amount);
    }

    private static Item find(int module, int cape) {
        for (Item item : ITEMS) {
            if ((module >= 0 && item.module == module) || (cape >= 0 && item.cape == cape)) return item;
        }
        return null;
    }

    static boolean owns(Item item) {
        // A price below zero marks things that are free for everyone
        return item.price < 0 || owned.contains(item.key());
    }

    static boolean locked(int module) {
        Item item = find(module, -1);
        return item != null && !owns(item);
    }

    static boolean capeLocked(int cape) {
        Item item = find(-1, cape);
        return item != null && !owns(item);
    }

    static boolean buy(Item item) {
        if (owns(item) || item.price == 0 || coins() < item.price) return false;
        addCoins(-item.price);
        owned.add(item.key());
        save();
        return true;
    }

    /** Takes the fee and gives something new. Null if there are not enough coins or nothing is left. */
    static Item spin() {
        if (coins() < SPIN_COST) return null;
        int[] chances = chances();
        // Pity: a long run without a good prize guarantees one
        if (mythicIn() <= 1 && chances[4] > 0) {
            chances[0] = chances[1] = chances[2] = chances[3] = 0;
        } else if (legendaryIn() <= 1 && chances[3] + chances[4] > 0) {
            chances[0] = chances[1] = chances[2] = 0;
        }
        int total = 0;
        for (int c : chances) total += c;
        if (total == 0) return null;
        addCoins(-SPIN_COST);
        int roll = RANDOM.nextInt(total);
        int rarity = 0;
        while (roll >= chances[rarity]) roll -= chances[rarity++];
        List<Item> pool = pool(rarity);
        Item won = pool.get(RANDOM.nextInt(pool.size()));
        owned.add(won.key());
        NovaClient.config.get("shop", "Since legendary", 0).set(rarity >= 3 ? 0 : since("Since legendary") + 1);
        NovaClient.config.get("shop", "Since mythic", 0).set(rarity == 4 ? 0 : since("Since mythic") + 1);
        save();
        return won;
    }

    static final int LEGENDARY_PITY = 10;
    static final int MYTHIC_PITY = 40;

    private static int since(String key) {
        return NovaClient.config.get("shop", key, 0).getInt();
    }

    /** Spins left until a Legendary or better is certain. */
    static int legendaryIn() {
        return Math.max(1, LEGENDARY_PITY - since("Since legendary"));
    }

    static int mythicIn() {
        return Math.max(1, MYTHIC_PITY - since("Since mythic"));
    }

    /** What the wheel can still give of one rarity: only things you do not have. */
    private static List<Item> pool(int rarity) {
        List<Item> pool = new ArrayList<Item>();
        for (Item item : ITEMS) {
            // Bought-only items above common stay out of the wheel
            if (item.rarity == rarity && (item.price == 0 || rarity == 0) && !owns(item)) pool.add(item);
        }
        return pool;
    }

    /** Weight of each rarity; a rarity you have completed drops out, so there are never duplicates. */
    static int[] chances() {
        int[] out = new int[WEIGHTS.length];
        for (int i = 0; i < WEIGHTS.length; i++) out[i] = pool(i).isEmpty() ? 0 : WEIGHTS[i];
        return out;
    }

    static boolean wheelComplete() {
        for (int c : chances()) {
            if (c > 0) return false;
        }
        return true;
    }

    /** Quests start again each day. */
    private static String today() {
        String day = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        if (!NovaClient.config.get("shop", "Day", "").getString().equals(day)) {
            NovaClient.config.get("shop", "Day", "").set(day);
            // BedWars wins carry on over days; the other quests start again
            NovaClient.config.get("shop", STATS[MINUTES], 0).set(0);
            NovaClient.config.get("shop", STATS[KILLS], 0).set(0);
            List<String> kept = new ArrayList<String>();
            for (String s : NovaClient.config.get("shop", "Done", new String[0]).getStringList()) {
                if (s.contains("BedWars")) kept.add(s);
            }
            NovaClient.config.get("shop", "Done", new String[0]).set(kept.toArray(new String[0]));
        }
        return day;
    }

    static int progress(Quest quest) {
        today();
        return Math.min(quest.goal, NovaClient.config.get("shop", STATS[quest.stat], 0).getInt());
    }

    static void count(int stat) {
        today();
        int value = NovaClient.config.get("shop", STATS[stat], 0).getInt() + 1;
        NovaClient.config.get("shop", STATS[stat], 0).set(value);
        List<String> done = new ArrayList<String>();
        for (String s : NovaClient.config.get("shop", "Done", new String[0]).getStringList()) done.add(s);
        for (Quest quest : QUESTS) {
            if (quest.stat != stat || value < quest.goal || done.contains(quest.name)) continue;
            done.add(quest.name);
            addCoins(quest.reward);
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer != null) {
                mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7d[Moon Client]\u00a7r Quest done: "
                        + quest.name + " \u00a7e+" + quest.reward + " coins"));
            }
        }
        // After the biggest win quest the three win quests start over
        if (stat == WINS && value >= 25) {
            NovaClient.config.get("shop", STATS[WINS], 0).set(0);
            for (Quest quest : QUESTS) {
                if (quest.stat == WINS) done.remove(quest.name);
            }
        }
        NovaClient.config.get("shop", "Done", new String[0]).set(done.toArray(new String[0]));
        NovaClient.config.save();
    }
}
