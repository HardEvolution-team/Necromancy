package com.electrifiedded.necromancy.compat.mutants;

import com.electrifiedded.necromancy.api.BodyPart;
import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.IMinionBody;
import com.electrifiedded.necromancy.api.MinionAnim;
import com.electrifiedded.necromancy.api.NecroEntityRegistry;
import com.electrifiedded.necromancy.api.NecroEntityBiped;
import com.electrifiedded.necromancy.api.WorkTraits;
import com.electrifiedded.necromancy.item.ItemBodyPart;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Body parts sewn from mutants (Mutant Creatures Legacy). Rendered with the mutant's own texture (loaded from
 * that mod at run time) and drawn smaller than the real mutant, so a stitched pet stays about two blocks high.
 * The parts are far stronger than vanilla ones and carry the mutant's powers ({@link MutantPowers}).
 */
public abstract class NecroEntityMutant extends NecroEntityBiped {

    /** Mutant Creatures items are registered after Necromancy's pre-init: recipes are built in post-init. */
    protected NecroEntityMutant(String mobName, String textureDomainPath, int texW, int texH) {
        super(mobName);
        texture = new ResourceLocation(MutantCompat.MODID, textureDomainPath);
        textureWidth = texW;
        textureHeight = texH;
        headItem = part("Head");
        torsoItem = part("Torso");
        armItem = part("Arm");
        legItem = part("Legs");
    }

    protected ItemStack part(String which) {
        String n = mobName + " " + which;
        return ItemBodyPart.necroEntities.contains(n) ? ItemBodyPart.getItemStackFromName(n, 1) : ItemStack.EMPTY;
    }

    @Override
    public void initRecipes() {
        // done in post-init through buildRecipes(), when the mutant drops exist
    }

    /** Called from {@link MutantCompat#postInit()} before the sewing recipes are collected. */
    public abstract void buildRecipes();

    /** Scale the parts are drawn at. */
    protected abstract float drawScale();

