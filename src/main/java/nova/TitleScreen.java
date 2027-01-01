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
import org.lwjgl.Sys;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Map;

/** Main menu: buttons on the left, your character on the right, a cosy scene behind. */
public class TitleScreen extends GuiScreen {
    private static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Wardrobe", "Screenshots",
            "Mod Menu", "Options", "Quit"};
    private final long openedAt = Minecraft.getSystemTime();
    private static long introStart;
    private static ResourceLocation custom;
    private static boolean loaded;
    private final float[] hover = new float[BUTTONS.length];
    private final Cosmetics cosmetics = new Cosmetics();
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

    private int buttonY(int i) {
        return height / 2 - BUTTONS.length * 11 + 16 + i * 22;
    }

    private int buttonX() {
        return Math.max(10, width / 20);
    }

    private int characterX() {
        return (int) (width * 0.72F);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float time = (Minecraft.getSystemTime() % 3600000L) / 1000F;
        float in = Math.min(1F, (Minecraft.getSystemTime() - openedAt) / 700F);
        int accent = NovaClient.accentColor() & 0xFFFFFF;
        scene(width, height);
        int left = buttonX();

        // Dark column holding the logo and the buttons
        Ui.round(left - 8, buttonY(0) - 34, 156, buttonY(BUTTONS.length) - buttonY(0) + 40, 8, 0x99101012);
        GlStateManager.pushMatrix();
        GlStateManager.translate(left + 70, buttonY(0) - 25, 0);
        GlStateManager.scale(2F, 2F, 1F);
        int half = fontRendererObj.getStringWidth("SEclient") / 2;
        fontRendererObj.drawStringWithShadow("SE", -half, 0, 0xFF4455);
        fontRendererObj.drawStringWithShadow("client", -half + fontRendererObj.getStringWidth("SE"), 0, 0xFFFFFF);
        GlStateManager.popMatrix();

        for (int i = 0; i < BUTTONS.length; i++) {
            int y = buttonY(i);
            // Buttons slide in one after another
            float slide = Math.max(0F, Math.min(1F, in * 2F - i * 0.16F));
            boolean over = NovaMenu.inside(mouseX, mouseY, left, y, 140, 19);
            hover[i] += ((over ? 1F : 0F) - hover[i]) * 0.2F;
            int x = left - (int) ((1F - slide) * 220);
            boolean red = i == 4;
            Ui.round(x, y, 140, 19, 3, red ? (over ? 0xFFE03040 : 0xFFB41E2C) : over ? 0xEE34343A : 0xDD1C1C20);
            if (hover[i] > 0.05F) Ui.round(x, y, 2 + hover[i] * 2, 19, 1, 0xFFFF4455);
            drawCenteredString(fontRendererObj, BUTTONS[i], x + 70, y + 6, 0xFFFFFF);
        }

        character(cosmetics, characterX(), height * 0.85F, height * 0.27F, turn, mouseX, mouseY, time);
        String name = mc.getSession().getUsername();
        int cx = characterX();
        int nameHalf = fontRendererObj.getStringWidth(name) / 2 + 8;
        Ui.round(cx - nameHalf, height - 34, nameHalf * 2, 14, 5, 0xAA101018);
        drawCenteredString(fontRendererObj, name, cx, height - 31, 0xFFFFFF);

        boolean overProfile = NovaMenu.inside(mouseX, mouseY, width - 112, 8, 104, 18);
        Ui.round(width - 112, 8, 104, 18, 6, overProfile ? 0xDD000000 | accent : 0xAA101018);
        drawCenteredString(fontRendererObj, "Profile " + (NovaClient.profile + 1) + "  >", width - 60, 13, 0xFFFFFF);
        boolean overSkin = NovaMenu.inside(mouseX, mouseY, width - 112, 30, 104, 18);
        Ui.round(width - 112, 30, 104, 18, 6, overSkin ? 0xDD000000 | accent : 0xAA101018);
        drawCenteredString(fontRendererObj, "Skin & Sync", width - 60, 35, 0xFFFFFF);

        boolean overTheme = NovaMenu.inside(mouseX, mouseY, width - 112, 52, 104, 18);
        Ui.round(width - 112, 52, 104, 18, 6, overTheme ? 0xDD000000 | accent : 0xAA101018);
        drawCenteredString(fontRendererObj, "Themes", width - 60, 57, 0xFFFFFF);

        intro();
        drawString(fontRendererObj, "SEclient 2.3 - drag your character to spin it", 4, height - 11, 0xDDDDDD);
    }

    /** Your character with skin and cosmetics, feet at (cx, feet), s pixels to a block. */
    static void character(Cosmetics cosmetics, int cx, float feet, float s, float turn, int mouseX, int mouseY,
                          float time) {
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

        ModelPlayer model = new ModelPlayer(0F, slim);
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

        cosmetics.preview(turn, head, pitch);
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
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2F, height / 2F - 24, 0);
        float zoom = 3F + Math.min(1F, t * 2F) * 2F;
        GlStateManager.scale(zoom, zoom, 1F);
        fontRendererObj.drawString("SEclient", -fontRendererObj.getStringWidth("SEclient") / 2, 0,
                (alpha << 24) | 0xFFFFFF);
        GlStateManager.popMatrix();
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
            if (!NovaMenu.inside(mouseX, mouseY, buttonX(), buttonY(i), 140, 19)) continue;
            if (i == 0) mc.displayGuiScreen(new GuiSelectWorld(this));
            else if (i == 1) mc.displayGuiScreen(new GuiMultiplayer(this));
            else if (i == 2) {
                mc.displayGuiScreen(new Wardrobe(this));
            } else if (i == 3) {
                File shots = new File(NovaClient.gameDir, "screenshots");
                shots.mkdirs();
                Sys.openURL(shots.toURI().toString());
            } else if (i == 4) mc.displayGuiScreen(new NovaMenu(this));
            else if (i == 5) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            else mc.shutdown();
            return;
        }
        if (NovaMenu.inside(mouseX, mouseY, width - 112, 8, 104, 18)) NovaClient.nextProfile();
        else if (NovaMenu.inside(mouseX, mouseY, width - 112, 30, 104, 18)) mc.displayGuiScreen(new SyncScreen(this));
        else if (NovaMenu.inside(mouseX, mouseY, width - 112, 52, 104, 18)) mc.displayGuiScreen(new ThemeScreen(this));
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
