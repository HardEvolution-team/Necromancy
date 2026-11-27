package com.electrifiedded.necromancy.core.handler;

import com.electrifiedded.necromancy.block.RegistryBlocksNecromancy;
import com.electrifiedded.necromancy.entity.EntityIsaacNormal;
import com.electrifiedded.necromancy.entity.EntityNightCrawler;
import com.electrifiedded.necromancy.item.ItemGeneric;
import com.electrifiedded.necromancy.item.RegistryNecromancyItems;
import com.electrifiedded.necromancy.lib.ConfigurationNecromancy;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fml.common.eventhandler.Event.Result;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemCraftedEvent;

public class ForgeEventHandler {

    @SubscribeEvent
    public void onPotentialSpawns(LivingSpawnEvent.SpecialSpawn event) {
        World world = event.getWorld();
        if (world.isRemote) return;
        Class<?> cls = event.getEntityLiving().getClass();
        if (cls.equals(EntityZombie.class) || cls.equals(EntitySkeleton.class)) {
            if (world.rand.nextInt(ConfigurationNecromancy.rarityNightCrawlers) == 0) {
                event.setCanceled(true);
                EntityNightCrawler enc = new EntityNightCrawler(world);
                enc.setPosition(event.getX(), event.getY(), event.getZ());
                world.spawnEntity(enc);
                event.getEntityLiving().setDead();
            } else if (world.rand.nextInt(ConfigurationNecromancy.rarityIsaacs) == 0) {
                event.setCanceled(true);
                EntityIsaacNormal ein = new EntityIsaacNormal(world);
                ein.setPosition(event.getX(), event.getY(), event.getZ());
                world.spawnEntity(ein);
                event.getEntityLiving().setDead();
            }
        }
    }

    @SubscribeEvent
    public void onSoulHarvest(LivingDeathEvent evt) {
        net.minecraft.entity.EntityLivingBase target = evt.getEntityLiving();
        if (target.world.isRemote || target instanceof com.electrifiedded.necromancy.entity.EntityMinion) return;
        if (!(evt.getSource().getTrueSource() instanceof EntityPlayer player)) return;
        if (evt.getSource().getImmediateSource() != player) return; // melee only
        if (!(player.getHeldItemMainhand().getItem() instanceof com.electrifiedded.necromancy.item.ItemScythe)) return;
        if (!com.electrifiedded.archaiclib.legacy.entity.LegacyInventory.consumeInventoryItem(player.inventory, Items.GLASS_BOTTLE)) return;
        ItemStack soul = ItemGeneric.getItemStackFromName("Soul in a Jar");
        give(player, soul);
        if (target.world instanceof net.minecraft.world.WorldServer ws) {
            ws.spawnParticle(net.minecraft.util.EnumParticleTypes.SPELL_WITCH, target.posX, target.posY + target.height * 0.5D, target.posZ,
                    30, target.width * 0.5D, target.height * 0.5D, target.width * 0.5D, 0.05D);
        }
        target.playSound(net.minecraft.init.SoundEvents.ENTITY_ZOMBIE_VILLAGER_CURE, 0.6F, 1.6F);
    }

    /** Organ drops: go through LivingDropsEvent so doMobLoot, drop-cancelling mods and looting hooks apply. */
    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.HIGH)
    public void onLivingDrops(net.minecraftforge.event.entity.living.LivingDropsEvent evt) {
        net.minecraft.entity.EntityLivingBase e = evt.getEntityLiving();
        if (!(e instanceof EntityLiving) || e instanceof com.electrifiedded.necromancy.entity.EntityMinion || e.world.isRemote) return;
        if (!e.world.getGameRules().getBoolean("doMobLoot")) return;
        if (!ConfigurationNecromancy.organDropAllowed(e)) return;
        int meta = switch (e.world.rand.nextInt(100)) {
            case 0 -> 0;
            case 1 -> 1;
            case 2, 3, 4, 5 -> 2;
            case 6 -> 3;
            default -> -1;
        };
        if (meta >= 0) {
            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(e.world, e.posX, e.posY + 1, e.posZ,
                    new ItemStack(RegistryNecromancyItems.organs, 1, meta));
            item.setDefaultPickupDelay();
            evt.getDrops().add(item);
        }
    }

    @SubscribeEvent
    public void onCrafting(ItemCraftedEvent event) {
        ItemStack item = event.crafting;
        EntityPlayer player = event.player;
        if (item.isEmpty() || player.world.isRemote) return;
        if (ItemGeneric.is(item, "Jar of Blood")) {
            give(player, new ItemStack(Items.BUCKET));
        } else if (item.getItem() == RegistryNecromancyItems.bucketBlood) {
            give(player, new ItemStack(Items.GLASS_BOTTLE, 8));
        }
    }

    private static void give(EntityPlayer player, ItemStack stack) {
        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropItem(stack, false);
        }
    }

    @SubscribeEvent
    public void onBucketFill(FillBucketEvent event) {
        RayTraceResult target = event.getTarget();
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) return;
        if (event.getEmptyBucket().getItem() != Items.BUCKET) return;
        World world = event.getWorld();
        BlockPos pos = target.getBlockPos();
        IBlockState state = world.getBlockState(pos);
        if ((state.getBlock() == RegistryBlocksNecromancy.blood || state.getBlock() == RegistryBlocksNecromancy.fluidBlood.getBlock())
                && state.getValue(BlockFluidBase.LEVEL) == 0) {
            world.setBlockToAir(pos);
            event.setFilledBucket(new ItemStack(RegistryNecromancyItems.bucketBlood));
            event.setResult(Result.ALLOW);
        }
    }
}
