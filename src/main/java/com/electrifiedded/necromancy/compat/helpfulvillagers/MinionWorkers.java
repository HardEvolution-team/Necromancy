package com.electrifiedded.necromancy.compat.helpfulvillagers;

import com.electrifiedded.necromancy.api.WorkTraits;
import com.electrifiedded.necromancy.entity.EntityMinion;
import com.electrifiedded.necromancy.entity.WorkerBridge;
import com.electrifiedded.necromancy.lib.ReferenceNecromancy;
import com.electrifiedded.necromancy.Necromancy;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;

/**
 * Helpful Villagers integration: minions can be sent to work (sneak + empty hand on a minion) and called
 * back (same on the worker). Loaded by reflection only when Helpful Villagers is present.
 */
public class MinionWorkers implements WorkerBridge {

    private static final String SAVED_WORKER = "NecroHVWorker";

    public MinionWorkers() {
        EntityRegistry.registerModEntity(new ResourceLocation(ReferenceNecromancy.MOD_ID, "minionworker"), EntityMinionWorker.class,
                "minionWorker", 9, Necromancy.instance, 64, 3, true);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public void clientPreInit() {
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(EntityMinionWorker.class,
                com.electrifiedded.necromancy.client.renderer.RenderMinion::new);
    }

    @Override
    public void toWorker(EntityMinion minion, EntityPlayer player) {
        World world = minion.world;
        EntityMinionWorker w = new EntityMinionWorker(world);
        NBTTagCompound saved = minion.getEntityData().getCompoundTag(SAVED_WORKER);
        minion.getEntityData().removeTag(SAVED_WORKER);
        // bag, job, hall and learned recipes of the last shift come back
        if (!saved.isEmpty()) w.readFromNBT(saved);
        boolean counted = minion.takeCounted();
        w.minionData = minion.writeToNBT(new NBTTagCompound());
        w.setBodyPartNames(minion.getBodyPartsNames());
        // the fighting body as stitched at the altar: taken over when it is put on guard duty
        w.captureCombat(minion);
        w.owner = minion.getOwnerId();
        w.counted = counted;
        w.setLocationAndAngles(minion.posX, minion.posY, minion.posZ, minion.rotationYaw, minion.rotationPitch);
        w.motionX = w.motionY = w.motionZ = 0;
        w.fallDistance = 0;
        w.extinguish();
        if (minion.hasCustomName()) w.setCustomNameTag(minion.getCustomNameTag());
        w.applyTraits();
        w.setHealth(Math.max(1F, w.getMaxHealth() * minion.getHealth() / Math.max(1F, minion.getMaxHealth())));
        minion.setDead();
        world.spawnEntity(w);
        effect(w);
        WorkTraits t = w.traits();
        com.electrifiedded.necromancy.Necromancy.loggerNecromancy.info("Minion {} went to work as {}: {}", minion.getEntityId(), w.getEntityId(), w.traits());
        if (player == null) return;
        player.sendMessage(new TextComponentString("§7<Minion> Off to work, master. Talk to me to pick a job; sneak-click me with an empty hand to call me back."));
        StringBuilder sb = new StringBuilder("§7Body: ");
        java.util.List<String> lines = t.describe();
        sb.append(lines.isEmpty() ? "nothing special" : String.join("§7, ", lines));
        player.sendMessage(new TextComponentString(sb.toString()));
        java.util.List<String> sp = w.combatSpecials();
        player.sendMessage(new TextComponentString("§7As a soldier or archer I fight with my own body: §c" + Math.round(w.combatHealth)
                + " health§7, §c" + String.format(java.util.Locale.ROOT, "%.1f", w.combatDamage) + " damage§7"
                + (sp.isEmpty() ? "" : ", " + String.join(", ", sp))));
    }

    @Override
    public boolean isWorker(net.minecraft.entity.Entity e) {
        return e instanceof EntityMinionWorker;
    }

    @Override
    public void toMinion(net.minecraft.entity.Entity worker, EntityPlayer player) {
        if (worker instanceof EntityMinionWorker) toMinion((EntityMinionWorker) worker, player);
    }

    static void toMinion(EntityMinionWorker w, EntityPlayer player) {
        World world = w.world;
        EntityMinion m = new EntityMinion(world);
        if (w.minionData != null) {
            m.readFromNBT(w.minionData);
        } else {
            m.setBodyPartNames(w.getBodyPartsNames());
            m.setTamed(true);
            if (w.owner != null) m.setOwnerId(w.owner);
            m.calculateAttributes();
        }
        // the worker goes into storage first (also releases quarry claims and craft orders)
        if (w.craftTask != null) w.craftTask.abort();
        w.craftTask = null;
        w.job().stop();
        w.minionData = null;
        NBTTagCompound workerTag = w.writeToNBT(new NBTTagCompound());
        m.getEntityData().setTag(SAVED_WORKER, workerTag);
        m.setCounted(w.counted);
        w.counted = false;
        m.setLocationAndAngles(w.posX, w.posY, w.posZ, w.rotationYaw, w.rotationPitch);
        m.motionX = m.motionY = m.motionZ = 0;
        m.fallDistance = 0;
        m.setSitting(false);
        m.setHealth(Math.max(1F, m.getMaxHealth() * w.getHealth() / Math.max(1F, w.getMaxHealth())));
        if (w.hasCustomName()) m.setCustomNameTag(w.getCustomNameTag());
        w.setDead();
        world.spawnEntity(m);
        effect(m);
        if (player == null) return;
        player.sendMessage(new TextComponentString("§7<Minion> At your service again. My tools stay in my bag for the next shift."));
    }

    private static void effect(EntityLivingBase e) {
        e.world.playSound(null, e.posX, e.posY, e.posZ, SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED, SoundCategory.NEUTRAL, 0.6F, 1.2F);
        if (e.world instanceof WorldServer) {
            ((WorldServer) e.world).spawnParticle(EnumParticleTypes.SMOKE_LARGE, e.posX, e.posY + 1, e.posZ, 12, 0.3, 0.5, 0.3, 0.01);
        }
    }

    /** Zombies hunt villagers, not their own kind. */
    @SubscribeEvent
    public void onTarget(LivingSetAttackTargetEvent event) {
        if (event.getTarget() instanceof EntityMinionWorker && event.getEntityLiving() instanceof EntityZombie
                && event.getEntityLiving().getRevengeTarget() != event.getTarget()) {
            ((EntityZombie) event.getEntityLiving()).setAttackTarget(null);
        }
    }
}
