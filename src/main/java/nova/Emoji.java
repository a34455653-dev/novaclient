package nova;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Emojis for the friends chat. They travel as short codes, so older versions still read them. */
final class Emoji {
    static final String[] CODES = {":smile:", ":grin:", ":joy:", ":wink:", ":cool:", ":love:", ":sad:", ":cry:",
            ":angry:", ":scream:", ":sleep:", ":think:", ":yes:", ":no:", ":wave:", ":pray:",
            ":heart:", ":broke:", ":fire:", ":skull:", ":crown:", ":star:", ":party:", ":gg:"};
    private static final String[][] SHORT = {{":)", ":smile:"}, {":D", ":grin:"}, {";)", ":wink:"},
            {":(", ":sad:"}, {":'(", ":cry:"}, {"<3", ":heart:"}, {"</3", ":broke:"}, {"B)", ":cool:"}};
    static final int SIZE = 10;
    private static final ResourceLocation SHEET = new ResourceLocation("novaclient", "textures/emoji.png");

    /** Turns typed faces such as :) into their codes. */
    static String convert(String text) {
        String[] words = text.split(" ", -1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            for (String[] s : SHORT) {
                if (word.equals(s[0])) word = s[1];
            }
            if (i > 0) out.append(' ');
            out.append(word);
        }
        return out.toString();
    }

    static void draw(int index, float x, float y, float size) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1F, 1F, 1F, 1F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(SHEET);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(size / 64F, size / 64F, 1F);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, (index % 8) * 64, (index / 8) * 64, 64, 64, 512, 192);
        GlStateManager.popMatrix();
    }

    /** One wrapped line: text pieces and emojis, in order. */
    static final class Row {
        final List<Object> parts = new ArrayList<Object>();
        int width;
    }

    static List<Row> wrap(String text, int width) {
        List<Row> rows = new ArrayList<Row>();
        Row row = new Row();
        rows.add(row);
        StringBuilder plain = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int emoji = -1;
            for (int e = 0; e < CODES.length && text.charAt(i) == ':'; e++) {
                if (text.startsWith(CODES[e], i)) emoji = e;
            }
            int add = emoji >= 0 ? SIZE + 1 : Minecraft.getMinecraft().fontRendererObj.getCharWidth(text.charAt(i));
            if (row.width + add > width && row.width > 0) {
                flush(row, plain);
                row = new Row();
                rows.add(row);
            }
            row.width += add;
            if (emoji >= 0) {
                flush(row, plain);
                row.parts.add(emoji);
                i += CODES[emoji].length();
            } else {
                plain.append(text.charAt(i));
                i++;
            }
        }
        flush(row, plain);
        return rows;
    }

    private static void flush(Row row, StringBuilder plain) {
        if (plain.length() == 0) return;
        row.parts.add(plain.toString());
        plain.setLength(0);
    }

    static void draw(Row row, int x, int y, int color) {
        for (Object part : row.parts) {
            if (part instanceof Integer) {
                draw((Integer) part, x, y - 1, SIZE);
                x += SIZE + 1;
            } else {
                x = Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow((String) part, x, y, color) - 1;
            }
        }
    }
}
