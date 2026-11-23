package com.electrifiedded.necromancy.compat.mutants;

import com.electrifiedded.necromancy.api.BodyPart;
import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.IMinionBody;
import com.electrifiedded.necromancy.api.MinionAnim;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Mutant Skeleton: arms carry a crossbow (drawn only while aiming, see {@link MutantPowers}), rib cage turns
 * arrows, legs are quick and springy, skull sees far.
 */
public class NecroEntityMutantSkeleton extends NecroEntityMutant {

    static final String CROSSBOW = "MutantSkeletonCrossbow";

    public NecroEntityMutantSkeleton() {
        super(MutantCompat.SKELETON, "textures/entity/mutant_skeleton.png", 128, 128);
    }

    @Override
    public void buildRecipes() {
        ItemStack skull = MutantCompat.item("mutant_skeleton_skull");
        ItemStack ribs = MutantCompat.item("mutant_skeleton_rib_cage");
        ItemStack arms = MutantCompat.item("mutant_skeleton_arms");
        ItemStack limb = MutantCompat.item("mutant_skeleton_limb");
        ItemStack pelvis = MutantCompat.item("mutant_skeleton_pelvis");
        initDefaultRecipes(skull, ribs, arms, limb);
        legRecipe = new Object[]{"LBBL", "LMML", "LEPE", "LBBL", 'L', new ItemStack(organs, 1, 4), 'E', limb,
                'P', pelvis.isEmpty() ? limb : pelvis, 'M', new ItemStack(organs, 1, 2), 'B', Items.BONE};
    }

    @Override
    protected float drawScale() {
        return 0.75F;
    }

    // Geometry, texture offsets and rest pose of Mutant Creatures' MutantSkeletonModel: curved spine of
    // three vertebrae with three-piece ribs, shoulder blades, jointed arms and legs, jaw, wrist crossbow.

