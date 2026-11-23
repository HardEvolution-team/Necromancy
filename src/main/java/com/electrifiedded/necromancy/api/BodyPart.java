package com.electrifiedded.necromancy.api;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class BodyPart extends ModelRenderer {

    public String name;
    public NecroEntityBase entity;

    public float[] torsoPos;
    public float[] armLeftPos;
    public float[] armRightPos;
    public float[] headPos;

    /** Child that holds the item (the hand end of a jointed arm); followed by the held-item layer. */
    public BodyPart tip;

    private final ModelBase owner;

    /** Rest pose, restored by {@link #rest()} before the animation of a frame is added. */
    public float restX, restY, restZ;

    public BodyPart(NecroEntityBase base, ModelBase model, int textureXOffset, int textureYOffset) {
        super(model, textureXOffset, textureYOffset);
        owner = model;
        entity = base;
        name = base.mobName;
        textureHeight = base.textureHeight;
        textureWidth = base.textureWidth;
    }

    public BodyPart(NecroEntityBase base, float[] torsoPos, ModelBase model, int textureXOffset, int textureYOffset) {
        this(base, model, textureXOffset, textureYOffset);
        this.torsoPos = torsoPos;
    }

    public BodyPart(NecroEntityBase base, float[] armLeftPos, float[] armRightPos, float[] headPos, ModelBase model, int textureXOffset, int textureYOffset) {
        this(base, model, textureXOffset, textureYOffset);
        this.armLeftPos = armLeftPos;
        this.armRightPos = armRightPos;
        this.headPos = headPos;
    }

    /** A child part at {@code x,y,z} of this one (texture size of the same mob). */
    public BodyPart child(int u, int v, float x, float y, float z) {
        BodyPart c = new BodyPart(entity, owner, u, v);
        c.setRotationPoint(x, y, z);
        addChild(c);
        return c;
    }

    public BodyPart pose(float x, float y, float z) {
        restX = x; restY = y; restZ = z;
        rotateAngleX = x; rotateAngleY = y; rotateAngleZ = z;
        return this;
    }

    public BodyPart box(float x, float y, float z, int w, int h, int d, float inflate) {
        addBox(x, y, z, w, h, d, inflate);
        return this;
    }

    public BodyPart mirrored(boolean m) {
        mirror = m;
        return this;
    }

    /** Back to the rest pose, this part and all children. */
    public void rest() {
        rotateAngleX = restX; rotateAngleY = restY; rotateAngleZ = restZ;
        if (childModels != null) for (net.minecraft.client.model.ModelRenderer c : childModels) if (c instanceof BodyPart) ((BodyPart) c).rest();
    }
}
