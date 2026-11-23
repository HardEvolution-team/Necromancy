package com.electrifiedded.necromancy.compat.helpfulvillagers;

import com.electrifiedded.archaiclib.legacy.sound.LegacySounds;
import com.electrifiedded.helpfulvillagers.entity.EntityHelpfulVillager;
import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.IMinionBody;
import com.electrifiedded.necromancy.api.NecroEntityBase;
import com.electrifiedded.necromancy.api.NecroEntityRegistry;
import com.electrifiedded.necromancy.api.WorkTraits;
import com.electrifiedded.necromancy.entity.EntityMinion;
import com.electrifiedded.necromancy.entity.MinionCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.MathHelper;
import com.electrifiedded.necromancy.entity.EntityTear;
import com.electrifiedded.necromancy.entity.EntityTearBlood;
import com.electrifiedded.necromancy.sound.NecroSounds;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * A minion put to work: a Helpful Villagers worker (jobs, guild halls, inventory, quarries all work as for
 * villagers) with the minion's stitched body. Each body part adds its {@link WorkTraits}. The owner turns it
 * back into a fighting minion by sneak-clicking it with an empty hand; its bag and job are kept for the
 * next shift.
 */
public class EntityMinionWorker extends EntityHelpfulVillager implements IMinionBody {

    private static final DataParameter<String> HEAD = EntityDataManager.createKey(EntityMinionWorker.class, DataSerializers.STRING);
    private static final DataParameter<String> TORSO = EntityDataManager.createKey(EntityMinionWorker.class, DataSerializers.STRING);
    private static final DataParameter<String> ARM_LEFT = EntityDataManager.createKey(EntityMinionWorker.class, DataSerializers.STRING);
    private static final DataParameter<String> ARM_RIGHT = EntityDataManager.createKey(EntityMinionWorker.class, DataSerializers.STRING);
    private static final DataParameter<String> LEGS = EntityDataManager.createKey(EntityMinionWorker.class, DataSerializers.STRING);
    private static final DataParameter<Byte> MUTANT_FLAGS = EntityDataManager.createKey(EntityMinionWorker.class, DataSerializers.BYTE);
    @SuppressWarnings("unchecked")
    private static final DataParameter<String>[] PARTS = new DataParameter[]{HEAD, TORSO, ARM_LEFT, ARM_RIGHT, LEGS};

    private static final UUID HEALTH_MOD = UUID.fromString("6c1f4a3e-2b1d-4c55-9a77-1f0e5d2b9c01");
    private static final UUID SPEED_MOD = UUID.fromString("6c1f4a3e-2b1d-4c55-9a77-1f0e5d2b9c02");
    private static final UUID DAMAGE_MOD = UUID.fromString("6c1f4a3e-2b1d-4c55-9a77-1f0e5d2b9c03");
    private static final UUID KNOCKBACK_MOD = UUID.fromString("6c1f4a3e-2b1d-4c55-9a77-1f0e5d2b9c04");
    /** speed of a minion without leg buffs (EntityMinion.calculateAttributes) */
    private static final double MINION_BASE_SPEED = 0.1D;

    UUID owner;
    boolean counted;
    /** the minion as it was when it went to work (restored when it comes back) */
    NBTTagCompound minionData;

    private WorkTraits traits;
    private String traitsKey = "";

    /**
     * The minion's own fighting stats as stitched at the altar (max health, attack damage, knockback
     * resistance, speed factor). A minion put on guard duty fights with these instead of a villager's.
     */
    float combatHealth, combatDamage, combatKnockback, combatSpeed = 1.0F;
    boolean combatKnown;
    private int tearTimer;
    private boolean wasGuard;

    public EntityMinionWorker(World world) {
        super(world);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        for (DataParameter<String> p : PARTS) dataManager.register(p, EntityMinion.UNDEFINED);
        dataManager.register(MUTANT_FLAGS, (byte) 0);
    }

    // --- body -----------------------------------------------------------------------------------------

    @Override
    public String[] getBodyPartsNames() {
        String[] out = new String[PARTS.length];
        for (int i = 0; i < PARTS.length; i++) out[i] = dataManager.get(PARTS[i]);
        return out;
    }

