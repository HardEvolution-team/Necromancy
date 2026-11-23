package com.electrifiedded.necromancy.client.renderer;

import com.electrifiedded.necromancy.api.BodyPart;
import com.electrifiedded.necromancy.client.model.ModelMinion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHandSide;

/**
 * Held items of a stitched minion: in the hand at the end of whatever arm it has on that side (main hand
 * on the main arm side, off hand on the other), wherever the model put that arm. A creature without arms
 * (spider body, quadruped whose "arms" are front legs) carries its main hand item in its mouth.
 */
public class LayerMinionHeldItem implements LayerRenderer<EntityLivingBase> {

    private final RenderLivingBase<?> renderer;

    public LayerMinionHeldItem(RenderLivingBase<?> renderer) {
        this.renderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                              float netHeadYaw, float headPitch, float scale) {
        if (!(renderer.getMainModel() instanceof ModelMinion)) return;
        ModelMinion model = (ModelMinion) renderer.getMainModel();
        boolean rightMain = entity.getPrimaryHand() == EnumHandSide.RIGHT;
        ItemStack main = entity.getHeldItemMainhand(), off = entity.getHeldItemOffhand();
        EnumHandSide mainSide = rightMain ? EnumHandSide.RIGHT : EnumHandSide.LEFT;
        boolean armsUsable = !model.armsAreLegs();
        if (!main.isEmpty()) {
            ModelMinion.Placed arm = armsUsable ? model.arm(mainSide) : null;
            // only one arm, on the other side: it takes the tool
            if (arm == null && armsUsable) {
                arm = model.arm(mainSide.opposite());
                if (arm != null) mainSide = mainSide.opposite();
            }
            if (arm != null) renderInArm(entity, model, arm, main, mainSide);
            else if (model.head() != null) renderInMouth(entity, model, model.head(), main);
        }
        if (!off.isEmpty() && armsUsable) {
            EnumHandSide offSide = rightMain ? EnumHandSide.LEFT : EnumHandSide.RIGHT;
            ModelMinion.Placed arm = model.arm(offSide);
            if (arm != null && offSide != mainSide) renderInArm(entity, model, arm, off, offSide);
        }
    }

    private void renderInArm(EntityLivingBase entity, ModelMinion model, ModelMinion.Placed arm, ItemStack stack, EnumHandSide side) {
        BodyPart part = arm.parts[0];
        BodyPart hand = part;
        while (hand.tip != null) hand = hand.tip;
        if (hand.cubeList.isEmpty()) return;
        ModelBox box = hand.cubeList.get(0);
        GlStateManager.pushMatrix();
        arm.begin(entity, model);
        part.postRender(0.0625F);
        while (part.tip != null) { part = part.tip; part.postRender(0.0625F); }
        // vanilla puts the item at the bottom (y 10), front (z -2), middle (x -1 right, +1 left) of a biped
        // arm: move from there to the same spot of this arm's box
        boolean left = side == EnumHandSide.LEFT;
        float midX = (box.posX1 + box.posX2) / 2;
        float vanillaX = left ? 1 : -1;
        GlStateManager.translate((midX - vanillaX) / 16F, (box.posY2 - 10) / 16F, (box.posZ1 + 2) / 16F);
        GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
        Minecraft.getMinecraft().getItemRenderer().renderItemSide(entity, stack,
                left ? ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND : ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND, left);
        arm.end(entity, model);
        GlStateManager.popMatrix();
    }

    private void renderInMouth(EntityLivingBase entity, ModelMinion model, ModelMinion.Placed head, ItemStack stack) {
        BodyPart part = head.parts[0];
        if (part.cubeList.isEmpty()) return;
        ModelBox box = part.cubeList.get(0);
        GlStateManager.pushMatrix();
        head.begin(entity, model);
        part.postRender(0.0625F);
        // held crosswise in front of the lower jaw
        GlStateManager.translate((box.posX1 + box.posX2) / 32F, (box.posY2 - 1) / 16F, box.posZ1 / 16F - 0.05F);
        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-90.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.scale(0.6F, 0.6F, 0.6F);
        Minecraft.getMinecraft().getItemRenderer().renderItemSide(entity, stack, ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND, false);
        head.end(entity, model);
        GlStateManager.popMatrix();
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
