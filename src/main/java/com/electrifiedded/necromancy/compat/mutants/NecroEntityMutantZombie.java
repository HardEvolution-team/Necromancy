package com.electrifiedded.necromancy.compat.mutants;

import com.electrifiedded.necromancy.api.BodyPart;
import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.MinionAnim;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Mutant Zombie: a wall of flesh. Torso = health, arms = ground slam, legs = leap and crash, head = roar. */
public class NecroEntityMutantZombie extends NecroEntityMutant {

    public NecroEntityMutantZombie() {
        super(MutantCompat.ZOMBIE, "textures/entity/mutant_zombie.png", 128, 128);
    }

    @Override
    public void buildRecipes() {
        ItemStack flesh = MutantCompat.tissue(MutantCompat.TISSUE_ZOMBIE);
        initDefaultRecipes(new ItemStack(Items.SKULL, 1, 2), flesh, flesh, flesh);
        // the head: a zombie skull wrapped in mutant flesh
        headRecipe = new Object[]{"SFFS", "FKBF", "SEES", 'S', new ItemStack(organs, 1, 4), 'F', flesh,
                'K', new ItemStack(Items.SKULL, 1, 2), 'B', new ItemStack(organs, 1, 0), 'E', Items.SPIDER_EYE};
    }

    @Override
    protected float drawScale() {
        return 0.6F;
    }