    void setBodyPartNames(String[] names) {
        for (int i = 0; i < PARTS.length; i++) {
            String n = i < names.length && names[i] != null && !names[i].isEmpty() ? names[i] : EntityMinion.UNDEFINED;
            dataManager.set(PARTS[i], n);
        }
        traits = null;
    }

    /** Combined buffs and debuffs of the five parts. */
    public WorkTraits traits() {
        String[] names = getBodyPartsNames();
        String key = String.join("|", names);
        if (traits == null || !key.equals(traitsKey)) {
            List<WorkTraits> parts = new ArrayList<>();
            for (BodyPartLocation loc : BodyPartLocation.values()) {
                NecroEntityBase mob = NecroEntityRegistry.registeredEntities.get(names[loc.ordinal()]);
                if (mob != null) parts.add(mob.getWorkTraits(loc));
            }
            traits = WorkTraits.combine(parts);
            traitsKey = key;
        }
        return traits;
    }

    /** Takes the fighting stats of the minion that goes to work. */
    void captureCombat(EntityMinion m) {
        combatHealth = (float) m.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getAttributeValue();
        IAttributeInstance dmg = m.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        combatDamage = dmg == null ? 2.0F : (float) dmg.getAttributeValue();
        combatKnockback = (float) m.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getAttributeValue();
        combatSpeed = (float) Math.max(0.7, Math.min(1.6,
                m.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue() / MINION_BASE_SPEED));
        combatKnown = combatHealth > 0;
    }

    /** Workers saved before 1.10: their stats are read back from the stored minion. */
    private boolean ensureCombat() {
        if (combatKnown || minionData == null || world == null) return combatKnown;
        try {
            EntityMinion m = new EntityMinion(world);
            m.readFromNBT(minionData);
            captureCombat(m);
        } catch (RuntimeException e) {
            combatKnown = false;
        }
        if (!combatKnown) {
            // nothing stored: a plain minion of 20 health and 2 damage
            combatHealth = 20F;
            combatDamage = 2F;
            combatKnown = true;
        }
        return true;
    }

    /** Guards fight with the minion's own body; other jobs get the work traits. */
    public boolean onGuardDuty() {
        return getJob().isGuard();
    }

