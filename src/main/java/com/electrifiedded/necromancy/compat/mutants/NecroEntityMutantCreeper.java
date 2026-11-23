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

/**
 * Mutant Creeper (no arms, four legs). Head = charged core (every few blows detonate, a lightning strike
 * recharges all cooldowns); torso = last breath (a lethal hit makes it burst and live on, once per five
 * minutes); legs = pounce onto the target with a blast on landing. None of its blasts break blocks or hurt
 * the owner and his creatures.
 */
public class NecroEntityMutantCreeper extends NecroEntityMutant {

    public NecroEntityMutantCreeper() {
        super(MutantCompat.CREEPER, "textures/entity/mutant_creeper.png", 128, 64);
        hasArms = false;
    }

    @Override
    public void buildRecipes() {
        ItemStack flesh = MutantCompat.tissue(MutantCompat.TISSUE_CREEPER);
        ItemStack shard = MutantCompat.item("creeper_shard");
        initDefaultRecipes(shard.isEmpty() ? flesh : shard, flesh, flesh, flesh);
        armRecipe = null;
        torsoRecipe = new Object[]{" LL ", "BHUB", "LETL", "BLLB", 'L', new ItemStack(organs, 1, 4), 'E', flesh,
                'T', Items.GUNPOWDER, 'H', new ItemStack(organs, 1, 1), 'U', new ItemStack(organs, 1, 3), 'B', Items.BONE};
    }

    @Override
    protected float drawScale() {
        return 0.55F;
    }

