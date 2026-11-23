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
import org.lwjgl.opengl.GL11;

/** Mutant Enderman: arms blink behind the target and strike, legs dodge arrows, head screams. */
public class NecroEntityMutantEnderman extends NecroEntityMutant {

    public NecroEntityMutantEnderman() {
        super(MutantCompat.ENDERMAN, "textures/entity/mutant_enderman/mutant_enderman.png", 128, 64);
    }

    @Override
    public void buildRecipes() {
        ItemStack flesh = MutantCompat.tissue(MutantCompat.TISSUE_ENDERMAN);
        ItemStack hand = MutantCompat.item("endersoul_hand");
        initDefaultRecipes(new ItemStack(Items.ENDER_EYE), flesh, hand.isEmpty() ? flesh : hand, flesh);
        headRecipe = new Object[]{"SFFS", "FKBF", "SEES", 'S', new ItemStack(organs, 1, 4), 'F', flesh,
                'K', Items.ENDER_EYE, 'B', new ItemStack(organs, 1, 0), 'E', Items.ENDER_PEARL};
    }

    @Override
    protected float drawScale() {
        return 0.62F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void preRender(Entity entity, BodyPart[] parts, BodyPartLocation location, ModelBase model) {
        GL11.glPushMatrix();
        float s = partScale(location);
        GL11.glScalef(s, s, s);
    }

    // Geometry, texture offsets and rest pose of Mutant Creatures' MutantEndermanModel: bent abdomen and
    // chest, long jointed arms with three two-piece fingers and a thumb, stilt legs bent at the knee, jaw.
    // The lower pair of arms grows out of the chest when the minion has a target, as on the mutant.

    private static final String LOWER_ARM = "MutantEndermanLowerArm";

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initHead(ModelBase model) {
        BodyPart head = joint(model, 0, 0, 0, 0, 4).box(-4, -4, -8, 8, 6, 8, 0.5F);
        head.setTextureOffset(0, 14);
        head.addBox(-4, 3, -8, 8, 2, 8, 0.5F);
        head.child(0, 24, 0, 0, 0).box(-4, 3, -8, 8, 2, 8, 0);
        return new BodyPart[]{head};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initTorso(ModelBase model) {
        BodyPart abdomen = joint(model, 32, 0, 0, 0, 0).box(-4, -10, -2, 8, 10, 4, 0).pose(PI / 10, 0, 0);
        BodyPart chest = abdomen.child(50, 8, 0, -8, 0).box(-5, -16, -3, 10, 16, 6, 0).pose(PI / 8, 0, 0);
        chest.child(32, 14, 0, -15, 0).box(-1.5F, -4, -1.5F, 3, 4, 3, 0).pose(PI / 16, 0, 0);
        for (int i = 0; i < 2; i++) {
            boolean right = i == 0;
            BodyPart lower = buildArm(model, right, 0.1F, right ? -0.2F : 0.2F);
            lower.setRotationPoint(right ? -4 : 4, -8, 0);
            lower.name = LOWER_ARM;
            lower.showModel = false;
            chest.addChild(lower);
        }
        return new BodyPart[]{abdomen};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initArmLeft(ModelBase model) {
        return new BodyPart[]{buildArm(model, false, 0, 0)};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initArmRight(ModelBase model) {
        return new BodyPart[]{buildArm(model, true, 0, 0)};
    }

    /** MutantEndermanModel.Arm with its rest angles; {@code dx, dz} = extra tilt of the lower pair. */
    @SideOnly(Side.CLIENT)
    private BodyPart buildArm(ModelBase model, boolean right, float dx, float dz) {
        float s = right ? 1 : -1;
        BodyPart arm = joint(model, 92, 0, 0, 0, 0).mirrored(!right).box(-1.5F, 0, -1.5F, 3, 22, 3, 0.1F)
                .pose(-PI / 6 + dx, 0, PI / 6 * s + dz);
        BodyPart fore = arm.child(104, 0, 0, 21, 1).mirrored(!right).box(-1.5F, 0, -1.5F, 3, 18, 3, 0).pose(-PI / 5, 0, 0);
        arm.tip = fore;
        BodyPart hand = fore.child(0, 0, 0, 17.5F, 0).pose(0, -PI / 8 * s, 0);
        float[][] fingerPose = {{-PI / 12, 0}, {0, 0.17453294F * s}, {PI / 12, 0}};
        float[] foreZ = {-PI / 12 * s, -PI / 8 * s, -PI / 12 * s};
        for (int i = 0; i < 3; i++) {
            int len = i == 1 ? 6 : 5;
            BodyPart finger = hand.child(76, 0, right ? -0.5F : 0.5F, 0, i - 1).mirrored(!right)
                    .box(-0.5F, 0, -0.5F, 1, len, 1, 0.6F).pose(fingerPose[i][0], 0, fingerPose[i][1]);
            finger.child(76, 0, 0, 0.5F + len, 0).mirrored(!right).box(-0.5F, 0, -0.5F, 1, len, 1, 0.59F).pose(0, 0, foreZ[i]);
        }
        hand.child(76, 0, right ? 0.5F : -0.5F, 0, -0.5F).mirrored(right).box(-0.5F, 0, -0.5F, 1, 5, 1, 0.6F)
                .pose(-PI / 5, 0, -PI / 8 * s);
        return arm;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initLegs(ModelBase model) {
        BodyPart[] out = new BodyPart[2];
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1;
            BodyPart joint = joint(model, 0, 0, -1.5F * s, 0, 0.75F);
            BodyPart leg = joint.child(0, 34, 0, -2, 0).mirrored(i == 1).box(-1.5F, 0, -1.5F, 3, 24, 3, 0.5F)
                    .pose(-PI * 2 / 7, 0, PI / 12 * s);
            leg.child(12, 34, 0, 23, 0).mirrored(i == 1).box(-1.5F, 0, -1.5F, 3, 24, 3, 0.5F).pose(PI / 4, 0, -0.1308997F * s);
            out[i] = joint;
        }
        return out;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setRotationAngles(float limbSwing, float amount, float age, float yaw, float pitch, float scale, Entity entity, BodyPart[] parts, BodyPartLocation location) {
        rest(parts);
        // MutantEndermanModel.animate
        float speed = 0.3F;
        float w1 = (MathHelper.sin((limbSwing - 0.8F) * speed) + 0.8F) * amount;
        float w2 = -(MathHelper.sin((limbSwing + 0.8F) * speed) - 0.8F) * amount;
        float w3 = (MathHelper.sin((limbSwing + 0.8F) * speed) - 0.8F) * amount;
        float w4 = -(MathHelper.sin((limbSwing - 0.8F) * speed) + 0.8F) * amount;
        float walk = MathHelper.sin(limbSwing * speed) * amount;
        float breathe = MathHelper.sin(age * 0.15F);
        switch (location) {
            case Legs:
                parts[0].rotateAngleX += w1 * 0.6F;
                parts[1].rotateAngleX += w2 * 0.6F;
                parts[0].childModels.get(0).childModels.get(0).rotateAngleX += w3 * 0.3F;
                parts[1].childModels.get(0).childModels.get(0).rotateAngleX += w4 * 0.3F;
                break;
            case ArmRight:
            case ArmLeft: {
                boolean right = location == BodyPartLocation.ArmRight;
                BodyPart arm = parts[0];
                arm.rotateAngleX += (right ? -walk : walk) * 0.6F;
                arm.rotateAngleZ += (right ? breathe : -breathe) * 0.004F;
                arm.tip.rotateAngleX += (right ? -walk : walk) * 0.2F;
                breatheFingers(arm, right ? breathe * 0.05F : -breathe * 0.05F);
                break;
            }
            case Torso: {
                BodyPart chest = (BodyPart) parts[0].childModels.get(0);
                chest.rotateAngleY -= walk * 0.06F;
                chest.rotateAngleX += pitch * PI / 180F * 0.2F;
                chest.childModels.get(0).rotateAngleX -= breathe * 0.02F;
                boolean target = entity instanceof EntityLiving && ((EntityLiving) entity).getAttackTarget() != null;
                for (net.minecraft.client.model.ModelRenderer c : chest.childModels) {
                    if (!(c instanceof BodyPart) || !LOWER_ARM.equals(((BodyPart) c).name)) continue;
                    BodyPart lower = (BodyPart) c;
                    boolean right = lower.rotationPointX < 0;
                    lower.showModel = target;
                    lower.rotateAngleX += (right ? -walk : walk) * 0.3F;
                    lower.rotateAngleZ += (right ? breathe : -breathe) * 0.002F;
                    lower.tip.rotateAngleX += (right ? -walk : walk) * 0.1F;
                    breatheFingers(lower, right ? breathe * 0.02F : -breathe * 0.02F);
                }
                break;
            }
            case Head:
                parts[0].rotateAngleX += pitch * PI / 180F;
                parts[0].rotateAngleY += yaw * PI / 180F * 0.7F;
                parts[0].rotateAngleZ -= yaw * PI / 180F * 0.7F * 0.3F;
                parts[0].childModels.get(0).rotateAngleX += breathe * 0.02F + 0.02F;
                break;
            default:
        }
        animate(entity, parts, location);
    }

    // --- attacks (MutantEndermanModel.animateMelee / animateScream) -------------------------------------

    /** Offsets of one frame; arm values are for the right side (r = 1) and mirrored for the left one. */
    private static final class Pose {
        float abdomen, chestX, chestY, chestZ, neckX, neckZ, headX, headZ, mouth, legZ;
        float armX, armY, fore, hand, finger, foreFinger;
        float lowX, lowY, lowFore, lowHand, lowFinger, lowForeFinger;
        /** which arm strikes (melee): 1 right, -1 left, 0 both (scream) */
        int active;
    }

    /** The striking arm: right or left by turns when both are this mutant's, else the one that is. */
    private int strikingArm(Entity entity) {
        boolean r = mine(entity, BodyPartLocation.ArmRight), l = mine(entity, BodyPartLocation.ArmLeft);
        if (r && l) return (MinionAnim.startTick(entity) & 1) == 0 ? 1 : -1;
        return l && !r ? -1 : 1;
    }

    @SideOnly(Side.CLIENT)
    private void animate(Entity entity, BodyPart[] parts, BodyPartLocation location) {
        int id = action(entity);
        if (id != MinionAnim.MELEE && id != MinionAnim.BLINK && id != MinionAnim.SCREAM) return;
        float e = elapsed(entity);
        int len = MinionAnim.length(id);
        Pose p;
        float w = 1;
        if (id == MinionAnim.SCREAM) {
            // 160 ticks of the original in 40: rear up, throw the head back, a long swaying scream, recover
            float r = e < 10 ? e * 3.5F : e < 12 ? 35 + (e - 10) * 2.5F : e < 16 ? 40 + (e - 12) : e < 35 ? 44 + (e - 16) * 111F / 19 : 155 + (e - 35);
            p = scream(r);
        } else {
            p = melee(Math.min(10, e));
            p.active = strikingArm(entity);
        }
        float[] before = snap(parts);
        boolean own = nativeBody(entity);
        float bend = p.abdomen + p.chestX;
        switch (location) {
            case Torso: {
                BodyPart abdomen = parts[0], chest = (BodyPart) abdomen.childModels.get(0);
                abdomen.rotateAngleX += p.abdomen;
                chest.rotateAngleX += p.chestX;
                chest.rotateAngleY += p.chestY * (p.active == 0 ? 1 : p.active);
                chest.rotateAngleZ += p.chestZ;
                chest.childModels.get(0).rotateAngleX += p.neckX;
                chest.childModels.get(0).rotateAngleZ += p.neckZ;
                for (net.minecraft.client.model.ModelRenderer c : chest.childModels) {
                    if (!(c instanceof BodyPart) || !LOWER_ARM.equals(((BodyPart) c).name)) continue;
                    BodyPart lower = (BodyPart) c;
                    float r = lower.rotationPointX < 0 ? 1 : -1;
                    pose(lower, r, p.lowX, p.lowY, p.lowFore, p.lowHand, p.lowFinger, p.lowForeFinger);
                }
                break;
            }
            case Head: {
                float fold = !own && mine(entity, BodyPartLocation.Torso) ? bend + p.neckX : 0;
                parts[0].rotateAngleX += p.headX + fold;
                parts[0].rotateAngleZ += p.headZ;
                parts[0].childModels.get(0).rotateAngleX += p.mouth;
                break;
            }
            case ArmRight:
            case ArmLeft: {
                float r = location == BodyPartLocation.ArmRight ? 1 : -1;
                if (p.active != 0 && p.active != (int) r) break;
                BodyPart arm = parts[0];
                arm.rotateAngleX += own ? 0 : bend;
                pose(arm, r, p.armX, p.armY, p.fore, p.hand, p.finger, p.foreFinger);
                break;
            }
            case Legs:
                parts[0].childModels.get(0).rotateAngleZ += p.legZ;
                parts[1].childModels.get(0).rotateAngleZ -= p.legZ;
                break;
            default:
        }
        fade(parts, before, w);
    }

    /** Adds an arm pose: arm pitch and turn, forearm, hand roll, the three fingers curling (r = 1 right arm). */
    @SideOnly(Side.CLIENT)
    private static void pose(BodyPart arm, float r, float x, float y, float fore, float hand, float finger, float foreFinger) {
        arm.rotateAngleX += x;
        arm.rotateAngleY += y * r;
        arm.tip.rotateAngleX += fore;
        net.minecraft.client.model.ModelRenderer h = arm.tip.childModels.get(0);
        h.rotateAngleZ += hand * r;
        for (int i = 0; i < 3 && i < h.childModels.size(); i++) {
            net.minecraft.client.model.ModelRenderer f = h.childModels.get(i);
            f.rotateAngleZ += finger * r;
            if (f.childModels != null && !f.childModels.isEmpty()) f.childModels.get(0).rotateAngleZ += foreFinger * r;
        }
    }

    /** animateMelee: the claw is opened, swung forward in a stab and pulled back. */
    private static Pose melee(float t) {
        Pose p = new Pose();
        if (t < 2) {
            float f = sinQ(t / 2);
            p.armX = f * 0.2F;
            p.finger = f * 0.3F;
            p.foreFinger = -f * 0.5F;
        } else if (t < 5) {
            float k = (t - 2) / 3, f = cosQ(k), f1 = sinQ(k);
            p.chestY = -f1 * 0.1F;
            p.armX = f * 1.1F - 1.1F;
            p.fore = -f * 0.4F;
            p.finger = 0.3F;
            p.foreFinger = -0.5F;
        } else if (t < 6) {
            p.chestY = -0.1F;
            p.armX = -1.1F;
            p.fore = -0.4F;
            p.finger = 0.3F;
            p.foreFinger = -0.5F;
        } else if (t < 10) {
            float f = cosQ((t - 6) / 4);
            p.chestY = -f * 0.1F;
            p.armX = -f * 1.1F;
            p.fore = -f * 0.4F;
            p.finger = f * 0.3F;
            p.foreFinger = -f * 0.5F;
        }
        return p;
    }

    /** animateScream: all four arms spread with claws open, head thrown back, then the swaying scream. */
    private static Pose scream(float t) {
        Pose p = new Pose();
        p.active = 0;
        if (t < 40) {
            float f = t < 35 ? sinQ(t / 35) : 1;
            p.abdomen = f * 0.3F;
            p.chestX = f * 0.4F;
            p.neckX = f * 0.2F;
            p.headX = f * 0.3F;
            spread(p, f);
            p.armY = f * 0.4F;
            p.lowY = f * 0.2F;
        } else if (t < 44) {
            float k = (t - 40) / 4, f = cosQ(k), f1 = sinQ(k);
            p.abdomen = -f * 0.1F + 0.4F;
            p.chestX = f * 0.1F + 0.3F;
            p.chestZ = f1 * 0.5F;
            p.neckX = f * 0.2F;
            p.neckZ = f1 * 0.2F;
            p.headX = f * 1.2F - 0.8F;
            p.headZ = f1 * 0.4F;
            p.mouth = f1 * 0.6F;
            spread(p, f);
            p.armY = 0.4F;
            p.lowY = -f * 0.1F + 0.3F;
            p.legZ = f1 * 0.1F;
        } else if (t < 155) {
            float f = cosQ((t - 44) / 111);
            p.abdomen = 0.4F;
            p.chestX = 0.3F;
            p.chestZ = f - 0.5F;
            p.neckZ = f * 0.4F - 0.2F;
            p.headX = -0.8F;
            p.headZ = f * 0.8F - 0.4F;
            p.mouth = 0.6F;
            p.armY = 0.4F;
            p.lowY = 0.3F;
            p.legZ = 0.1F;
        } else {
            float f = cosQ(clamp01((t - 155) / 5));
            p.abdomen = f * 0.4F;
            p.chestX = f * 0.3F;
            p.chestZ = -f * 0.5F;
            p.neckZ = -f * 0.2F;
            p.headX = -f * 0.8F;
            p.headZ = -f * 0.4F;
            p.mouth = f * 0.6F;
            p.armY = f * 0.4F;
            p.lowY = f * 0.3F;
            p.legZ = f * 0.1F;
        }
        return p;
    }

    /** Arms raised and bent with open claws ({@code f} = amount). */
    private static void spread(Pose p, float f) {
        p.armX = -f * 0.6F;
        p.fore = -f * 0.8F;
        p.hand = -f * 0.4F;
        p.finger = f * 0.3F;
        p.foreFinger = -f * 0.5F;
        p.lowX = -f * 0.4F;
        p.lowFore = -f * 0.8F;
        p.lowHand = -f * 0.4F;
        p.lowFinger = f * 0.3F;
        p.lowForeFinger = -f * 0.5F;
    }

    /** Fingers curl with the breath, the thumb (last child of the hand) the other way. */
    @SideOnly(Side.CLIENT)
    private static void breatheFingers(BodyPart arm, float a) {
        java.util.List<net.minecraft.client.model.ModelRenderer> hand = arm.tip.childModels.get(0).childModels;
        for (int i = 0; i < hand.size(); i++) hand.get(i).rotateAngleZ += i == hand.size() - 1 ? -a : a;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void nativeTransform(BodyPartLocation location, BodyPart torso) {
        t(0, -15.5F, 8); // pelvis
        if (location == BodyPartLocation.Torso) return;
        post(torso); // legs hang on the abdomen
        if (location == BodyPartLocation.Legs) return;
        net.minecraft.client.model.ModelRenderer chest = torso.childModels.get(0);
        post(chest);
        switch (location) {
            case Head: post(chest.childModels.get(0)); t(0, -5, 3); rx(-PI / 4); t(0, 0, -4); break;
            case ArmLeft: t(4, -14, 0); break;
            case ArmRight: t(-4, -14, 0); break;
            default:
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float[] socket(BodyPartLocation which, BodyPart[] torso) {
        net.minecraft.client.model.ModelRenderer chest = torso[0].childModels.get(0);
        switch (which) {
            case Head: return through(0, -5, -1, torso[0], chest, chest.childModels.get(0));
            case ArmLeft: return through(4, -14, 0, torso[0], chest);
            case ArmRight: return through(-4, -14, 0, torso[0], chest);
            default: return null;
        }
    }

    @Override
    public void setAttributes(EntityLiving minion, BodyPartLocation location) {
        switch (location) {
            case Head: addAttributeMods(minion, "Head", 2D, 3D, 0D, 0D, 1D); break;
            case Torso: addAttributeMods(minion, "Torso", 7D, 0D, 1D, 0D, 0.5D); break;
            case ArmLeft: addAttributeMods(minion, "ArmL", 1D, 0D, 0D, 0D, 2.5D); break;
            case ArmRight: addAttributeMods(minion, "ArmR", 1D, 0D, 0D, 0D, 2.5D); break;
            case Legs: addAttributeMods(minion, "Legs", 3D, 0D, 1D, 2D, 0D); break;
            default:
        }
    }
}