    /**
     * Health, speed, damage and knockback modifiers (idempotent: fixed modifier ids). On guard duty the
     * minion's altar stats are used, otherwise the work traits. {@code keepRatio}: the current health keeps
     * its share of the maximum when the maximum changes (a new job is not a free heal or a wound).
     */
    void applyTraits(boolean keepRatio) {
        WorkTraits t = traits();
        float oldMax = getMaxHealth(), oldHealth = getHealth();
        IAttributeInstance health = getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        IAttributeInstance damage = getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        // a stitched mutant in villager form: +25% to everything per mutant part
        float mutant = 1.0F + 0.25F * com.electrifiedded.necromancy.compat.mutants.MutantCompat.mutantParts(getBodyPartsNames());
        if (onGuardDuty() && ensureCombat()) {
            set(health, HEALTH_MOD, "Minion body", Math.max(1, combatHealth * mutant) - health.getBaseValue(), 0);
            set(getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_MOD, "Minion legs", combatSpeed - 1, 1);
            set(damage, DAMAGE_MOD, "Minion strength", Math.max(1, combatDamage * mutant) - (damage == null ? 0 : damage.getBaseValue()), 0);
            set(getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KNOCKBACK_MOD, "Minion bulk", Math.min(1, combatKnockback), 0);
        } else {
            set(health, HEALTH_MOD, "Minion body", t.health, 0);
            set(getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_MOD, "Minion legs", t.move - 1, 1);
            // a zombie's punch even with empty hands; tools add their own damage on top
            set(damage, DAMAGE_MOD, "Undead strength", 2.0 + (mutant - 1) * 24, 0);
            set(getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KNOCKBACK_MOD, "Minion bulk", 0, 0);
        }
        float newMax = getMaxHealth();
        if (keepRatio && oldMax > 0 && Math.abs(newMax - oldMax) > 0.01F) setHealth(Math.max(1F, oldHealth * newMax / oldMax));
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    void applyTraits() {
        applyTraits(false);
    }

    /** What the minion's parts do in a fight, for the owner's chat. */
    List<String> combatSpecials() {
        List<String> out = new ArrayList<>();
        if (hasPart(0, "Isaac")) out.add("§bcries tears at range§7");
        if (hasAnyPart("CaveSpider")) out.add("§2poisonous bite§7");
        if (hasPart(0, "Witch")) out.add("§5slowing curse§7");
        if (hasPart(0, "Squid")) out.add("§8ink in the eyes§7");
        if (hasArm("IronGolem")) out.add("§ftosses foes up§7");
        if (hasArm("Enderman")) out.add("§dlong-reach knockback§7");
        if (hasArm("Pig Zombie")) out.add("§6burning blows§7");
        return out;
    }

    private boolean hasPart(int slot, String mob) {
        return mob.equals(getBodyPartsNames()[slot]);
    }

    private boolean hasArm(String mob) {
        return hasPart(2, mob) || hasPart(3, mob);
    }

    private boolean hasAnyPart(String mob) {
        for (String n : getBodyPartsNames()) if (mob.equals(n)) return true;
        return false;
    }

    // --- fighting with the stitched body ----------------------------------------------------------------

    @Override
    public boolean fightsBarehanded() {
        return true;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        com.electrifiedded.necromancy.api.MinionAnim.send(this, com.electrifiedded.necromancy.api.MinionAnim.MELEE);
        if (hit && target instanceof EntityLivingBase) partSpecials((EntityLivingBase) target);
        return hit;
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (!com.electrifiedded.necromancy.api.MinionAnim.handle(this, id)) super.handleStatusUpdate(id);
    }

    /** Extra effects of the body parts on every blow that lands. */
    private void partSpecials(EntityLivingBase t) {
        if (hasAnyPart("CaveSpider")) t.addPotionEffect(new PotionEffect(MobEffects.POISON, 140, 0));
        if (hasPart(0, "Witch")) t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 1));
        if (hasPart(0, "Squid") && rand.nextInt(3) == 0) t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 0));
        if (hasArm("IronGolem")) t.motionY += 0.45D;
        if (hasArm("Enderman")) {
            t.knockBack(this, 0.8F, MathHelper.sin(rotationYaw * 0.017453292F), -MathHelper.cos(rotationYaw * 0.017453292F));
        }
        if (hasArm("Pig Zombie")) t.setFire(3);
    }

    /** Isaac's head cries at whatever the minion fights, on top of the sword or the bow in its hand. */
    private void cryAtTarget() {
        if (tearTimer > 0) {
            tearTimer--;
            return;
        }
        if (!hasPart(0, "Isaac") || isChild()) return;
        EntityLivingBase target = getAttackTarget();
        if (target == null || !target.isEntityAlive() || isOnSameTeam(target)) return;
        if (!onGuardDuty() && !(defendsItself() && target == getRevengeTarget())) return;
        if (getDistanceSq(target) > 16 * 16 || !getEntitySenses().canSee(target)) return;
        getLookHelper().setLookPositionWithEntity(target, 30F, 30F);
        playSound(NecroSounds.TEAR, 1.0F, 1.0F / (getRNG().nextFloat() * 0.4F + 0.8F));
        EntityTear tear = rand.nextInt(5) == 0 ? new EntityTearBlood(world, this, target) : new EntityTear(world, this, target);
        tear.setDamage(Math.max(3F, combatKnown ? combatDamage * 0.6F : 3F));
        world.spawnEntity(tear);
        tearTimer = onGuardDuty() ? 30 : 50;
    }

    /** The owner hears what the minion brings to guard duty. */
    private void announceDuty() {
        boolean guard = onGuardDuty();
        if (guard == wasGuard) return;
        wasGuard = guard;
        if (!guard || ticksExisted < 40 || owner == null) return;
        EntityPlayer o = world.getPlayerEntityByUUID(owner);
        if (o == null || o.getDistanceSq(this) > 64 * 64) return;
        StringBuilder sb = new StringBuilder("§7<Minion> On guard with my own body: §c")
                .append(Math.round(getMaxHealth())).append(" health§7, §c")
                .append(String.format(Locale.ROOT, "%.1f", getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue()))
                .append(" damage§7");
        List<String> sp = combatSpecials();
        if (!sp.isEmpty()) sb.append(", ").append(String.join(", ", sp));
        o.sendMessage(new TextComponentString(sb.toString()));
    }

    private static void set(IAttributeInstance attr, UUID id, String name, double amount, int op) {
        if (attr == null) return;
        if (attr.getModifier(id) != null) attr.removeModifier(id);
        if (Math.abs(amount) > 1e-4) attr.applyModifier(new AttributeModifier(id, name, amount, op));
    }

    // --- worker traits for Helpful Villagers --------------------------------------------------------------

    @Override
    public float digSpeedFactor() {
        return traits().dig;
    }

    /** The dead need no sleep: minions gather around the clock, whatever their parts. */
    @Override
    public boolean worksAtNight() {
        return true;
    }

    /** No running from zombies or panicking when hit... */
    @Override
    public boolean fearsMonsters() {
        return false;
    }

    /** ...they hit back with whatever they hold (owner and own pets are on their team and never hit). */
    @Override
    public boolean defendsItself() {
        return true;
    }

    @Override
    public float toolWearChance() {
        return traits().toolWear;
    }

    @Override
    public int fortuneBonus() {
        return traits().fortune;
    }

    @Override
    public boolean canBreed() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return traits().waterBreathing;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (world.isRemote) return;
        if (ticksExisted % 100 == 1) isImmuneToFire = traits().fireProof;
        // the job may have changed (guard duty uses the minion's own stats): cheap, fixed modifier ids
        if (ticksExisted % 10 == 1 || onGuardDuty() != wasGuard) {
            applyTraits(true);
            announceDuty();
        }
        cryAtTarget();
        if (com.electrifiedded.necromancy.compat.mutants.MutantCompat.loaded()) {
            com.electrifiedded.necromancy.compat.mutants.MutantPowers.tick(this, getBodyPartsNames(), this::setMutantFlags);
        }
        // undead flesh knits itself slowly (on top of the villager's own 1 per 5 s)
        if (ticksExisted % 50 == 0 && getHealth() < getMaxHealth() && getHealth() > 0) heal(Math.max(1.0F, getMaxHealth() * 0.02F));
        // undead heads burn in the sun like zombies, unless a helmet shades them
        if (traits().burnsInSun && world.isDaytime() && ticksExisted % 20 == 0 && getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()
                && !isWet() && getBrightness() > 0.5F && world.canSeeSky(new BlockPos(posX, posY + getEyeHeight(), posZ))
                && rand.nextFloat() * 30.0F < (getBrightness() - 0.4F) * 2.0F) {
            setFire(4);
        }
    }

    /** A little life drained from every mob it kills. */
    @Override
    public void onKillEntity(EntityLivingBase victim) {
        super.onKillEntity(victim);
        if (world.isRemote || victim == null || victim instanceof EntityPlayer || isOnSameTeam(victim)) return;
        float gain = MathHelper.clamp(victim.getMaxHealth() * 0.15F, 2.0F, 8.0F);
        if (getHealth() < getMaxHealth()) {
            heal(gain);
            if (world instanceof net.minecraft.world.WorldServer) {
                ((net.minecraft.world.WorldServer) world).spawnParticle(net.minecraft.util.EnumParticleTypes.DAMAGE_INDICATOR,
                        posX, posY + height * 0.6, posZ, 4, 0.3, 0.3, 0.3, 0.1);
            }
        }
    }

    @Override
    public void onStruckByLightning(EntityLightningBolt lightningBolt) {
        // no witch conversion for the dead
    }

    @Override
    @Nullable
    public EntityVillager createChild(EntityAgeable mate) {
        return null;
    }

    // --- ownership --------------------------------------------------------------------------------------

    public boolean isOwner(EntityPlayer player) {
        return owner != null && owner.equals(player.getUniqueID());
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        if (hand != EnumHand.MAIN_HAND) return false;
        if (!isOwner(player)) {
            if (!world.isRemote) {
                EntityPlayer o = owner == null ? null : world.getPlayerEntityByUUID(owner);
                player.sendMessage(new TextComponentString("<Minion> I work only for " + (o != null ? o.getName() : "my master")));
            }
            return true;
        }
        if (player.isSneaking() && player.getHeldItemMainhand().isEmpty()) {
            if (!world.isRemote) MinionWorkers.toMinion(this, player);
            return true;
        }
        return super.processInteract(player, hand);
    }

    @Override
    public boolean isOnSameTeam(Entity other) {
        if (owner != null && (owner.equals(other.getUniqueID())
                || other instanceof net.minecraft.entity.passive.EntityTameable && owner.equals(((net.minecraft.entity.passive.EntityTameable) other).getOwnerId()))) {
            return true;
        }
        // the village it works for: no tears or stray blows for villagers and golems
        if (other instanceof EntityVillager || other instanceof net.minecraft.entity.monster.EntityGolem) return true;
        return super.isOnSameTeam(other);
    }

    @Override
    public ITextComponent getDisplayName() {
        if (hasCustomName()) return super.getDisplayName();
        return new TextComponentString("Minion ").appendSibling(super.getDisplayName());
    }

    @Override
    public void onDeath(DamageSource cause) {
        boolean wasDead = dead;
        super.onDeath(cause);
        if (!world.isRemote && !wasDead && counted && owner != null) {
            counted = false;
            MinionCounter.get(world).add(owner, -1);
        }
    }

    // --- sounds: the head's voice -----------------------------------------------------------------------

    @Nullable
    private SoundEvent headSound(String suffix) {
        return LegacySounds.get(("mob." + getBodyPartsNames()[0] + "." + suffix).toLowerCase(Locale.ROOT));
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return headSound("say");
    }

    @Override
    @Nullable
    protected SoundEvent getHurtSound(DamageSource source) {
        return headSound("hurt");
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return headSound("death");
    }

    // --- persistence ------------------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        String[] n = getBodyPartsNames();
        tag.setString("head", n[0]);
        tag.setString("body", n[1]);
        tag.setString("armLeft", n[2]);
        tag.setString("armRight", n[3]);
        tag.setString("leg", n[4]);
        if (owner != null) tag.setUniqueId("NecroOwner", owner);
        tag.setBoolean("NecroCounted", counted);
        if (minionData != null) tag.setTag("NecroMinion", minionData);
        if (combatKnown) {
            NBTTagCompound c = new NBTTagCompound();
            c.setFloat("Health", combatHealth);
            c.setFloat("Damage", combatDamage);
            c.setFloat("Knockback", combatKnockback);
            c.setFloat("Speed", combatSpeed);
            tag.setTag("NecroCombat", c);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setBodyPartNames(new String[]{tag.getString("head"), tag.getString("body"), tag.getString("armLeft"), tag.getString("armRight"), tag.getString("leg")});
        owner = tag.hasUniqueId("NecroOwner") ? tag.getUniqueId("NecroOwner") : null;
        counted = tag.getBoolean("NecroCounted");
        minionData = tag.hasKey("NecroMinion") ? tag.getCompoundTag("NecroMinion") : null;
        if (tag.hasKey("NecroCombat")) {
            NBTTagCompound c = tag.getCompoundTag("NecroCombat");
            combatHealth = c.getFloat("Health");
            combatDamage = c.getFloat("Damage");
            combatKnockback = c.getFloat("Knockback");
            combatSpeed = c.hasKey("Speed") ? c.getFloat("Speed") : 1.0F;
            combatKnown = combatHealth > 0;
        }
        applyTraits();
        wasGuard = onGuardDuty();
    }

    @Override
    public int getMutantFlags() {
        return dataManager.get(MUTANT_FLAGS);
    }

    public void setMutantFlags(int flags) {
        if (getMutantFlags() != flags) dataManager.set(MUTANT_FLAGS, (byte) flags);
    }
}
