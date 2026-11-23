package com.electrifiedded.necromancy.client.model;

import com.electrifiedded.necromancy.api.BodyPart;
import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.IMinionBody;
import com.electrifiedded.necromancy.api.ISaddleAble;
import com.electrifiedded.necromancy.api.NecroEntityBase;
import com.electrifiedded.necromancy.api.NecroEntityRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

/**
 * A minion stitched together from the parts of up to five different mobs.
 * <p>
 * The original glued parts with hand-written offsets ("torsoPos", "headPos"...) that only matched the mob
 * they were written for: a spider torso on biped legs floated, cow legs sank into the ground, heads sat
 * inside chests, and every translate of the torso leaked into the arms and the head. Here every group is
 * measured instead (its real box bounds in rest pose, rotation and the mob's {@link NecroEntityBase#partScale()}
 * included) and placed by anchors:
 * <ul>
 * <li>legs stand on the ground,</li>
 * <li>the torso sits on top of the legs (a lying, quadruped torso with its back end over them),</li>
 * <li>arms hang from the shoulders of an upright torso, or carry the front of a lying one,</li>
 * <li>the head sits on the neck of an upright torso, or in front of a lying one.</li>
 * </ul>
 * Model space: 1 unit = 1 pixel, Y points down, the ground is at y = 24, -X is the creature's right side.
 */
public class ModelMinion extends ModelBase {

    /** Bounds of one part group in its own coordinates (pixels). */
    public static final class Bounds {
        public float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        public float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        void add(float x, float y, float z) {
            minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); maxZ = Math.max(maxZ, z);
        }

        boolean empty() {
            return minX > maxX;
        }

