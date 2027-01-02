package nova;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** What one player is wearing. */
final class Look {
    final boolean[] on;
    final int[] size;
    final int[] color;
    final int[] speed;
    final int[] shape;
    int cape;
    boolean slim;
    String skinLink = "";
    String capeLink = "";

    Look(int modules) {
        on = new boolean[modules];
        size = new int[modules];
        color = new int[modules];
        speed = new int[modules];
        shape = new int[modules];
        java.util.Arrays.fill(speed, 1);
        java.util.Arrays.fill(size, 100);
        java.util.Arrays.fill(color, -1);
    }

    static boolean isCosmetic(int i) {
        return (i >= 9 && i <= 23) || (i >= 65 && i <= 79) || (i >= 81 && i <= 90) || (i >= 95 && i <= 98) || i == 107 || i == 108 || (i >= 109 && i <= 120) || (i >= 138 && i <= 141);
    }

    String encode(String name) {
        JsonObject o = new JsonObject();
        o.addProperty("se", 1);
        o.addProperty("name", name);
        JsonArray worn = new JsonArray();
        for (int i = 0; i < on.length; i++) {
            if (!on[i] || !isCosmetic(i)) continue;
            JsonArray item = new JsonArray();
            item.add(new com.google.gson.JsonPrimitive(i));
            // The 2nd and 3rd numbers are what older versions understand
            item.add(new com.google.gson.JsonPrimitive(2));
            item.add(new com.google.gson.JsonPrimitive(0));
            item.add(new com.google.gson.JsonPrimitive(speed[i]));
            item.add(new com.google.gson.JsonPrimitive(shape[i]));
            item.add(new com.google.gson.JsonPrimitive(size[i]));
            item.add(new com.google.gson.JsonPrimitive(color[i]));
            worn.add(item);
        }
        o.add("worn", worn);
        o.addProperty("cape", cape);
        o.addProperty("slim", slim);
        o.addProperty("skin", skinLink);
        o.addProperty("capeImage", capeLink);
        return o.toString();
    }

    /** Reads a message from someone else. Returns null for anything that does not fit. */
    static Object[] decode(String text, int modules, int capes) {
        try {
            JsonObject o = new JsonParser().parse(text).getAsJsonObject();
            if (o.get("se").getAsInt() != 1) return null;
            String name = o.get("name").getAsString();
            if (!name.matches("[A-Za-z0-9_]{1,16}")) return null;
            Look look = new Look(modules);
            for (JsonElement e : o.getAsJsonArray("worn")) {
                JsonArray item = e.getAsJsonArray();
                int i = item.get(0).getAsInt();
                if (i < 0 || i >= modules || !isCosmetic(i)) continue;
                look.on[i] = true;
                // Older versions of the client send only the first three numbers
                if (item.size() > 4) {
                    look.speed[i] = clamp(item.get(3).getAsInt(), 4);
                    look.shape[i] = clamp(item.get(4).getAsInt(), 4);
                }
                if (item.size() > 6) {
                    look.size[i] = Math.max(50, Math.min(200, item.get(5).getAsInt()));
                    look.color[i] = Math.max(-2, Math.min(0xFFFFFF, item.get(6).getAsInt()));
                }
            }
            look.cape = clamp(o.get("cape").getAsInt(), capes);
            look.slim = o.get("slim").getAsBoolean();
            look.skinLink = o.get("skin").getAsString();
            look.capeLink = o.get("capeImage").getAsString();
            return new Object[]{name, look};
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static int clamp(int value, int count) {
        return Math.max(0, Math.min(count - 1, value));
    }
}
