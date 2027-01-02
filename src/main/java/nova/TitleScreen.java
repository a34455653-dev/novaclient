package nova;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Map;

/** Main menu: buttons on the left, your character on the right, a cosy scene behind. */
public class TitleScreen extends GuiScreen {
    // The first five stack on the left; Options and Quit sit in the top right corner
    private static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Wardrobe", "Screenshots",
            "Mod Menu", "Options", "Quit"};
    private static final char[] SYMBOLS = {Icons.USER, Icons.USERS, Icons.SHIRT, Icons.IMAGES, Icons.SLIDERS,
            Icons.GEAR, Icons.POWER_OFF};
    private static final int STACK = 5;
    private static final String[] SMALL = {"Profile", "Skin & Sync", "Themes"};
    private final long openedAt = Minecraft.getSystemTime();
    private static long introStart;
    private static ResourceLocation custom;
    private static boolean loaded;
    private final float[] hover = new float[BUTTONS.length];
    private final Cosmetics cosmetics = new Cosmetics();
    private static final ModelPlayer[] models = new ModelPlayer[2];
    private float turn = -20F;
    private int dragFrom = -1;

    /** The animated background, also used behind client menus opened from here. */
    static void scene(int width, int height) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        ResourceLocation background = background();
        if (background != null) {
            GlStateManager.color(1F, 1F, 1F, 1F);
            Minecraft.getMinecraft().getTextureManager().bindTexture(background);
            Gui.drawModalRectWithCustomSizedTexture(0, 0, 0, 0, width, height, width, height);
        } else {
            Themes.draw(NovaClient.titleStyle, width, height, time);
        }
    }

    /** x, y, width and height of a button. */
    private int[] box(int i) {
        float size = Math.min(NovaClient.buttonPercent / 100F, height / 236F);
        if (i < STACK) {
            int bw = (int) (172 * size);
            int bh = (int) (28 * size);
            int gap = (int) (6 * size);
            int top = (height - STACK * bh - (STACK - 1) * gap) / 2 + (int) (18 * size);
            return new int[]{Math.max(14, width / 18), top + i * (bh + gap), bw, bh};
        }
        int bw = (int) (82 * size);
        int bh = (int) (22 * size);
        return new int[]{width - 10 - (BUTTONS.length - i) * (bw + 6) + 6, 10, bw, bh};
    }

    private int[] small(int i) {
        return new int[]{width - 110, height - 74 + i * 22, 100, 18};
    }

    private static boolean over(int[] b, int mouseX, int mouseY) {
        return NovaMenu.inside(mouseX, mouseY, b[0], b[1], b[2], b[3]);
    }

    private int characterX() {
        return (int) (width * 0.72F);
    }

    private static void shadowed(Type type, String text, float x, float y, float size, int color) {
        type.draw(text, x + 0.7F, y + 0.7F, size, 0x90000000);
        type.draw(text, x, y, size, color);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 255;
            out |= (int) (from + ((b >> shift & 255) - from) * Math.max(0F, Math.min(1F, t))) << shift;
        }
        return out;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        float in = Math.min(1F, (Minecraft.getSystemTime() - openedAt) / 700F);
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        scene(width, height);
        // A soft shade on the left so the buttons stand out, with no box or border
        drawGradientRect(0, 0, width, height, 0x22000000, 0x77000000);

        int[] first = box(0);
        float logo = Math.min(30F, first[3] * 1.15F);
        float logoX = first[0];
        float logoY = first[1] - logo * 1.25F;
        float mark = logo * 1.3F;
        Badge.logo(logoX - 3, logoY + logo * 0.35F - mark / 2, mark);
        float textX = logoX + mark + 2;
        Type.BOLD.draw("Moon", textX, logoY, logo * 0.85F, 0xFF000000 | accent);
        Type.BOLD.draw("Client", textX + Type.BOLD.width("Moon ", logo * 0.85F), logoY, logo * 0.85F, 0xFFFFFFFF);

        for (int i = 0; i < BUTTONS.length; i++) {
            int[] b = box(i);
            // Buttons slide in one after another
            float slide = i < STACK ? Math.max(0F, Math.min(1F, in * 2F - i * 0.16F)) : 1F;
            hover[i] += ((over(b, mouseX, mouseY) ? 1F : 0F) - hover[i]) * 0.2F;
            float x = b[0] - (1F - slide) * 260 + hover[i] * 7;
            float size = b[3] * 0.44F;
            float textY = b[1] + (b[3] - size * 0.7F) / 2F;
            // No boxes: the words themselves take the theme colour under the mouse
            int color = 0xFF000000 | mix(0xECECF4, accent, hover[i]);
            Type.icon(SYMBOLS[i], x + b[3] * 0.42F + 0.7F, b[1] + b[3] / 2F + 0.7F, size, 0x90000000);
            Type.icon(SYMBOLS[i], x + b[3] * 0.42F, b[1] + b[3] / 2F, size, color);
            shadowed(Type.REGULAR, BUTTONS[i], x + b[3] * 0.95F, textY, size, color);
        }

        character(cosmetics, characterX(), height * 0.85F, height * 0.27F, turn, mouseX, mouseY, time);
        String name = mc.getSession().getUsername();
        int cx = characterX();
        shadowed(Type.REGULAR, name, cx - Type.REGULAR.width(name, 9F) / 2, height - 30, 9F, 0xFFFFFFFF);

        for (int i = 0; i < SMALL.length; i++) {
            int[] b = small(i);
            String text = i == 0 ? "Profile " + (NovaClient.profile + 1) : SMALL[i];
            shadowed(Type.REGULAR, text, b[0] + b[2] - Type.REGULAR.width(text, 8.5F), b[1] + 6, 8.5F,
                    over(b, mouseX, mouseY) ? 0xFF000000 | accent : 0xFFD0D0DC);
        }

        intro();
        Type.REGULAR.draw("Moon Client 3.1", 5, height - 10, 7.5F, 0xFFBBBBCC);
    }

    /** Your character with skin and cosmetics, feet at (cx, feet), s pixels to a block. */
    static void character(Cosmetics cosmetics, int cx, float feet, float s, float turn, int mouseX, int mouseY,
                          float time) {
        character(cosmetics, null, cx, feet, s, turn, mouseX, mouseY, time);
    }

    /** As above but wearing the given look; null means what you have on. */
    static void character(Cosmetics cosmetics, Look look, int cx, float feet, float s, float turn, int mouseX,
                          int mouseY, float time) {
        Minecraft mc = Minecraft.getMinecraft();
        ResourceLocation skin = Sync.ownSkin;
        boolean slim = Sync.slim;
        if (skin == null) {
            GameProfile profile = mc.getSession().getProfile();
            Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures =
                    mc.getSkinManager().loadSkinFromCache(profile);
            MinecraftProfileTexture own = textures.get(MinecraftProfileTexture.Type.SKIN);
            if (own != null) {
                skin = mc.getSkinManager().loadSkin(own, MinecraftProfileTexture.Type.SKIN);
                slim = "slim".equals(own.getMetadata("model"));
            } else {
                skin = DefaultPlayerSkin.getDefaultSkin(EntityPlayer.getUUID(profile));
                slim = "slim".equals(DefaultPlayerSkin.getSkinType(EntityPlayer.getUUID(profile)));
            }
        }
        // The head follows the mouse
        float head = turn - Math.max(-45F, Math.min(45F, (mouseX - cx) / 5F));
        float pitch = Math.max(-30F, Math.min(30F, (mouseY - (feet - s * 1.6F)) / 6F));

        // Kept and reused: a new model every frame would use up graphics memory
        int arms = slim ? 1 : 0;
        if (models[arms] == null) models[arms] = new ModelPlayer(0F, slim);
        ModelPlayer model = models[arms];
        float toRadians = (float) Math.PI / 180F;
        model.bipedHead.rotateAngleY = (head - turn) * toRadians;
        model.bipedHead.rotateAngleX = pitch * toRadians;
        ModelBase.copyModelAngles(model.bipedHead, model.bipedHeadwear);
        model.bipedRightArm.rotateAngleZ = 0.07F + (float) Math.sin(time * 1.6) * 0.03F;
        model.bipedLeftArm.rotateAngleZ = -model.bipedRightArm.rotateAngleZ;
        model.bipedRightArm.rotateAngleX = (float) Math.sin(time * 1.2) * 0.05F;
        model.bipedLeftArm.rotateAngleX = -model.bipedRightArm.rotateAngleX;
        ModelBase.copyModelAngles(model.bipedRightArm, model.bipedRightArmwear);
        ModelBase.copyModelAngles(model.bipedLeftArm, model.bipedLeftArmwear);

        GlStateManager.enableDepth();
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, feet, 300F);
        GlStateManager.scale(-s, s, s);
        GlStateManager.rotate(180F, 0F, 0F, 1F);

        GlStateManager.pushMatrix();
        GlStateManager.rotate(180F - turn, 0F, 1F, 0F);
        GlStateManager.scale(-0.9375F, -0.9375F, 0.9375F);
        GlStateManager.translate(0F, -1.5078F, 0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.color(1F, 1F, 1F, 1F);
        mc.getTextureManager().bindTexture(skin);
        model.bipedHead.render(0.0625F);
        model.bipedBody.render(0.0625F);
        model.bipedRightArm.render(0.0625F);
        model.bipedLeftArm.render(0.0625F);
        model.bipedRightLeg.render(0.0625F);
        model.bipedLeftLeg.render(0.0625F);
        GlStateManager.enableBlend();
        model.bipedHeadwear.render(0.0625F);
        model.bipedBodyWear.render(0.0625F);
        model.bipedRightArmwear.render(0.0625F);
        model.bipedLeftArmwear.render(0.0625F);
        model.bipedRightLegwear.render(0.0625F);
        model.bipedLeftLegwear.render(0.0625F);
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();

        cosmetics.preview(look == null ? Sync.ownLook() : look, turn, head, pitch);
        GlStateManager.popMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    /** The player's own seclient/background.png, loaded once per launch. */
    private static ResourceLocation background() {
        if (loaded) return custom;
        loaded = true;
        File file = new File(Capes.folder(), "background.png");
        try {
            if (!file.isFile() || file.length() > 16_000_000L) return null;
            BufferedImage image = ImageIO.read(file);
            if (image != null && image.getWidth() <= 4096 && image.getHeight() <= 4096) {
                custom = Minecraft.getMinecraft().getTextureManager()
                        .getDynamicTextureLocation("sebackground", new DynamicTexture(image));
            }
        } catch (IOException e) {
            custom = null;
        }
        return custom;
    }

    /** Plays once per launch: a black screen with a filling bar that fades into the menu. */
    private void intro() {
        if (introStart == 0) introStart = Minecraft.getSystemTime();
        float t = (Minecraft.getSystemTime() - introStart) / 2600F;
        if (t >= 1F) return;
        int alpha = t < 0.75F ? 255 : (int) (255 * (1F - t) * 4);
        // Very low alpha text would render fully opaque, so stop before that
        if (alpha < 8) return;
        GlStateManager.pushMatrix();
        // In front of the character
        GlStateManager.translate(0F, 0F, 700F);
        drawRect(0, 0, width, height, alpha << 24);
        GlStateManager.enableBlend();
        Type.BOLD.centered("Moon Client", width / 2F, height / 2F - 24, 24F + Math.min(1F, t * 2F) * 14F,
                (alpha << 24) | 0xFFFFFF);
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        Ui.round(width / 2 - 70, height / 2 + 30, 140, 4, 2, (alpha / 4 << 24) | 0xFFFFFF);
        Ui.round(width / 2 - 70, height / 2 + 30, Math.max(4F, 140 * Math.min(1F, t / 0.7F)), 4, 2,
                (alpha << 24) | accent);
        GlStateManager.popMatrix();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) return;
        for (int i = 0; i < BUTTONS.length; i++) {
            if (!over(box(i), mouseX, mouseY)) continue;
            if (i == 0) mc.displayGuiScreen(new GuiSelectWorld(this));
            else if (i == 1) mc.displayGuiScreen(new GuiMultiplayer(this));
            else if (i == 2) mc.displayGuiScreen(new Wardrobe(this));
            else if (i == 3) {
                mc.displayGuiScreen(new Gallery(this));
            } else if (i == 4) mc.displayGuiScreen(new NovaMenu(this));
            else if (i == 5) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            else mc.shutdown();
            return;
        }
        if (over(small(0), mouseX, mouseY)) NovaClient.nextProfile();
        else if (over(small(1), mouseX, mouseY)) mc.displayGuiScreen(new SyncScreen(this));
        else if (over(small(2), mouseX, mouseY)) mc.displayGuiScreen(new ThemeScreen(this));
        else if (Math.abs(mouseX - characterX()) < height / 4) dragFrom = mouseX;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragFrom < 0) return;
        turn -= (mouseX - dragFrom) * 2F;
        dragFrom = mouseX;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragFrom = -1;
    }

    @Override
    protected void keyTyped(char c, int key) {
        // Escape must not close the main menu
    }
}
