package com.electrifiedded.necromancy.compat.mutants;

import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.IMinionBody;
import com.electrifiedded.necromancy.api.MinionAnim;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntConsumer;

/**
 * What mutant body parts do in a fight. Works for the fighting minion and for its Helpful Villagers worker
 * form alike (anything implementing {@link IMinionBody}). Blasts and slams never break blocks and only hit
 * hostile creatures and the minion's current target, never its owner, villagers or other minions.
 * <ul>
 * <li>Mutant Zombie: arms = ground slam, legs = leap and crash (the target is tossed up), head = roar
 * (weakness and slowness around), torso = fast regeneration.</li>
 * <li>Mutant Skeleton: arms = crossbow volley (drawn only while aiming), torso = arrows glance off, legs =
 * no fall damage.</li>
 * <li>Mutant Enderman: arms = blink behind the target and strike, legs = teleport away from projectiles,
 * head = scream (blindness and nausea around).</li>
 * <li>Mutant Creeper: head = every fourth blow detonates, lightning recharges all powers; torso = last breath
 * (a lethal hit makes it burst and live on, once per five minutes); legs = pounce with a blast on landing.</li>
 * </ul>
 */
public final class MutantPowers {

    public static final int FLAG_AIMING = 1;
    private static final String LAST_BREATH = "NecroMutantLastBreath";

    private static final class State {
        int slam, leap, roar, volley, blink, scream, pounce;
        int aimTicks;
        boolean leaping, pouncing;
        int airTicks;
        int hits;
        /** wind-up of slam / roar / scream: the blow lands when the animation gets there */
        int slamIn, roarIn, screamIn;
        EntityLivingBase slamTarget;
    }

    private static final Map<EntityLivingBase, State> STATES = new WeakHashMap<>();

    private MutantPowers() {}

    private static void log(EntityLivingBase mob, String power, EntityLivingBase target) {
        com.electrifiedded.necromancy.Necromancy.loggerNecromancy.debug("[mutant] {} {} -> {} (hp {}/{})", mob.getEntityId(), power,
                target == null ? "-" : target.getName(), Math.round(mob.getHealth()), Math.round(mob.getMaxHealth()));
    }

    private static State state(EntityLivingBase e) {
        return STATES.computeIfAbsent(e, k -> new State());
    }

    private static String[] parts(EntityLivingBase e) {
        return e instanceof IMinionBody ? ((IMinionBody) e).getBodyPartsNames() : new String[5];
    }

    private static boolean has(String[] p, BodyPartLocation loc, String mob) {
        return mob.equals(p[loc.ordinal()]);
    }

    private static boolean arm(String[] p, String mob) {
        return has(p, BodyPartLocation.ArmLeft, mob) || has(p, BodyPartLocation.ArmRight, mob);
    }

    private static int arms(String[] p, String mob) {
        return (has(p, BodyPartLocation.ArmLeft, mob) ? 1 : 0) + (has(p, BodyPartLocation.ArmRight, mob) ? 1 : 0);
    }