    private static final String SPINE = "MutantSkeletonSpine";

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initHead(ModelBase model) {
        BodyPart head = joint(model, 0, 0, 0, 0, 0).box(-4, -8, -4, 8, 8, 8, 0.4F);
        head.child(72, 0, 0, -0.2F, 3.5F).box(-4, -3, -8, 8, 3, 8, 0.7F).pose(0.09817477F, 0, 0);
        return new BodyPart[]{head};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initTorso(ModelBase model) {
        BodyPart pelvis = joint(model, 0, 16, 0, 0, 0).box(-4, -6, -3, 8, 6, 6, 0).pose(-PI / 10, 0, 0);
        BodyPart waist = pelvis.child(32, 0, 0, -5, 0).box(-2.5F, -8, -2, 5, 8, 4, 0).pose(PI / 14, 0, 0);
        BodyPart parent = waist;
        for (int i = 0; i < 3; i++) {
            BodyPart mid = parent.child(50, 0, 0, i == 0 ? -7 : -5, 0).box(-2.5F, -4, -2, 5, 4, 4, 0.5F).pose(PI / 18, 0, 0);
            mid.name = SPINE;
            float k = i == 1 ? 0.98F : 1;
            // Spine: three rib pieces bent around to the front on each side
            BodyPart r0 = mid.child(32, 12, -3, -1, 1.75F).box(-6, -2, -2, 6, 2, 2, 0.25F).pose(0, -PI / 4.5F * k, 0);
            BodyPart r1 = r0.child(32, 12, -6.5F, 0, 0).mirrored(true).box(-6, -2, -2, 6, 2, 2, 0.2F).pose(0, -PI / 3 * k, 0);
            r1.child(32, 12, -6.4F, 0, 0).box(-6, -2, -2, 6, 2, 2, 0.15F).pose(0, -PI / 3.5F * k, 0);
            BodyPart l0 = mid.child(32, 12, 3, -1, 1.75F).mirrored(true).box(0, -2, -2, 6, 2, 2, 0.25F).pose(0, PI / 4.5F * k, 0);
            BodyPart l1 = l0.child(32, 12, 6.5F, 0, 0).box(0, -2, -2, 6, 2, 2, 0.2F).pose(0, PI / 3 * k, 0);
            l1.child(32, 12, 6.4F, 0, 0).mirrored(true).box(0, -2, -2, 6, 2, 2, 0.15F).pose(0, PI / 3.5F * k, 0);
            parent = mid;
        }
        parent.child(64, 0, 0, -4, 0).box(-1.5F, -4, -1.5F, 3, 4, 3, 0).pose(-0.1308997F, 0, 0);
        parent.child(28, 16, -7, -3, -1).box(-4, -3, -3, 8, 3, 6, 0).pose(-PI / 4, 0, 0);
        parent.child(28, 16, 7, -3, -1).mirrored(true).box(-4, -3, -3, 8, 3, 6, 0).pose(-PI / 4, 0, 0);
        return new BodyPart[]{pelvis};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initArmLeft(ModelBase model) {
        return arm(model, true);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initArmRight(ModelBase model) {
        return arm(model, false);
    }

    /**
     * Arm and forearm (the joint renderers of the original do not mirror the boxes), with the crossbow
     * strapped on the forearm, hidden unless aiming. The shoulder blade's -45 degrees is folded into the arm.
     */
    @SideOnly(Side.CLIENT)
    private BodyPart[] arm(ModelBase model, boolean left) {
        // shoulder blade tilt -> JointModelRenderer (animated) -> its model (rest angles, box) -> forearm joint -> model
        BodyPart arm = joint(model, 0, 0, 0, 0, 0).pose(-PI / 4, 0, 0);
        BodyPart jnt = arm.child(0, 0, 0, 0, 0);
        BodyPart upper = jnt.child(0, 28, 0, 0, 0).box(-2, 0, -2, 4, 12, 4, 0).pose(PI / 6, 0, left ? -PI / 10 : PI / 10);
        BodyPart foreJnt = upper.child(0, 0, 0, 11, 0);
        BodyPart fore = foreJnt.child(16, 28, 0, 0, 0).box(-2, 0, -2, 4, 14, 4, -0.01F).pose(-PI / 6, 0, 0);
        arm.tip = jnt;
        jnt.tip = upper;
        upper.tip = foreJnt;
        foreJnt.tip = fore;
        // CrossbowModel
        BodyPart bow = fore.child(0, 64, 0, 8, 0).box(-2, -3, -2, 4, 6, 4, 0.3F);
        bow.name = CROSSBOW;
        bow.showModel = false;
        BodyPart middle = bow.child(16, 64, -3.5F, 0, 0).box(-2, -2, -3, 4, 4, 6, 0);
        BodyPart m1 = middle.child(36, 64, 0, 0.6F, -4).box(-1.5F, -1.5F, -3, 3, 3, 6, 0).pose(PI / 8, 0, 0);
        BodyPart m2 = middle.child(36, 64, 0, 0.6F, 4).box(-1.5F, -1.5F, -3, 3, 3, 6, 0).pose(-PI / 8, 0, 0);
        BodyPart s1 = m1.child(0, 74, 0, 0, -2).box(-1, -1, -8, 2, 2, 8, 0).pose(-PI / 5, 0, 0);
        BodyPart s2 = m2.child(0, 74, 0, 0, 2).box(-1, -1, 0, 2, 2, 8, 0).pose(PI / 5, 0, 0);
        BodyPart s3 = s1.child(20, 74, 0, 0, -5).box(-0.5F, -0.5F, -8, 1, 1, 8, 0).pose(-PI / 4, 0, 0);
        BodyPart s4 = s2.child(20, 74, 0, 0, 5).box(-0.5F, -0.5F, 0, 1, 1, 8, 0).pose(PI / 4, 0, 0);
        // CrossbowModel.rotateRope: the string stays straight between the limb tips
        s3.child(0, 84, 0, 0, -6).box(-0.5F, -0.5F, 0, 1, 1, 15, -0.4F).pose(-(PI / 8 - PI / 5 - PI / 4), 0, 0);
        s4.child(0, 84, 0, 0, 6).box(-0.5F, -0.5F, -15, 1, 1, 15, -0.4F).pose(-(-PI / 8 + PI / 5 + PI / 4), 0, 0);
        return new BodyPart[]{arm};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initLegs(ModelBase model) {
        BodyPart[] out = new BodyPart[2];
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            BodyPart leg = joint(model, 0, 28, -2.5F * side, 0, 0).box(-2, 0, -2, 4, 12, 4, 0).pose(-PI / 12, 0, PI / 16 * side);
            leg.child(32, 28, 0, 12, 0).box(-2, 0, -2, 4, 12, 4, 0).pose(PI / 10, 0, -0.1308997F * side);
            out[i] = leg;
        }
        return out;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setRotationAngles(float limbSwing, float amount, float age, float yaw, float pitch, float scale, Entity entity, BodyPart[] parts, BodyPartLocation location) {
        rest(parts);
        // MutantSkeletonModel.animate
        float walk1 = MathHelper.sin(limbSwing * 0.5F);
        float walk2 = MathHelper.sin(limbSwing * 0.5F - 1.1F);
        float breathe = MathHelper.sin(age * 0.1F);
        int id = action(entity);
        // the crossbow volley and the swing stop the walking sway of the arms
        float still = id == MinionAnim.VOLLEY || id == MinionAnim.MELEE ? 1 - clamp01(elapsed(entity) / 4) : 1;
        if (location == BodyPartLocation.Legs) {
            parts[0].rotateAngleX += (0.2F + walk1) * amount;
            parts[1].rotateAngleX -= (-0.2F + walk1) * amount;
            parts[0].childModels.get(0).rotateAngleX += (0.6F + walk2) * 0.6F * amount;
            parts[1].childModels.get(0).rotateAngleX -= (-0.6F + walk2) * 0.6F * amount;
        } else if (location == BodyPartLocation.ArmLeft || location == BodyPartLocation.ArmRight) {
            boolean right = location == BodyPartLocation.ArmRight;
            IMinionBody body = entity instanceof IMinionBody ? (IMinionBody) entity : null;
            boolean aiming = body != null && (body.getMutantFlags() & MutantPowers.FLAG_AIMING) != 0;
            BodyPart jnt = parts[0].tip, fore = jnt.tip.tip.tip;
            jnt.rotateAngleX += (right ? -walk1 : walk1) * 0.9F * amount * still;
            jnt.rotateAngleZ += (right ? breathe : -breathe) * 0.025F;
            fore.childModels.get(0).showModel = aiming && leadArm(entity, right);
        } else if (location == BodyPartLocation.Head) {
            parts[0].rotateAngleX += pitch * PI / 180F - breathe * 0.02F;
            parts[0].rotateAngleY += yaw * PI / 180F;
            parts[0].childModels.get(0).rotateAngleX += breathe * 0.04F + 0.04F;
        } else if (location == BodyPartLocation.Torso) {
            // Spine.animate: the ribs breathe
            BodyPart mid = spineChild(parts[0].childModels.get(0));
            while (mid != null) {
                mid.childModels.get(0).childModels.get(0).rotateAngleY += breathe * 0.02F;
                mid.childModels.get(1).childModels.get(0).rotateAngleY -= breathe * 0.02F;
                mid = spineChild(mid);
            }
        }
        animate(entity, parts, location, pitch * PI / 180F);
    }

    /**
     * The arm that strikes and carries the crossbow: the right one (arm1 of the mutant), or the left one when
     * the right arm is something else.
     */
    private boolean leadArm(Entity entity, boolean right) {
        return right || !mine(entity, BodyPartLocation.ArmRight);
    }

    // --- attacks (MutantSkeletonModel.animateMelee / animateMultiShoot) ----------------------------------

    /** Offsets of one frame for the lead arm (1) and the other arm (2), as on the mutant's right side. */
    private static final class Pose {
        float spineX0, spineX, spineY, headX, headY;
        float a1X, a1Y, a1Z, m1X, f1X, a2X, a2Y, a2Z, m2X, m2Z, f2X;
    }

    @SideOnly(Side.CLIENT)
    private void animate(Entity entity, BodyPart[] parts, BodyPartLocation location, float pitch) {
        int id = action(entity);
        if (id != MinionAnim.MELEE && id != MinionAnim.VOLLEY) return;
        float e = elapsed(entity);
        int len = MinionAnim.length(id);
        Pose p = id == MinionAnim.MELEE ? melee(e) : volley(e * 28F / len, pitch);
        float w = ease(e, len, 0, id == MinionAnim.MELEE ? 0 : 2);
        // a lead arm on the left side does everything mirrored
        boolean mirror = !mine(entity, BodyPartLocation.ArmRight);
        float m = mirror ? -1 : 1;
        float[] before = snap(parts);
        boolean ownTorso = mine(entity, BodyPartLocation.Torso);
        switch (location) {
            case Torso: {
                BodyPart mid = spineChild(parts[0].childModels.get(0));
                boolean first = true;
                while (mid != null) {
                    mid.rotateAngleX += p.spineX + (first ? p.spineX0 : 0);
                    mid.rotateAngleY += p.spineY * m;
                    first = false;
                    mid = spineChild(mid);
                }
                break;
            }
            case Head:
                parts[0].rotateAngleX += p.headX;
                parts[0].rotateAngleY += p.headY * m;
                break;
            case ArmRight:
            case ArmLeft: {
                boolean right = location == BodyPartLocation.ArmRight;
                boolean lead = leadArm(entity, right);
                // the lead arm swings mirrored when it is the left one; the other arm is always the left one
                float sideY = lead ? m : 1, sideZ = sideY;
                BodyPart jnt = parts[0].tip, upper = jnt.tip, foreJnt = upper.tip;
                // without the mutant's spine under it the arm aims and turns itself
                float fold = ownTorso ? 0 : 3 * p.spineX;
                if (lead) {
                    jnt.rotateAngleX += p.a1X + fold;
                    jnt.rotateAngleY += p.a1Y * sideY;
                    jnt.rotateAngleZ += p.a1Z * sideZ;
                    upper.rotateAngleX += p.m1X;
                    foreJnt.rotateAngleX += p.f1X;
                } else {
                    jnt.rotateAngleX += p.a2X + fold;
                    jnt.rotateAngleY += p.a2Y * sideY;
                    jnt.rotateAngleZ += p.a2Z * sideZ;
                    upper.rotateAngleX += p.m2X;
                    upper.rotateAngleZ += p.m2Z * sideZ;
                    foreJnt.rotateAngleX += p.f2X;
                }
                break;
            }
            default:
        }
        fade(parts, before, w);
    }

    /** animateMelee: the spine winds up and the lead arm sweeps across in a wide backhand. */
    private static Pose melee(float t) {
        Pose p = new Pose();
        if (t < 3) {
            float f = sinQ(t / 3);
            p.spineY = f * PI / 16;
            p.a1Y = f * PI / 10;
            p.a1Z = f * PI / 4;
            p.a2Z = -f * PI / 16;
        } else if (t < 5) {
            float f = cosQ((t - 3) / 2);
            p.spineY = f * 0.5890486F - PI / 8;
            p.a1Y = f * 2.7307692F - 2.41661F;
            p.a1Z = f * (PI * 3 / 8) - PI / 8;
            p.a2Z = -PI / 16;
        } else if (t < 8) {
            p.spineY = -PI / 8;
            p.a1Y = -2.41661F;
            p.a1Z = -PI / 8;
            p.a2Z = -PI / 16;
        } else if (t < 14) {
            float f = cosQ((t - 8) / 6);
            p.spineY = -f * PI / 8;
            p.a1Y = -f * PI / 1.3F;
            p.a1Z = -f * PI / 8;
            p.a2Z = -f * PI / 16;
        }
        return p;
    }

    /** animateMultiShoot without the crouch of the legs: hunch, spread, draw the crossbow, aim, release. */
    private static Pose volley(float t, float pitch) {
        Pose p = new Pose();
        if (t < 12) {
            float f, f1 = 0;
            if (t < 10) f = sinQ(t / 10);
            else { f = cosQ((t - 10) / 2); f1 = sinQ((t - 10) / 2); }
            p.spineX0 = f * PI / 6;
            p.headX = -f * PI / 4;
            p.a1X = f * PI / 6;
            p.a1Z = f * PI / 16 - f1 * PI / 14;
            p.a2X = f * PI / 6;
            p.a2Z = -f * PI / 16 + f1 * PI / 14;
        } else if (t < 14) {
            p.a1Z = -PI / 14;
            p.a2Z = PI / 14;
        } else if (t < 17) {
            float k = (t - 14) / 3, f = sinQ(k), f1 = cosQ(k);
            p.a1Z = -f1 * PI / 14 + f * PI / 16;
            p.m1X = -f * PI / 4;
            p.a1Y = -f * PI / 2;
            p.f1X = f * PI / 7;
            p.a2Z = f1 * PI / 14 - f * PI / 16;
            p.m2X = -f * PI / 4;
            p.a2Y = f * PI / 2;
            p.m2Z = -f * PI / 8;
            p.f2X = -f * PI / 6;
        } else if (t < 20) {
            float k = (t - 17) / 3, f = cosQ(k), f1 = sinQ(k);
            p.headY = f1 * PI / 4;
            p.spineY = -f1 * PI / 12;
            p.spineX = f1 * pitch / 3;
            p.m1X = f * (PI / 12) - PI / 3;
            p.a1Y = f * (-PI * 3 / 10) - PI / 5;
            p.a1Z = f * -0.850848F + PI / 3;
            p.f1X = PI / 7;
            p.m2X = f * 1.8325956F - PI * 5 / 6;
            p.a2Y = f * (PI * 3 / 10) + PI / 5;
            p.a2Z = f * 0.850848F - PI / 3;
            p.m2Z = -f * PI / 8;
            p.f2X = f * 0.10471976F - PI / 5;
        } else if (t < 24) {
            p.headY = PI / 4;
            p.spineY = -PI / 12;
            p.spineX = pitch / 3;
            p.m1X = -PI / 3;
            p.a1Y = -PI / 5;
            p.a1Z = 1;
            p.f1X = PI / 7;
            p.m2X = -PI * 5 / 6;
            p.a2Y = PI / 5;
            p.a2Z = -PI / 3;
            p.f2X = -PI / 5;
        } else {
            float f = cosQ(clamp01((t - 24) / 4));
            p.headY = f * PI / 4;
            p.spineY = -f * PI / 12;
            p.spineX = f * pitch / 3;
            p.m1X = -f * PI / 3;
            p.a1Y = -f * PI / 5;
            p.a1Z = f * PI / 3;
            p.f1X = f * PI / 7;
            p.m2X = -f * PI / 1.2F;
            p.a2Y = f * PI / 5;
            p.a2Z = -f * PI / 3;
            p.f2X = -f * PI / 5;
        }
        return p;
    }

    @SideOnly(Side.CLIENT)
    private static BodyPart spineChild(net.minecraft.client.model.ModelRenderer part) {
        if (part.childModels != null) for (net.minecraft.client.model.ModelRenderer c : part.childModels)
            if (c instanceof BodyPart && SPINE.equals(((BodyPart) c).name)) return (BodyPart) c;
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void nativeTransform(BodyPartLocation location, BodyPart torso) {
        t(0, 3, 0); // skeleBase
        if (location == BodyPartLocation.Torso) return;
        if (location == BodyPartLocation.Legs) {
            // legs hang on the pelvis but cancel its lean
            rx(-PI / 10); t(0, -2.5F, 0); rx(PI / 10);
            return;
        }
        post(torso);
        net.minecraft.client.model.ModelRenderer waist = kid(torso, 0, -5, 0);
        post(waist);
        net.minecraft.client.model.ModelRenderer s0 = kid(waist, 0, -7, 0);
        post(s0);
        net.minecraft.client.model.ModelRenderer s1 = kid(s0, 0, -5, 0);
        post(s1);
        net.minecraft.client.model.ModelRenderer s2 = kid(s1, 0, -5, 0);
        post(s2);
        switch (location) {
            case Head: post(kid(s2, 0, -4, 0)); t(0, -4, -1); rx(-0.1308997F); break;
            // shoulder (rotated -PI/4) then the arm joint; our arm pose already contains the shoulder angle
            case ArmLeft: t(7, -3, -1); rx(-PI / 4); t(1, -1, 0); rx(PI / 4); break;
            case ArmRight: t(-7, -3, -1); rx(-PI / 4); t(-1, -1, 0); rx(PI / 4); break;
            default:
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float[] socket(BodyPartLocation which, BodyPart[] torso) {
        net.minecraft.client.model.ModelRenderer waist = kid(torso[0], 0, -5, 0), s0 = kid(waist, 0, -7, 0),
                s1 = kid(s0, 0, -5, 0), s2 = kid(s1, 0, -5, 0);
        if (s2 == null) return null;
        // shoulder blade (7,-3,-1) turned -45 degrees, arm joint (1,-1,0) on it
        float c = MathHelper.cos(-PI / 4), s = MathHelper.sin(-PI / 4);
        float sy = -3 - c, sz = -1 - s;
        switch (which) {
            case Head: return through(0, -4, -1, torso[0], waist, s0, s1, s2, kid(s2, 0, -4, 0));
            case ArmLeft: return through(8, sy, sz, torso[0], waist, s0, s1, s2);
            case ArmRight: return through(-8, sy, sz, torso[0], waist, s0, s1, s2);
            default: return null;
        }
    }

    @Override
    public void setAttributes(EntityLiving minion, BodyPartLocation location) {
        switch (location) {
            case Head: addAttributeMods(minion, "Head", 2D, 2D, 0D, 0D, 1D); break;
            case Torso: addAttributeMods(minion, "Torso", 6D, 0D, 1D, 0D, 0.5D); break;
            case ArmLeft: addAttributeMods(minion, "ArmL", 1D, 0D, 0D, 0D, 2D); break;
            case ArmRight: addAttributeMods(minion, "ArmR", 1D, 0D, 0D, 0D, 2D); break;
            case Legs: addAttributeMods(minion, "Legs", 3D, 0D, 1D, 1.8D, 0D); break;
            default:
        }
    }
}
