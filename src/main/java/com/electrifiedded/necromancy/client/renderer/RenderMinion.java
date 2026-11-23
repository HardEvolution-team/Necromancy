package com.electrifiedded.necromancy.client.renderer;

import com.electrifiedded.necromancy.client.model.ModelMinion;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

/** Minions and their working form (any {@link com.electrifiedded.necromancy.api.IMinionBody}). */
public class RenderMinion<T extends EntityLiving> extends RenderLiving<T> {
    private static final ResourceLocation ZOMBIE = new ResourceLocation("textures/entity/zombie/zombie.png");

    public RenderMinion(RenderManager manager) {
        super(manager, new ModelMinion(), 0.5F);
        addLayer(new LayerMinionHeldItem(this));
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return ZOMBIE;
    }
}