    @Override
    @SideOnly(Side.CLIENT)
    public float partScale(BodyPartLocation location) {
        // sewn parts keep the size of the real mutant, also next to parts of other mobs
        return nativeScale();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void preRender(Entity entity, BodyPart[] parts, BodyPartLocation location, ModelBase model) {
        GL11.glPushMatrix();
        float s = partScale(location);
        GL11.glScalef(s, s, s);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void postRender(Entity entity, BodyPart[] parts, BodyPartLocation location, ModelBase model) {
        GL11.glPopMatrix();
    }

    /** A part with one box at {@code u,v}. */
    @SideOnly(Side.CLIENT)
    protected BodyPart box(ModelBase model, int u, int v, float x, float y, float z, int w, int h, int d, float inflate) {
        BodyPart p = new BodyPart(this, model, u, v);
        p.addBox(x, y, z, w, h, d, inflate);
        return p;
    }

    /** A jointed part at a rotation point (children are added with {@link BodyPart#child}). */
    @SideOnly(Side.CLIENT)
    protected BodyPart joint(ModelBase model, int u, int v, float x, float y, float z) {
        BodyPart p = new BodyPart(this, model, u, v);
        p.setRotationPoint(x, y, z);
        return p;
    }

    /** Rest pose of the whole group before this frame's animation. */
    @SideOnly(Side.CLIENT)
    protected static void rest(BodyPart[] parts) {
        for (BodyPart p : parts) if (p != null) p.rest();
    }

    protected static final float PI = (float) Math.PI;

    // --- native layout: a minion sewn from this mutant only is drawn like the real mutant ---------------

    /** Render scale of the real mutant (its renderer's preRenderCallback). */
    public float nativeScale() {
        return 1F;
    }

    /**
     * Moves the GL matrix from model space (ground y = 24) to where the root joint of that group sits in the
     * real mutant model; {@code torso} is the (animated) torso group, so arms and head follow its bending.
     */
    @SideOnly(Side.CLIENT)
    public abstract void nativeTransform(BodyPartLocation location, BodyPart torso);

    @SideOnly(Side.CLIENT)
    protected static void t(float x, float y, float z) {
        GL11.glTranslatef(x / 16F, y / 16F, z / 16F);
    }

    @SideOnly(Side.CLIENT)
    protected static void rx(float a) {
        GL11.glRotatef(a * (180F / PI), 1, 0, 0);
    }

    /** Applies the transform of a part (rotation point + angles) like ModelRenderer.render does. */
    @SideOnly(Side.CLIENT)
    protected static void post(net.minecraft.client.model.ModelRenderer p) {
        if (p != null) p.postRender(0.0625F);
    }

    /** The child of a part sitting at that rotation point. */
    @SideOnly(Side.CLIENT)
    protected static net.minecraft.client.model.ModelRenderer kid(net.minecraft.client.model.ModelRenderer p, float x, float y, float z) {
        if (p == null || p.childModels == null) return null;
        for (net.minecraft.client.model.ModelRenderer c : p.childModels)
            if (Math.abs(c.rotationPointX - x) < 0.01F && Math.abs(c.rotationPointY - y) < 0.01F && Math.abs(c.rotationPointZ - z) < 0.01F) return c;
        return null;
    }


    /** A point given in the coordinates of the last part of {@code chain} (outermost part first) into the group's. */
    @SideOnly(Side.CLIENT)
    protected static float[] through(float x, float y, float z, net.minecraft.client.model.ModelRenderer... chain) {
        float[] v = {x, y, z};
        for (int i = chain.length - 1; i >= 0; i--)
            if (chain[i] != null) v = com.electrifiedded.necromancy.client.model.ModelMinion.transform(chain[i], v[0], v[1], v[2]);
        return v;
    }

    // --- attack animations ------------------------------------------------------------------------------

    @Override
    public boolean animatesAttacks() {
        return true;
    }

    /** The attack animation running on that creature ({@link MinionAnim}), none while the model measures itself. */
    protected static int action(Entity entity) {
        return entity == null || MinionAnim.restPose ? MinionAnim.NONE : MinionAnim.id(entity);
    }

    protected static float elapsed(Entity entity) {
        return MinionAnim.tick(entity);
    }

    protected static float clamp01(float f) {
        return f < 0 ? 0 : f > 1 ? 1 : f;
    }

    /** Ease weight: 0 to 1 over the first {@code in} ticks, back to 0 over the last {@code out} ticks of {@code len}. */
    protected static float ease(float t, float len, float in, float out) {
        float w = 1;
        if (in > 0) w = Math.min(w, t / in);
        if (out > 0) w = Math.min(w, (len - t) / out);
        return clamp01(w);
    }

    protected static float sinQ(float t) {
        return MathHelper.sin(t * PI / 2);
    }

    protected static float cosQ(float t) {
        return MathHelper.cos(t * PI / 2);
    }

    /** Whether the part at that location of the creature is this mutant's. */
    protected boolean mine(Entity entity, BodyPartLocation location) {
        if (!(entity instanceof IMinionBody)) return true;
        return mobName.equals(((IMinionBody) entity).getBodyPartsNames()[location.ordinal()]);
    }

    /**
     * Same test as the minion model's native layout: head, torso and legs (and arms, if any) are this mutant,
     * so every group hangs on the animated torso joints and bending of the torso carries arms and head along.
     * Otherwise a group sits on its own and has to add the torso's bend to its own angles.
     */
    protected boolean nativeBody(Entity entity) {
        if (!(entity instanceof IMinionBody)) return true;
        String[] n = ((IMinionBody) entity).getBodyPartsNames();
        if (!mobName.equals(n[0]) || !mobName.equals(n[1]) || !mobName.equals(n[4])) return false;
        for (int i = 2; i <= 3; i++) {
            if (n[i] != null && NecroEntityRegistry.registeredEntities.containsKey(n[i]) && !mobName.equals(n[i])) return false;
        }
        return true;
    }

    /** Angles of a group (all parts, children included) before an animation is added. */
    @SideOnly(Side.CLIENT)
    protected static float[] snap(BodyPart[] parts) {
        java.util.List<ModelRenderer> l = new java.util.ArrayList<>();
        for (BodyPart p : parts) collect(p, l);
        float[] a = new float[l.size() * 3];
        for (int i = 0; i < l.size(); i++) {
            ModelRenderer r = l.get(i);
            a[i * 3] = r.rotateAngleX; a[i * 3 + 1] = r.rotateAngleY; a[i * 3 + 2] = r.rotateAngleZ;
        }
        return a;
    }

    /** Blends the animated angles back towards {@code before} (w = 0: before, 1: fully animated). */
    @SideOnly(Side.CLIENT)
    protected static void fade(BodyPart[] parts, float[] before, float w) {
        if (w >= 1) return;
        java.util.List<ModelRenderer> l = new java.util.ArrayList<>();
        for (BodyPart p : parts) collect(p, l);
        for (int i = 0; i < l.size() && i * 3 + 2 < before.length; i++) {
            ModelRenderer r = l.get(i);
            r.rotateAngleX = before[i * 3] + (r.rotateAngleX - before[i * 3]) * w;
            r.rotateAngleY = before[i * 3 + 1] + (r.rotateAngleY - before[i * 3 + 1]) * w;
            r.rotateAngleZ = before[i * 3 + 2] + (r.rotateAngleZ - before[i * 3 + 2]) * w;
        }
    }

    @SideOnly(Side.CLIENT)
    private static void collect(ModelRenderer p, java.util.List<ModelRenderer> l) {
        if (p == null) return;
        l.add(p);
        if (p.childModels != null) for (ModelRenderer c : p.childModels) collect(c, l);
    }

    @Override
    public WorkTraits getWorkTraits(BodyPartLocation location) {
        return MutantTraits.get(mobName, location);
    }

    @Override
    public abstract void setAttributes(EntityLiving minion, BodyPartLocation location);
}