    // Geometry, texture offsets and rest pose of Mutant Creatures' MutantZombieModel. The rest angles of a
    // part are its own angle in that model; the head is levelled (there the hunch of the chest tilts it).

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initHead(ModelBase model) {
        return new BodyPart[]{box(model, 0, 0, -4, -8, -4, 8, 8, 8, 0)};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initTorso(ModelBase model) {
        BodyPart waist = joint(model, 0, 44, 0, 0, 2).box(-7, -16, -6, 14, 16, 12, 0).pose(PI / 16, 0, 0);
        waist.child(0, 16, 0, -12, 0).box(-12, -12, -8, 24, 12, 16, 0).pose(PI / 6, 0, 0);
        return new BodyPart[]{waist};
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

    /** Upper arm with the forearm bent forward at the elbow; the left one (+X) is the mirrored arm2. */
    @SideOnly(Side.CLIENT)
    private BodyPart[] arm(ModelBase model, boolean left) {
        BodyPart arm = joint(model, 104, 0, 0, 0, 0).mirrored(left).box(-3, 0, -3, 6, 16, 6, 0)
                .pose(-0.32724923F, 0, left ? -PI / 8 : PI / 8);
        BodyPart fore = arm.child(104, 22, 0, 14, 0).mirrored(left).box(-3, 0, -3, 6, 16, 6, 0.1F).pose(-PI / 3, 0, 0);
        arm.tip = fore;
        return new BodyPart[]{arm};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initLegs(ModelBase model) {
        BodyPart[] out = new BodyPart[2];
        for (int i = 0; i < 2; i++) {
            BodyPart leg = joint(model, 80, 0, i == 0 ? -5 : 5, 0, 0).mirrored(i == 1).box(-3, 0, -3, 6, 11, 6, 0).pose(-PI / 4, 0, 0);
            leg.child(80, 17, 0, 9.5F, 0).mirrored(i == 1).box(-3, 0, -3, 6, 8, 6, 0.1F).pose(PI / 4, 0, 0);
            out[i] = leg;
        }
        return out;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setRotationAngles(float f, float f1, float age, float yaw, float pitch, float scale, Entity entity, BodyPart[] parts, BodyPartLocation location) {
        rest(parts);
        // MutantZombieModel.animate
        float walkAnim1 = (MathHelper.sin((f - 0.7F) * 0.4F) + 0.7F) * f1;
        float walkAnim2 = -(MathHelper.sin((f + 0.7F) * 0.4F) - 0.7F) * f1;
        float walkAnim = MathHelper.sin(f * 0.4F) * f1;
        float breathe = MathHelper.sin(age * 0.1F);
        float faceYaw = yaw * PI / 180F, facePitch = pitch * PI / 180F;
        switch (location) {
            case Legs:
                parts[0].rotateAngleX += walkAnim1 * 0.9F;
                parts[1].rotateAngleX += walkAnim2 * 0.9F;
                break;
            case ArmRight:
                parts[0].rotateAngleZ -= breathe * 0.05F;
                parts[0].rotateAngleX -= walkAnim * 0.6F;
                break;
            case ArmLeft:
                parts[0].rotateAngleZ += breathe * 0.05F;
                parts[0].rotateAngleX += walkAnim * 0.6F;
                break;
            case Torso: {
                BodyPart chest = (BodyPart) parts[0].childModels.get(0);
                chest.rotateAngleX += breathe * 0.02F;
                chest.rotateAngleY -= walkAnim * 0.1F;
                break;
            }
            case Head:
                parts[0].rotateAngleX += facePitch;
                parts[0].rotateAngleY += faceYaw * 0.8F;
                parts[0].rotateAngleZ -= faceYaw * 0.2F;
                break;
            default:
        }
        animate(entity, parts, location);
    }

    // --- attacks (MutantZombieModel.animateMelee / animateRoar / animateThrow) ---------------------------

    /** Angle offsets of one animation frame; the waist and the chest bend by the same amount. */
    private static final class Pose {
        float bend, chestY, headX, headY, headZ, armX, armY, armZ, fore, legX, legY;
        /** arm roll is set instead of added (the melee swing starts from arms hanging straight) */
        boolean armZAbs;
    }

    @SideOnly(Side.CLIENT)
    private void animate(Entity entity, BodyPart[] parts, BodyPartLocation location) {
        int id = action(entity);
        if (id == MinionAnim.NONE) return;
        float e = elapsed(entity);
        int len = MinionAnim.length(id);
        float w;
        Pose[] side = new Pose[2]; // right (-X, arm1), left (+X, arm2)
        switch (id) {
            case MinionAnim.MELEE: // a plain blow: the slam from the top of the swing, quick
                for (int i = 0; i < 2; i++) side[i] = melee(6 + e * 18F / len, i == 0 ? 1 : -1);
                w = ease(e, len, 2, 0);
                break;
            case MinionAnim.SLAM: // the real slam: fists come down 10 ticks in, when the damage is done
            case MinionAnim.LAND: {
                float t = id == MinionAnim.SLAM ? e : 8 + e * 16F / len;
                for (int i = 0; i < 2; i++) side[i] = melee(t, i == 0 ? 1 : -1);
                w = 1;
                break;
            }
            case MinionAnim.ROAR: {
                // 120 ticks of the original squeezed into 50: rise, long roar, slump, recover
                float r = e < 15 ? e : e < 35 ? 15 + (e - 15) * 3 : 75 + (e - 35) * 3;
                for (int i = 0; i < 2; i++) side[i] = roar(r, i == 0 ? 1 : -1);
                w = 1;
                break;
            }
            case MinionAnim.LEAP: // the throw wind-up: arms back, then reaching forward through the jump
                for (int i = 0; i < 2; i++) side[i] = leap(Math.min(15, e * 2), i == 0 ? 1 : -1);
                w = ease(e, len, 0, 5);
                break;
            default:
                return;
        }
        float[] before = snap(parts);
        boolean own = nativeBody(entity);
        Pose p = side[0];
        switch (location) {
            case Torso: {
                BodyPart waist = parts[0], chest = (BodyPart) waist.childModels.get(0);
                waist.rotateAngleX += p.bend;
                chest.rotateAngleX += p.bend;
                chest.rotateAngleY += p.chestY;
                break;
            }
            case Head: {
                BodyPart h = parts[0];
                // on its own (not hanging in the chest) it follows the bend of a mutant zombie torso itself
                float fold = !own && mine(entity, BodyPartLocation.Torso) ? 2 * p.bend : 0;
                h.rotateAngleX += p.headX + fold;
                h.rotateAngleY += p.headY;
                h.rotateAngleZ += p.headZ;
                break;
            }
            case ArmRight:
            case ArmLeft: {
                Pose q = side[location == BodyPartLocation.ArmRight ? 0 : 1];
                BodyPart arm = parts[0];
                // without the mutant's own chest under it the arm makes the chest's bend itself
                float fold = own ? 0 : 2 * q.bend;
                arm.rotateAngleX += q.armX + fold;
                arm.rotateAngleY += q.armY;
                if (q.armZAbs) arm.rotateAngleZ = q.armZ;
                else arm.rotateAngleZ += q.armZ;
                arm.tip.rotateAngleX += q.fore;
                break;
            }
            case Legs:
                for (int i = 0; i < 2; i++) {
                    parts[i].rotateAngleX += p.legX;
                    parts[i].rotateAngleY += i == 0 ? p.legY : -p.legY;
                }
                break;
            default:
        }
        fade(parts, before, w);
    }

    /** animateMelee: arms up over the head, body and fists crash down, slow recovery. {@code s} = 1 right arm. */
    private static Pose melee(float t, float s) {
        Pose p = new Pose();
        p.armZAbs = true;
        if (t < 8) {
            float k = t / 8;
            float f = -sinQ(k), f1 = cosQ(k);
            p.bend = f * 0.2F;
            p.armX = f * 2.3F;
            p.armZ = s * f1 * PI / 8;
            p.fore = f * 0.8F;
        } else if (t < 12) {
            float k = (t - 8) / 4;
            float f = -cosQ(k), f1 = sinQ(k);
            p.bend = f * 0.9F + 0.7F;
            p.armX = f * 0.2F - 2.1F;
            p.armZ = s * f1 * 0.3F;
            p.fore = f + 0.2F;
        } else if (t < 16) {
            p.bend = 0.7F;
            p.armX = -2.1F;
            p.armZ = s * 0.3F;
            p.fore = 0.2F;
        } else if (t < 24) {
            float f = cosQ((t - 16) / 8);
            p.bend = f * 0.7F;
            p.armX = -f * 2.1F;
            p.armZ = s * (f * -0.09269908F + PI / 8);
            p.fore = f * 0.2F;
        } else {
            p.armZ = s * PI / 8;
        }
        return p;
    }

    /** animateRoar (its waist and chest bends split evenly over both). */
    private static Pose roar(float t, float s) {
        Pose p = new Pose();
        if (t < 10) {
            float k = t / 10, f = sinQ(k), f1 = MathHelper.sin(k * PI * PI / 8);
            p.bend = f * 0.3F;
            p.chestY = f1 * 0.06F;
            p.headX = f * 0.8F;
            p.armX = -f * 1.2F;
            p.armZ = s * f * 0.6F;
            p.fore = -f * 0.8F;
        } else if (t < 15) {
            float k = (t - 10) / 5, f = cosQ(k), f1 = sinQ(k);
            p.bend = (f * 0.99634955F - PI / 16 - 0.2F) / 2;
            p.headX = f - 0.2F;
            p.armX = -(f * 2.2F - 1);
            p.armY = s * f1 * 0.4F;
            p.armZ = s * 0.6F;
            p.fore = -(f - 0.2F);
            p.legY = f1 * 0.3F;
        } else if (t < 75) {
            p.bend = (-PI / 16 - 0.2F) / 2;
            p.headX = -0.2F;
            p.armX = 1;
            p.armY = s * 0.4F;
            p.armZ = s * 0.6F;
            p.fore = 0.2F;
            p.legY = 0.3F;
        } else if (t < 90) {
            float f = cosQ((t - 75) / 15);
            p.bend = -(f * 1.39634956F - 1) / 2;
            p.headX = -(f * 0.6F - 0.4F);
            p.armX = f * 2.6F - 1.6F;
            p.armY = s * f * 0.4F;
            p.armZ = s * (f * 0.99269915F - PI / 8);
            p.fore = -f * 0.6F + 0.8F;
            p.legY = f * 0.3F;
        } else if (t < 110) {
            p.bend = 0.5F;
            p.headX = 0.4F;
            p.armX = -1.6F;
            p.armZ = -s * PI / 8;
            p.fore = 0.8F;
        } else {
            float f = cosQ(clamp01((t - 110) / 10));
            p.bend = f * 0.5F;
            p.headX = f * 0.4F;
            p.armX = -f * 1.6F;
            p.armZ = -s * f * PI / 8;
            p.fore = f * 0.8F;
        }
        if (t >= 10 && t < 75) {
            // the head shakes while it roars
            float k = (t - 10) / 65;
            float f = MathHelper.sin(k * PI * 8), f1 = MathHelper.sin(k * PI * 8 + PI / 4);
            p.headY += f * 0.5F - f1 * 0.2F;
            p.headZ -= f * 0.5F;
            p.chestY += f1 * 0.06F;
        }
        return p;
    }

    /** First half of animateThrow: arms swung back, then thrust forward, legs tucked. */
    private static Pose leap(float t, float s) {
        Pose p = new Pose();
        if (t < 3) {
            float f = sinQ(t / 3);
            p.bend = -f * 0.2F;
            p.armX = -f * 1.8F;
            p.armZ = -s * f * PI / 8;
        } else if (t < 5) {
            p.bend = -0.2F;
            p.armX = -1;
            p.armZ = -s * PI / 8;
        } else if (t < 8) {
            float k = (t - 5) / 3, f = cosQ(k), f1 = sinQ(k);
            p.bend = (f1 * 0.2F - (f * 0.6F - 0.2F)) / 2;
            p.armX = -(f * 2.2F - 0.4F);
            p.armZ = -s * f * PI / 8;
            p.fore = -f1 * 0.4F;
        } else if (t < 10) {
            p.bend = 0.2F;
            p.armX = 0.4F;
            p.fore = -0.4F;
        } else {
            float k = clamp01((t - 10) / 5), f = cosQ(k), f1 = sinQ(k);
            p.bend = (f * 0.39634955F - PI / 16 + f * 0.8F - 0.6F) / 2;
            p.armX = f * 3 - 2.6F;
            p.fore = -f * 0.4F;
            p.legX = f1 * 0.6F;
        }
        return p;
    }

    @Override
    public float nativeScale() {
        return 1.3F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void nativeTransform(BodyPartLocation location, BodyPart torso) {
        // pelvis (0,10,6); waist hangs on it (our waist joint already has z = 2)
        if (location == BodyPartLocation.Legs) { t(0, 8, 6); return; }
        t(0, 10, 4);
        if (location == BodyPartLocation.Torso) return;
        post(torso);
        post(torso.childModels.get(0));
        switch (location) {
            case Head: t(0, -11, -4); rx(-0.71994835F); break;
            case ArmLeft: t(11, -8, 2); break;
            case ArmRight: t(-11, -8, 2); break;
            default:
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float[] socket(BodyPartLocation which, BodyPart[] torso) {
        net.minecraft.client.model.ModelRenderer chest = torso[0].childModels.get(0);
        switch (which) {
            case Head: return through(0, -12, -3, torso[0], chest); // on the top of the hump, a bit forward
            case ArmLeft: return through(11, -8, 2, torso[0], chest);
            case ArmRight: return through(-11, -8, 2, torso[0], chest);
            default: return null;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float foreignHeadLift() {
        // the mutant's own head hides in the hump; another head would vanish there
        return 0;
    }

    @Override
    public void setAttributes(EntityLiving minion, BodyPartLocation location) {
        switch (location) {
            // multipliers of the base minion (20 health, 2 damage, 0.1 speed, 0.1 knockback resistance)
            case Head: addAttributeMods(minion, "Head", 3D, 1D, 1D, 0D, 1D); break;
            case Torso: addAttributeMods(minion, "Torso", 10D, 0D, 3D, 0D, 1D); break;
            case ArmLeft: addAttributeMods(minion, "ArmL", 2D, 0D, 1D, 0D, 3D); break;
            case ArmRight: addAttributeMods(minion, "ArmR", 2D, 0D, 1D, 0D, 3D); break;
            case Legs: addAttributeMods(minion, "Legs", 5D, 0D, 3D, 1.2D, 0D); break;
            default:
        }
    }
}