        float cx() { return (minX + maxX) / 2; }
        float cy() { return (minY + maxY) / 2; }
        float cz() { return (minZ + maxZ) / 2; }
        float w() { return maxX - minX; }
        float h() { return maxY - minY; }
        float d() { return maxZ - minZ; }
    }

    /** One placed group: parts plus where its anchor goes. */
    public static final class Placed {
        public NecroEntityBase mob;
        public BodyPartLocation location;
        public BodyPart[] parts;
        public Bounds bounds;
        public float scale = 1;
        /** own anchor (pixels, own coordinates) and where it is put (pixels, model coordinates) */
        public float ax, ay, az, tx, ty, tz;
        /** set when the whole minion is one mutant: drawn in the real mutant's layout and size */
        public com.electrifiedded.necromancy.compat.mutants.NecroEntityMutant nativeMob;
        public BodyPart nativeTorso;
        /** placed on a joint the torso reported ({@link NecroEntityBase#socket}) */
        public boolean socketed;

        /** Applies the placement (and the mob's pre-render transform) for this group. */
        public void begin(Entity entity, ModelBase model) {
            GL11.glPushMatrix();
            if (nativeMob != null) {
                float s = nativeMob.nativeScale();
                GL11.glTranslatef(0, 1.5F, 0);
                GL11.glScalef(s, s, s);
                GL11.glTranslatef(0, -1.5F, 0);
                nativeMob.nativeTransform(location, nativeTorso);
                return;
            }
            GL11.glTranslatef(tx / 16F, ty / 16F, tz / 16F);
            mob.preRender(entity, parts, location, model);
            GL11.glTranslatef(-ax / 16F, -ay / 16F, -az / 16F);
        }

        public void end(Entity entity, ModelBase model) {
            if (nativeMob != null) { GL11.glPopMatrix(); return; }
            mob.postRender(entity, parts, location, model);
            GL11.glPopMatrix();
        }
    }

    private static final Map<String, Bounds> BOUNDS = new HashMap<>();

    private final Placed[] placed = new Placed[5];
    private String[] names = new String[5];
    private boolean lyingTorso;
    /** side faces of the placed torso (model pixels) */
    private float tMinX, tMaxX;

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks) {
        super.setLivingAnimations(entity, limbSwing, limbSwingAmount, partialTicks);
        com.electrifiedded.necromancy.api.MinionAnim.partial = partialTicks;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof IMinionBody)) return;
        IMinionBody body = (IMinionBody) entity;
        layout(entity, body);
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        // arms and head ride on the torso's joints as it bends (attacks, breathing)
        Placed torsoP = placed[BodyPartLocation.Torso.ordinal()];
        if (torsoP != null && torsoP.nativeMob == null && !lyingTorso) placeSockets(torsoP, placed[BodyPartLocation.ArmLeft.ordinal()],
                placed[BodyPartLocation.ArmRight.ordinal()], placed[BodyPartLocation.Head.ordinal()], true);
        for (int i = 0; i < 5; i++) {
            Placed p = placed[order(i)];
            if (p == null) continue;
            bind(p.mob);
            p.begin(entity, this);
            for (BodyPart part : p.parts) part.render(scale);
            if (p.location == BodyPartLocation.Torso && p.mob instanceof ISaddleAble && body.getSaddled()) {
                Minecraft.getMinecraft().getTextureManager().bindTexture(((ISaddleAble) p.mob).getSaddleTex());
                for (BodyPart part : p.parts) part.render(scale);
            }
            p.end(entity, this);
        }
    }

    /** Legs, torso, arms, head: same order as the original (matters for translucent parts only). */
    private static int order(int i) {
        switch (i) {
            case 0: return BodyPartLocation.Legs.ordinal();
            case 1: return BodyPartLocation.Torso.ordinal();
            case 2: return BodyPartLocation.ArmLeft.ordinal();
            case 3: return BodyPartLocation.ArmRight.ordinal();
            default: return BodyPartLocation.Head.ordinal();
        }
    }

    private void bind(NecroEntityBase mob) {
        textureHeight = mob.textureHeight;
        textureWidth = mob.textureWidth;
        Minecraft.getMinecraft().getTextureManager().bindTexture(mob.texture);
    }

    // --- layout ---------------------------------------------------------------------------------------

    private Placed group(String name, BodyPartLocation location, Entity entity) {
        NecroEntityBase mob = NecroEntityRegistry.registeredEntities.get(name);
        if (mob == null) return null;
        BodyPart[] parts = mob.getParts(location, this);
        if (parts == null || parts.length == 0 || parts[0] == null) return null;
        Placed p = new Placed();
        p.mob = mob;
        p.location = location;
        p.parts = parts;
        p.scale = mob.partScale(location);
        p.bounds = BOUNDS.computeIfAbsent(name + "|" + location, k -> measure(mob, parts, location, entity));
        if (p.bounds.empty()) return null;
        return p;
    }

    /** Box bounds of a group in rest pose (rotation angles of a standing, idle mob). */
    private Bounds measure(NecroEntityBase mob, BodyPart[] parts, BodyPartLocation location, Entity entity) {
        com.electrifiedded.necromancy.api.MinionAnim.restPose = true;
        mob.setRotationAngles(0, 0, 0, 0, 0, 0.0625F, entity, parts, location);
        com.electrifiedded.necromancy.api.MinionAnim.restPose = false;
        Bounds b = new Bounds();
        for (BodyPart part : parts) addPart(b, part);
        return b;
    }

    private static void addPart(Bounds b, ModelRenderer part) {
        addPart(b, part, new java.util.ArrayList<>());
    }

    /** Boxes of a part and of its (shown) children; {@code chain} = the parents, nearest first. */
    private static void addPart(Bounds b, ModelRenderer part, java.util.List<ModelRenderer> chain) {
        if (part == null || part.isHidden || !part.showModel) return;
        if (part.cubeList != null) for (ModelBox box : part.cubeList) {
            for (int c = 0; c < 8; c++) {
                float x = (c & 1) == 0 ? box.posX1 : box.posX2;
                float y = (c & 2) == 0 ? box.posY1 : box.posY2;
                float z = (c & 4) == 0 ? box.posZ1 : box.posZ2;
                float[] v = transform(part, x, y, z);
                for (ModelRenderer parent : chain) v = transform(parent, v[0], v[1], v[2]);
                b.add(v[0], v[1], v[2]);
            }
        }
        if (part.childModels != null) {
            chain.add(0, part);
            for (ModelRenderer child : part.childModels) addPart(b, child, chain);
            chain.remove(0);
        }
    }

    /** A point of a part's box into the coordinates the part is rendered in (like ModelRenderer.render). */
    public static float[] transform(ModelRenderer part, float x, float y, float z) {
        // X rotation first, then Y, then Z (glRotate order Z, Y, X)
        float c = MathHelper.cos(part.rotateAngleX), s = MathHelper.sin(part.rotateAngleX);
        float y1 = y * c - z * s, z1 = y * s + z * c;
        y = y1; z = z1;
        c = MathHelper.cos(part.rotateAngleY); s = MathHelper.sin(part.rotateAngleY);
        float x1 = x * c + z * s;
        z1 = -x * s + z * c;
        x = x1; z = z1;
        c = MathHelper.cos(part.rotateAngleZ); s = MathHelper.sin(part.rotateAngleZ);
        x1 = x * c - y * s;
        y1 = x * s + y * c;
        x = x1; y = y1;
        return new float[]{x + part.rotationPointX + part.offsetX * 16, y + part.rotationPointY + part.offsetY * 16,
                z + part.rotationPointZ + part.offsetZ * 16};
    }

    private void layout(Entity entity, IMinionBody body) {
        names = body.getBodyPartsNames();
        Placed head = group(names[0], BodyPartLocation.Head, entity);
        Placed torso = group(names[1], BodyPartLocation.Torso, entity);
        // names[2] is the left arm, names[3] the right one; -X is the right side of the creature
        Placed armLeft = group(names[2], BodyPartLocation.ArmLeft, entity);
        Placed armRight = group(names[3], BodyPartLocation.ArmRight, entity);
        Placed legs = group(names[4], BodyPartLocation.Legs, entity);

        // legs: on the ground, centred
        float hipY = 24, hipZ = 0, legDepth = 0;
        if (legs != null) {
            Bounds b = legs.bounds;
            anchor(legs, b.cx(), b.minY, b.cz(), 0, 24 - b.h() * legs.scale, 0);
            hipY = legs.ty;
            legDepth = b.d() * legs.scale;
            // legs whose top is not the hip (spread spider-like legs, knees above the body): their joint
            float[] hip = legs.mob.hip(legs.parts);
            if (hip != null) {
                hipY = legs.ty + (hip[1] - legs.ay) * legs.scale;
                hipZ = legs.tz + (hip[2] - legs.az) * legs.scale;
            }
        }
        // torso on the legs
        tMinX = -4; tMaxX = 4;
        float tMinY = hipY - 12, tMaxY = hipY, tMinZ = -2, tMaxZ = 2;
        lyingTorso = false;
        if (torso != null) {
            Bounds b = torso.bounds;
            float s = torso.scale;
            lyingTorso = b.d() > b.h() * 1.2F;
            // a lying body has its hind end over the legs, so arms (front legs) and head get the front
            float az = lyingTorso && legs != null ? b.maxZ - Math.min(b.d() / 2, legDepth / s / 2 + 1) : b.cz();
            anchor(torso, b.cx(), b.maxY, az, 0, hipY + Math.min(1, b.h() * s * 0.08F), hipZ);
            tMinX = torso.tx + (b.minX - torso.ax) * s;
            tMaxX = torso.tx + (b.maxX - torso.ax) * s;
            tMinY = torso.ty + (b.minY - torso.ay) * s;
            tMaxY = torso.ty + (b.maxY - torso.ay) * s;
            tMinZ = torso.tz + (b.minZ - torso.az) * s;
            tMaxZ = torso.tz + (b.maxZ - torso.az) * s;
        }
        float tcz = (tMinZ + tMaxZ) / 2, tcx = (tMinX + tMaxX) / 2;
        if (lyingTorso) {
            // front legs under the front corners of the body
            if (armRight != null) {
                Bounds b = armRight.bounds;
                anchor(armRight, b.cx(), b.minY, b.cz(), tMinX + b.w() * armRight.scale / 2, tMaxY - 1, tMinZ + b.d() * armRight.scale / 2 + 1);
            }
            if (armLeft != null) {
                Bounds b = armLeft.bounds;
                anchor(armLeft, b.cx(), b.minY, b.cz(), tMaxX - b.w() * armLeft.scale / 2, tMaxY - 1, tMinZ + b.d() * armLeft.scale / 2 + 1);
            }
            if (head != null) {
                Bounds b = head.bounds;
                anchor(head, b.cx(), b.cy(), b.maxZ, tcx, tMinY, tMinZ + 2);
            }
        } else {
            // a torso that knows its joints (mutants): arm joints and neck go exactly there
            if (torso != null) {
                com.electrifiedded.necromancy.api.MinionAnim.restPose = true;
                torso.mob.setRotationAngles(0, 0, 0, 0, 0, 0.0625F, entity, torso.parts, BodyPartLocation.Torso);
                com.electrifiedded.necromancy.api.MinionAnim.restPose = false;
                placeSockets(torso, armLeft, armRight, head, false);
            }
            // arms hang from the shoulders
            if (armRight != null && !armRight.socketed) {
                Bounds b = armRight.bounds;
                anchor(armRight, b.maxX, b.minY, b.cz(), tMinX, tMinY, tcz);
            }
            if (armLeft != null && !armLeft.socketed) {
                Bounds b = armLeft.bounds;
                anchor(armLeft, b.minX, b.minY, b.cz(), tMaxX, tMinY, tcz);
            }
            if (head != null && !head.socketed) {
                Bounds b = head.bounds;
                anchor(head, b.cx(), b.maxY, b.cz(), tcx, tMinY, tcz);
            }
        }
        nativeLayout(head, torso, armLeft, armRight, legs);
        placed[BodyPartLocation.Head.ordinal()] = head;
        placed[BodyPartLocation.Torso.ordinal()] = torso;
        placed[BodyPartLocation.ArmLeft.ordinal()] = armLeft;
        placed[BodyPartLocation.ArmRight.ordinal()] = armRight;
        placed[BodyPartLocation.Legs.ordinal()] = legs;
    }

    /**
     * Arms and head on the joints the torso reports ({@link NecroEntityBase#socket}), from the torso's current
     * pose. {@code again}: only groups the layout already put on a socket are moved.
     */
    private void placeSockets(Placed torso, Placed armLeft, Placed armRight, Placed head, boolean again) {
        float[] sr = torso.mob.socket(BodyPartLocation.ArmRight, torso.parts);
        float[] sl = torso.mob.socket(BodyPartLocation.ArmLeft, torso.parts);
        float[] sh = torso.mob.socket(BodyPartLocation.Head, torso.parts);
        if (armRight != null && sr != null && (!again || armRight.socketed)) { jointAt(armRight, torso, sr, tMinX, tMaxX); armRight.socketed = true; }
        if (armLeft != null && sl != null && (!again || armLeft.socketed)) { jointAt(armLeft, torso, sl, tMinX, tMaxX); armLeft.socketed = true; }
        if (head != null && sh != null && (!again || head.socketed)) {
            Bounds b = head.bounds;
            float[] t = toModel(torso, sh);
            // a foreign head is not sunk into a hunched chest like the mutant's own: keep most of it out
            float ty = head.mob == torso.mob ? t[1] : t[1] - torso.mob.foreignHeadLift() * torso.scale;
            anchor(head, b.cx(), b.maxY, b.cz(), t[0], ty, t[2]);
            head.socketed = true;
        }
    }

    /** One mutant sewn back together (arms may be missing): use the real mutant's joints. */
    private void nativeLayout(Placed head, Placed torso, Placed armLeft, Placed armRight, Placed legs) {
        if (head == null || torso == null || legs == null) return;
        if (!(torso.mob instanceof com.electrifiedded.necromancy.compat.mutants.NecroEntityMutant)) return;
        if (head.mob != torso.mob || legs.mob != torso.mob) return;
        if ((armLeft != null && armLeft.mob != torso.mob) || (armRight != null && armRight.mob != torso.mob)) return;
        com.electrifiedded.necromancy.compat.mutants.NecroEntityMutant m = (com.electrifiedded.necromancy.compat.mutants.NecroEntityMutant) torso.mob;
        lyingTorso = false;
        for (Placed p : new Placed[]{head, torso, armLeft, armRight, legs}) {
            if (p == null) continue;
            p.nativeMob = m;
            p.nativeTorso = torso.parts[0];
            p.scale = m.nativeScale();
        }
    }

    /** A torso socket (torso's own pixels) in model coordinates. */
    private static float[] toModel(Placed torso, float[] s) {
        return new float[]{torso.tx + (s[0] - torso.ax) * torso.scale, torso.ty + (s[1] - torso.ay) * torso.scale,
                torso.tz + (s[2] - torso.az) * torso.scale};
    }

    /** An arm by its shoulder joint (rotation point of its root part) on a torso socket. */
    private static void jointAt(Placed arm, Placed torso, float[] socket, float tMinX, float tMaxX) {
        float[] t = toModel(torso, socket);
        if (arm.mob == torso.mob) {
            // the mutant's own arm: its shoulder joint goes right onto the socket
            BodyPart root = arm.parts[0];
            anchor(arm, root.rotationPointX, root.rotationPointY, root.rotationPointZ, t[0], t[1], t[2]);
            return;
        }
        // a foreign arm: top inner edge against the side of the torso, at the shoulder's height and depth
        Bounds b = arm.bounds;
        boolean right = arm.location == BodyPartLocation.ArmRight;
        anchor(arm, right ? b.maxX : b.minX, b.minY, b.cz(), right ? Math.min(t[0], tMinX) : Math.max(t[0], tMaxX), t[1], t[2]);
    }

    private static void anchor(Placed p, float ax, float ay, float az, float tx, float ty, float tz) {
        p.ax = ax; p.ay = ay; p.az = az;
        p.tx = tx; p.ty = ty; p.tz = tz;
    }

    // --- held items -----------------------------------------------------------------------------------

    /** The arm group on that side (null when the creature has no arm there), valid after a render. */
    public Placed arm(EnumHandSide side) {
        return placed[(side == EnumHandSide.RIGHT ? BodyPartLocation.ArmRight : BodyPartLocation.ArmLeft).ordinal()];
    }

    public Placed head() {
        return placed[BodyPartLocation.Head.ordinal()];
    }

    /** Whether the arms are front legs of a lying body (nothing is held in those). */
    public boolean armsAreLegs() {
        return lyingTorso;
    }

    // --- animation ------------------------------------------------------------------------------------

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        for (Placed p : placed) {
            if (p != null) p.mob.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity, p.parts, p.location);
        }
        Placed left = placed[BodyPartLocation.ArmLeft.ordinal()], right = placed[BodyPartLocation.ArmRight.ordinal()];
        // mutant arms play their own attack animations
        if (left != null && left.mob.animatesAttacks()) left = null;
        if (right != null && right.mob.animatesAttacks()) right = null;
        int action = com.electrifiedded.necromancy.api.MinionAnim.id(entity);
        if (action == com.electrifiedded.necromancy.api.MinionAnim.MELEE || action == com.electrifiedded.necromancy.api.MinionAnim.BLINK) {
            // iron golem blow of both arms (its timer counts down from 10, with the frame's partial tick)
            float t = com.electrifiedded.necromancy.api.MinionAnim.tick(entity);
            if (t < 10 && !lyingTorso) {
                float angle = -2.0F + 1.5F * calc(10 - t, 10.0F);
                // eased in and out of the walking pose instead of snapping
                float w = Math.max(0, Math.min(1, Math.min(t / 1.5F, (10 - t) / 2.5F)));
                if (left != null) for (BodyPart p : left.parts) p.rotateAngleX += (angle - p.rotateAngleX) * w;
                if (right != null) for (BodyPart p : right.parts) p.rotateAngleX += (angle - p.rotateAngleX) * w;
                return;
            }
        }
        if (lyingTorso || !(entity instanceof EntityLivingBase)) return;
        EntityLivingBase living = (EntityLivingBase) entity;
        // holding something: that arm a bit forward, like a player
        if (right != null && !living.getHeldItemMainhand().isEmpty()) for (BodyPart p : right.parts) p.rotateAngleX = p.rotateAngleX * 0.5F - 0.31F;
        if (left != null && !living.getHeldItemOffhand().isEmpty()) for (BodyPart p : left.parts) p.rotateAngleX = p.rotateAngleX * 0.5F - 0.31F;
        // swinging a tool (workers dig, chop, harvest)
        if (swingProgress > 0 && action == com.electrifiedded.necromancy.api.MinionAnim.NONE) {
            Placed arm = living.swingingHand == net.minecraft.util.EnumHand.OFF_HAND ? left : right;
            if (arm == null) arm = right != null ? right : left;
            if (arm != null) {
                float f = 1.0F - swingProgress;
                f = 1.0F - f * f * f * f;
                float lift = MathHelper.sin(f * (float) Math.PI) * 1.2F + MathHelper.sin(swingProgress * (float) Math.PI) * 0.4F;
                for (BodyPart p : arm.parts) {
                    p.rotateAngleX -= lift;
                    p.rotateAngleZ = MathHelper.sin(swingProgress * (float) Math.PI) * -0.3F;
                }
            }
        }
    }

    private float calc(float a, float b) {
        return (Math.abs(a % b - b * 0.5F) - b * 0.25F) / (b * 0.25F);
    }
}