    private static float attack(EntityLivingBase e) {
        net.minecraft.entity.ai.attributes.IAttributeInstance a = e.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.ATTACK_DAMAGE);
        return a == null ? 4F : (float) a.getAttributeValue();
    }

    // --- ticking --------------------------------------------------------------------------------------

    public static void tick(EntityLiving mob, String[] p, IntConsumer flags) {
        if (mob.world.isRemote || MutantCompat.mutantParts(p) == 0) {
            if (!mob.world.isRemote) flags.accept(0);
            return;
        }
        State s = state(mob);
        s.slam--; s.leap--; s.roar--; s.volley--; s.blink--; s.scream--; s.pounce--;

        // mutant zombie torso: flesh knits fast
        if (has(p, BodyPartLocation.Torso, MutantCompat.ZOMBIE) && mob.ticksExisted % 40 == 0 && mob.getHealth() < mob.getMaxHealth()) {
            mob.heal(Math.max(1F, mob.getMaxHealth() * 0.01F));
        }

        landing(mob, p, s);
        windUps(mob, s);

        EntityLivingBase t = mob.getAttackTarget();
        if (t != null && (!t.isEntityAlive() || t.world != mob.world)) t = null;

        // crossbow: aim a moment (the bow comes out), then a volley of three bolts
        if (s.aimTicks > 0) {
            s.aimTicks--;
            if (t != null) {
                mob.getLookHelper().setLookPositionWithEntity(t, 30F, 30F);
                mob.getNavigator().clearPath();
                if (s.aimTicks == 4) volley(mob, t, arms(p, MutantCompat.SKELETON));
            }
            flags.accept(s.aimTicks > 0 ? FLAG_AIMING : 0);
        } else {
            flags.accept(0);
        }
        if (t == null) return;
        double d = mob.getDistance(t);
        boolean sees = mob.getEntitySenses().canSee(t);

        if (arm(p, MutantCompat.SKELETON) && s.volley <= 0 && s.aimTicks <= 0 && d > 3.5 && d < 28 && sees) {
            s.volley = 50;
            log(mob, "volley", t);
            s.aimTicks = 22;
            MinionAnim.send(mob, MinionAnim.VOLLEY);
            flags.accept(FLAG_AIMING);
            return;
        }
        if (arm(p, MutantCompat.ZOMBIE) && s.slam <= 0 && d < 4.5 && mob.onGround) {
            s.slam = 80;
            log(mob, "slam", t);
            // arms go up first, the fists come down 10 ticks later
            MinionAnim.send(mob, MinionAnim.SLAM);
            s.slamIn = 10;
            s.slamTarget = t;
            mob.getNavigator().clearPath();
            return;
        }
        if (has(p, BodyPartLocation.Legs, MutantCompat.ZOMBIE) && s.leap <= 0 && d > 5 && d < 16 && mob.onGround && sees) {
            s.leap = 140;
            log(mob, "leap", t);
            jumpAt(mob, t, 0.95, 1.0);
            MinionAnim.send(mob, MinionAnim.LEAP);
            s.leaping = true;
            s.airTicks = 0;
            return;
        }
        if (has(p, BodyPartLocation.Legs, MutantCompat.CREEPER) && s.pounce <= 0 && d > 4 && d < 12 && mob.onGround && sees) {
            s.pounce = 120;
            log(mob, "pounce", t);
            jumpAt(mob, t, 0.7, 1.1);
            MinionAnim.send(mob, MinionAnim.POUNCE);
            s.pouncing = true;
            s.airTicks = 0;
            return;
        }
        if (arm(p, MutantCompat.ENDERMAN) && s.blink <= 0 && d > 4 && d < 24) {
            s.blink = 100;
            log(mob, "blink", t);
            blink(mob, t);
            return;
        }
        if (has(p, BodyPartLocation.Head, MutantCompat.ZOMBIE) && s.roar <= 0 && d < 10) {
            s.roar = 400;
            log(mob, "roar", t);
            MinionAnim.send(mob, MinionAnim.ROAR);
            s.roarIn = 12;
            return;
        }
        if (has(p, BodyPartLocation.Head, MutantCompat.ENDERMAN) && s.scream <= 0 && d < 10) {
            s.scream = 300;
            log(mob, "scream", t);
            MinionAnim.send(mob, MinionAnim.SCREAM);
            s.screamIn = 10;
        }
    }

    /** Powers that hit when their wind-up animation is over; the creature stands still meanwhile. */
    private static void windUps(EntityLiving mob, State s) {
        if (s.slamIn > 0) {
            mob.getNavigator().clearPath();
            if (s.slamTarget != null) mob.getLookHelper().setLookPositionWithEntity(s.slamTarget, 30F, 30F);
            if (--s.slamIn == 0) {
                if (mob.isEntityAlive()) slam(mob, s.slamTarget);
                s.slamTarget = null;
            }
        }
        if (s.roarIn > 0) {
            mob.getNavigator().clearPath();
            if (--s.roarIn == 0) aura(mob, 8, MobEffects.WEAKNESS, MobEffects.SLOWNESS, SoundEvents.ENTITY_POLAR_BEAR_WARNING);
        }
        if (s.screamIn > 0) {
            mob.getNavigator().clearPath();
            if (--s.screamIn == 0) aura(mob, 8, MobEffects.BLINDNESS, MobEffects.NAUSEA, SoundEvents.ENTITY_ENDERMEN_SCREAM);
        }
    }

    /** End of a leap or pounce: crash down on everything around. */
    private static void landing(EntityLiving mob, String[] p, State s) {
        if (!s.leaping && !s.pouncing) return;
        mob.fallDistance = 0;
        if (++s.airTicks < 5 || !mob.onGround) {
            if (s.airTicks > 80) s.leaping = s.pouncing = false;
            return;
        }
        if (s.leaping) {
            MinionAnim.send(mob, MinionAnim.LAND);
            for (EntityLivingBase v : victims(mob, 3.5)) {
                v.attackEntityFrom(DamageSource.causeMobDamage(mob), attack(mob) * 1.2F);
                // the grab: whatever it landed on goes flying
                v.motionY += 0.9;
                v.velocityChanged = true;
            }
            dust(mob, 3.5);
            mob.playSound(SoundEvents.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 1.5F, 0.6F);
        }
        if (s.pouncing) MinionAnim.send(mob, MinionAnim.BLAST);
        if (s.pouncing) blast(mob, mob.getPositionVector(), 3.0, attack(mob) * 1.3F);
        s.leaping = s.pouncing = false;
    }

    // --- powers ---------------------------------------------------------------------------------------

    private static void slam(EntityLiving mob, EntityLivingBase t) {
        Vec3d look = t != null ? new Vec3d(t.posX - mob.posX, 0, t.posZ - mob.posZ).normalize() : mob.getLookVec();
        look = new Vec3d(look.x, 0, look.z).normalize();
        for (EntityLivingBase v : victims(mob, 4.0)) {
            Vec3d to = new Vec3d(v.posX - mob.posX, 0, v.posZ - mob.posZ);
            // the half circle in front of it
            if (v != t && to.lengthSquared() > 1 && to.normalize().dotProduct(look) < 0) continue;
            v.attackEntityFrom(DamageSource.causeMobDamage(mob), attack(mob) * 1.4F);
            v.motionY += 0.6;
            v.knockBack(mob, 0.8F, mob.posX - v.posX, mob.posZ - v.posZ);
            v.velocityChanged = true;
        }
        dust(mob, 4.0);
        mob.playSound(SoundEvents.ENTITY_IRONGOLEM_ATTACK, 1.5F, 0.5F);
    }

    private static void jumpAt(EntityLiving mob, EntityLivingBase t, double up, double fwd) {
        Vec3d dir = new Vec3d(t.posX - mob.posX, 0, t.posZ - mob.posZ).normalize();
        double dist = Math.min(1.0, mob.getDistance(t) / 12.0);
        mob.motionX = dir.x * fwd * (0.5 + dist);
        mob.motionZ = dir.z * fwd * (0.5 + dist);
        mob.motionY = up;
        mob.velocityChanged = true;
        mob.getNavigator().clearPath();
        mob.playSound(SoundEvents.ENTITY_HOSTILE_BIG_FALL, 1.0F, 0.6F);
    }

    private static void volley(EntityLiving mob, EntityLivingBase t, int arms) {
        int bolts = arms >= 2 ? 3 : 2;
        for (int i = 0; i < bolts; i++) {
            EntityTippedArrow a = new EntityTippedArrow(mob.world, mob);
            double dx = t.posX - mob.posX, dz = t.posZ - mob.posZ;
            double dy = t.getEntityBoundingBox().minY + t.height / 3.0 - a.posY;
            double h = MathHelper.sqrt(dx * dx + dz * dz);
            a.shoot(dx, dy + h * 0.12, dz, 2.4F, 2 + i * 3);
            a.setDamage(Math.max(3.0, attack(mob) * 0.35));
            a.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
            mob.world.spawnEntity(a);
        }
        mob.playSound(SoundEvents.ENTITY_ARROW_SHOOT, 1.2F, 0.7F);
        mob.playSound(SoundEvents.BLOCK_PISTON_CONTRACT, 0.6F, 1.6F);
    }

    private static void blink(EntityLiving mob, EntityLivingBase t) {
        Vec3d back = t.getLookVec();
        double x = t.posX - back.x * 1.6, z = t.posZ - back.z * 1.6;
        BlockPos at = new BlockPos(x, t.posY, z);
        AxisAlignedBB box = mob.getEntityBoundingBox().offset(x - mob.posX, t.posY - mob.posY, z - mob.posZ);
        if (!mob.world.getCollisionBoxes(mob, box).isEmpty() || mob.world.containsAnyLiquid(box)) return;
        portal(mob);
        mob.setPositionAndUpdate(x, at.getY(), z);
        mob.world.playSound(null, x, t.posY, z, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.HOSTILE, 1.0F, 0.8F);
        portal(mob);
        mob.getLookHelper().setLookPositionWithEntity(t, 180F, 90F);
        mob.attackEntityAsMob(t);
        MinionAnim.send(mob, MinionAnim.BLINK);
    }

    private static void aura(EntityLiving mob, double r, net.minecraft.potion.Potion a, net.minecraft.potion.Potion b, SoundEvent sound) {
        for (EntityLivingBase v : victims(mob, r)) {
            v.addPotionEffect(new PotionEffect(a, 100, 1));
            v.addPotionEffect(new PotionEffect(b, 100, 0));
        }
        mob.playSound(sound, 2.0F, 0.6F);
    }

    /** A blast that hurts and throws, without fire or broken blocks. */
    static void blast(EntityLivingBase mob, Vec3d at, double r, float damage) {
        if (mob.world instanceof WorldServer) {
            ((WorldServer) mob.world).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, at.x, at.y + 1, at.z, 3, r * 0.4, 0.5, r * 0.4, 0);
        }
        mob.world.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 2.0F, 0.9F);
        for (EntityLivingBase v : victims(mob, r)) {
            double d = Math.max(0.5, v.getDistance(at.x, at.y, at.z));
            float dmg = (float) (damage * Math.max(0.35, 1.0 - d / (r + 1)));
            v.attackEntityFrom(DamageSource.causeMobDamage(mob).setExplosion(), dmg);
            Vec3d push = new Vec3d(v.posX - at.x, 0.4, v.posZ - at.z).normalize().scale(1.1);
            v.addVelocity(push.x, push.y, push.z);
            v.velocityChanged = true;
        }
    }

    // --- events ---------------------------------------------------------------------------------------

    /** Projectile dodge of mutant enderman legs. True cancels the hit. */
    static boolean dodge(EntityLivingBase e, DamageSource src) {
        if (e.world.isRemote || !src.isProjectile()) return false;
        if (!has(parts(e), BodyPartLocation.Legs, MutantCompat.ENDERMAN) || e.getRNG().nextFloat() > 0.6F) return false;
        for (int i = 0; i < 12; i++) {
            double x = e.posX + (e.getRNG().nextDouble() - 0.5) * 8, z = e.posZ + (e.getRNG().nextDouble() - 0.5) * 8;
            AxisAlignedBB box = e.getEntityBoundingBox().offset(x - e.posX, 0, z - e.posZ);
            if (!e.world.getCollisionBoxes(e, box).isEmpty() || e.world.getCollisionBoxes(e, box.offset(0, -1, 0)).isEmpty()) continue;
            log(e, "dodge", null);
            portal(e);
            e.setPositionAndUpdate(x, e.posY, z);
            e.world.playSound(null, x, e.posY, z, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.HOSTILE, 1.0F, 1.2F);
            return true;
        }
        return false;
    }

    /** Damage taken: rib cage against arrows, creeper's last breath against a lethal blow. */
    static float onHurt(EntityLivingBase e, DamageSource src, float amount) {
        if (e.world.isRemote) return amount;
        String[] p = parts(e);
        if (src.isProjectile() && has(p, BodyPartLocation.Torso, MutantCompat.SKELETON)) amount *= 0.5F;
        if (amount >= e.getHealth() && has(p, BodyPartLocation.Torso, MutantCompat.CREEPER) && src != DamageSource.OUT_OF_WORLD) {
            long now = e.world.getTotalWorldTime();
            long last = e.getEntityData().getLong(LAST_BREATH);
            if (last == 0 || now - last > 6000 || now < last) {
                e.getEntityData().setLong(LAST_BREATH, now);
                log(e, "last breath", null);
                MinionAnim.send(e, MinionAnim.BLAST);
                blast(e, e.getPositionVector(), 4.0, 12F + attack(e));
                e.setHealth(e.getMaxHealth() * 0.3F);
                e.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 3));
                return 0;
            }
        }
        return amount;
    }

    /** A melee blow of a minion landed: the creeper head's charge. */
    static void onHit(EntityLivingBase mob, EntityLivingBase victim) {
        if (mob.world.isRemote || !has(parts(mob), BodyPartLocation.Head, MutantCompat.CREEPER)) return;
        State s = state(mob);
        if (++s.hits % 4 == 0) {
            log(mob, "charged blow", victim);
            MinionAnim.send(mob, MinionAnim.BLAST);
            blast(mob, victim.getPositionVector(), 2.5, attack(mob));
        }
    }

    static boolean ignoresFall(EntityLivingBase e) {
        String[] p = parts(e);
        return has(p, BodyPartLocation.Legs, MutantCompat.SKELETON) || has(p, BodyPartLocation.Legs, MutantCompat.ZOMBIE)
                || has(p, BodyPartLocation.Legs, MutantCompat.CREEPER) || has(p, BodyPartLocation.Legs, MutantCompat.ENDERMAN);
    }

    /** Lightning on a creeper head: all powers ready, half health back, no burn. */
    static boolean recharge(EntityLivingBase e) {
        if (!has(parts(e), BodyPartLocation.Head, MutantCompat.CREEPER)) return false;
        State s = state(e);
        s.slam = s.leap = s.roar = s.volley = s.blink = s.scream = s.pounce = 0;
        e.getEntityData().setLong(LAST_BREATH, 0);
        e.heal(e.getMaxHealth() * 0.5F);
        return true;
    }

    // --- helpers --------------------------------------------------------------------------------------

    /** Living things a power may hit: monsters and the current target, never friends. */
    private static java.util.List<EntityLivingBase> victims(EntityLivingBase mob, double r) {
        EntityLivingBase target = mob instanceof EntityLiving ? ((EntityLiving) mob).getAttackTarget() : null;
        return mob.world.getEntitiesWithinAABB(EntityLivingBase.class, mob.getEntityBoundingBox().grow(r, 2, r), v ->
                v != null && v != mob && v.isEntityAlive() && !mob.isOnSameTeam(v) && !(v instanceof IMinionBody)
                        && (v == target || v instanceof IMob) && v.getDistanceSq(mob) <= (r + 1) * (r + 1));
    }

    private static void dust(EntityLivingBase mob, double r) {
        if (!(mob.world instanceof WorldServer)) return;
        IBlockState ground = mob.world.getBlockState(new BlockPos(mob.posX, mob.posY - 0.2, mob.posZ));
        ((WorldServer) mob.world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, mob.posX, mob.posY + 0.1, mob.posZ, 60,
                r * 0.5, 0.1, r * 0.5, 0.15, net.minecraft.block.Block.getStateId(ground));
    }

    private static void portal(EntityLivingBase e) {
        if (e.world instanceof WorldServer) {
            ((WorldServer) e.world).spawnParticle(EnumParticleTypes.PORTAL, e.posX, e.posY + e.height / 2, e.posZ, 32, 0.4, e.height / 2, 0.4, 0.5);
        }
    }
}