    // Geometry, texture offsets and rest pose of Mutant Creatures' MutantCreeperModel: a pelvis leaning
    // forward, the body and long neck bent back up over it, four splayed spider-like legs.

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initHead(ModelBase model) {
        return new BodyPart[]{box(model, 0, 22, -5, -12, -5, 10, 12, 10, 0)};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initTorso(ModelBase model) {
        BodyPart pelvis = joint(model, 0, 0, 0, 0, 0).box(-5, -14, -4, 10, 14, 8, 0).pose(-PI / 4, 0, 0);
        BodyPart body = pelvis.child(36, 0, 0, -12, 0).box(-4.5F, -14, -3.5F, 9, 16, 7, 0).pose(PI * 3 / 10, 0, 0);
        body.child(68, 0, 0, -11, 1).box(-4, -14, -3, 8, 14, 6, 0).pose(PI / 3, 0, 0);
        return new BodyPart[]{pelvis};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BodyPart[] initLegs(ModelBase model) {
        // the legs hang from the pelvis in the original: the hip carries its forward lean
        BodyPart hip = joint(model, 0, 0, 0, 0, 0).pose(-PI / 4, 0, 0);
        for (int i = 0; i < 2; i++) {
            boolean m = i == 1;
            float side = m ? -1 : 1;
            BodyPart front = hip.child(40, 24, 3 * side, 0, 0).mirrored(m).box(-3, -4, -14, 6, 4, 14, 0)
                    .pose(PI / 10, -PI / 4 * side, 0);
            front.child(96, 0, 0, -4, -14).mirrored(m).box(-3.5F, 0, -4, 7, 20, 8, 0).pose(-PI / 15, PI / 8 * side, 0);
            BodyPart back = hip.child(0, 44, 2 * side, -2, 4).mirrored(m).box(-2, -4, 0, 4, 4, 14, 0)
                    .pose(0.9F, PI / 5 * side, 0);
            back.child(80, 28, 0, -4, 14).mirrored(m).box(-3, 0, -3, 6, 18, 6, 0).pose(0.48332196F, 0, 0);
        }
        return new BodyPart[]{hip};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setRotationAngles(float f, float f1, float age, float yaw, float pitch, float scale, Entity entity, BodyPart[] parts, BodyPartLocation location) {
        rest(parts);
        // MutantCreeperModel.setRotationAngles
        float breathe = MathHelper.sin(age * 0.1F);
        float w1 = Math.max(0, (MathHelper.sin(f * PI / 4) + 0.4F) * f1);
        float w2 = Math.max(0, (MathHelper.sin(f * PI / 4 + PI) + 0.4F) * f1);
        float w3 = MathHelper.sin(f * PI / 8) * f1;
        float w4 = Math.max(0, (MathHelper.sin(f * PI / 4 + PI / 2) + 0.4F) * f1);
        float w5 = Math.max(0, (MathHelper.sin(f * PI / 4 + PI * 3 / 2) + 0.4F) * f1);
        float w6 = MathHelper.sin(f * PI / 8 + PI / 2) * f1;
        if (location == BodyPartLocation.Legs) {
            java.util.List<net.minecraft.client.model.ModelRenderer> l = parts[0].childModels;
            // children: front right, back right, front left, back left
            net.minecraft.client.model.ModelRenderer fr = l.get(0), br = l.get(1), fl = l.get(2), bl = l.get(3);
            fr.rotateAngleX -= w1 * 0.3F; fr.rotateAngleY += w3 * 0.2F; fr.rotateAngleZ += w3 * 0.2F;
            fl.rotateAngleX -= w2 * 0.3F; fl.rotateAngleY -= w3 * 0.2F; fl.rotateAngleZ -= w3 * 0.2F;
            br.rotateAngleX += w5 * 0.3F; br.rotateAngleY -= w6 * 0.2F; br.rotateAngleZ -= w6 * 0.2F;
            bl.rotateAngleX += w4 * 0.3F; bl.rotateAngleY += w6 * 0.2F; bl.rotateAngleZ += w6 * 0.2F;
        } else if (location == BodyPartLocation.Torso) {
            BodyPart body = (BodyPart) parts[0].childModels.get(0);
            body.rotateAngleX += breathe * 0.02F;
            ((BodyPart) body.childModels.get(0)).rotateAngleX += breathe * 0.02F;
        } else if (location == BodyPartLocation.Head) {
            parts[0].rotateAngleX += breathe * 0.02F + pitch * PI / 180F;
            parts[0].rotateAngleY = yaw * PI / 180F;
        }
        animate(entity, parts, location);
    }

    // --- attacks: MutantCreeperModel's swing (body thrown forward, neck back), a bigger one for blasts,
    // and the leap of the pounce (front legs reaching out, hind legs stretched) -------------------------

    @SideOnly(Side.CLIENT)
    private void animate(Entity entity, BodyPart[] parts, BodyPartLocation location) {
        int id = action(entity);
        float body, neck, front, back;
        float e = elapsed(entity);
        switch (id) {
            case MinionAnim.MELEE: {
                float sw = MathHelper.sin(clamp01(e / 8) * PI);
                body = sw * PI / 3;
                neck = -sw * PI / 4;
                front = back = 0;
                break;
            }
            case MinionAnim.BLAST: {
                float sw = MathHelper.sin(clamp01(e / 10) * PI);
                body = sw * PI / 2.4F;
                neck = -sw * PI / 3.5F;
                front = -sw * 0.3F;
                back = sw * 0.2F;
                break;
            }
            case MinionAnim.POUNCE: {
                float k = ease(e, MinionAnim.length(id), 3, 6);
                body = k * 0.35F;
                neck = -k * 0.2F;
                front = -k * 0.6F;
                back = k * 0.5F;
                break;
            }
            default:
                return;
        }
        switch (location) {
            case Torso: {
                BodyPart b = (BodyPart) parts[0].childModels.get(0);
                b.rotateAngleX += body;
                b.childModels.get(0).rotateAngleX += neck;
                break;
            }
            case Head:
                // on another torso the head makes the body's and neck's swing itself
                if (!nativeBody(entity) && mine(entity, BodyPartLocation.Torso)) parts[0].rotateAngleX += body + neck;
                break;
            case Legs: {
                java.util.List<net.minecraft.client.model.ModelRenderer> l = parts[0].childModels;
                // front right, back right, front left, back left
                l.get(0).rotateAngleX += front;
                l.get(2).rotateAngleX += front;
                l.get(1).rotateAngleX += back;
                l.get(3).rotateAngleX += back;
                break;
            }
            default:
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float[] hip(BodyPart[] legs) {
        // the four legs spread from the hip joint and the front knees rise well above it: a body sits on the
        // joint, between the legs, as on the real mutant (not on top of the knees)
        return new float[]{legs[0].rotationPointX, legs[0].rotationPointY, legs[0].rotationPointZ};
    }

    @Override
    public float nativeScale() {
        return 1.2F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void nativeTransform(BodyPartLocation location, BodyPart torso) {
        t(0, 14, -3); // pelvis; the leg hip has the pelvis lean itself
        if (location == BodyPartLocation.Torso || location == BodyPartLocation.Legs) return;
        post(torso);
        net.minecraft.client.model.ModelRenderer body = torso.childModels.get(0);
        post(body);
        post(body.childModels.get(0)); // neck
        if (location == BodyPartLocation.Head) { t(0, -12, 1); rx(PI / 6); }
        else t(0, -12, 0); // stray arms from the top of the neck
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float[] socket(BodyPartLocation which, BodyPart[] torso) {
        net.minecraft.client.model.ModelRenderer body = torso[0].childModels.get(0), neck = body.childModels.get(0);
        switch (which) {
            case Head: return through(0, -12, 1, torso[0], body, neck);
            case ArmLeft: return through(5, -10, 0, torso[0], body, neck);
            case ArmRight: return through(-5, -10, 0, torso[0], body, neck);
            default: return null;
        }
    }

    @Override
    public void setAttributes(EntityLiving minion, BodyPartLocation location) {
        switch (location) {
            case Head: addAttributeMods(minion, "Head", 3D, 2D, 0D, 0D, 3D); break;
            case Torso: addAttributeMods(minion, "Torso", 9D, 0D, 2D, 0D, 1D); break;
            case Legs: addAttributeMods(minion, "Legs", 5D, 0D, 2D, 1.5D, 1D); break;
            default:
        }
    }
}
