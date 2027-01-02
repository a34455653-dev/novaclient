package nova;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

/** Dropped items: lying where they fall (Item Physics) or flat and facing you (2D Items). */
public class DroppedItems extends RenderEntityItem {
    private final RenderItem items;

    DroppedItems(RenderManager manager, RenderItem items) {
        super(manager, items);
        this.items = items;
    }

    @Override
    public void doRender(EntityItem entity, double x, double y, double z, float yaw, float partialTicks) {
        boolean physics = NovaClient.enabled[Utilities.ITEM_PHYSICS];
        ItemStack stack = entity.getEntityItem();
        if ((!physics && !NovaClient.enabled[Utilities.ITEMS_2D]) || stack == null || stack.getItem() == null) {
            super.doRender(entity, x, y, z, yaw, partialTicks);
            return;
        }
        boolean block = items.getItemModelMesher().getItemModel(stack).isGui3d();
        bindTexture(TextureMap.locationBlocksTexture);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        float age = entity.ticksExisted + partialTicks;
        if (physics) {
            GlStateManager.translate(0, block ? 0.13 : 0.03, 0);
            GlStateManager.rotate(entity.hoverStart * 57.3F, 0F, 1F, 0F);
            if (!entity.onGround) GlStateManager.rotate(age * 22F, 1F, 0F, 0F);
            else if (!block) GlStateManager.rotate(90F, 1F, 0F, 0F);
        } else {
            GlStateManager.translate(0, 0.25 + Math.sin(age / 10F + entity.hoverStart) * 0.08, 0);
            GlStateManager.rotate(-renderManager.playerViewY, 0F, 1F, 0F);
        }
        int copies = stack.stackSize > 32 ? 4 : stack.stackSize > 16 ? 3 : stack.stackSize > 1 ? 2 : 1;
        for (int i = 0; i < copies; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(i * 0.06, block ? i * 0.05 : i * 0.04, -i * 0.035);
            items.renderItem(stack, ItemCameraTransforms.TransformType.GROUND);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
    }
}
