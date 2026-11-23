package com.electrifiedded.necromancy.compat.mutants;

import com.electrifiedded.archaiclib.v1710.api.item.ArchaicItem;
import com.electrifiedded.archaiclib.legacy.registry.LegacyGameRegistry;
import com.electrifiedded.necromancy.Necromancy;
import com.electrifiedded.necromancy.api.IMinionBody;
import com.electrifiedded.necromancy.api.NecroEntityBase;
import com.electrifiedded.necromancy.api.NecroEntityRegistry;
import com.electrifiedded.necromancy.item.ItemBodyPart;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Mutant Creatures Legacy ({@code mutantbeasts}) integration: mutant body parts for the sewing machine
 * (sewn from mutant drops and "mutant flesh" that mutants drop when Necromancy is installed), stitched
 * mutant pets with the powers of their parts ({@link MutantPowers}). Nothing here touches that mod's classes:
 * its items are looked up by name and its textures are used straight from its jar.
 */
public final class MutantCompat {

    public static final String MODID = "mutantbeasts";
    public static final String ZOMBIE = "MutantZombie";
    public static final String SKELETON = "MutantSkeleton";
    public static final String ENDERMAN = "MutantEnderman";
    public static final String CREEPER = "MutantCreeper";

    public static final int TISSUE_ZOMBIE = 0, TISSUE_ENDERMAN = 1, TISSUE_CREEPER = 2;
    static final String[] TISSUE_NAMES = {"zombie", "enderman", "creeper"};

    private static Boolean loaded;
    public static Item tissue;
    private static final List<NecroEntityMutant> MOBS = new ArrayList<>();

    private MutantCompat() {}

    public static boolean loaded() {
        if (loaded == null) loaded = Loader.isModLoaded(MODID);
        return loaded;
    }

    /** Part names appended to the body part item (only with the mod installed: metas stay stable without it). */
    public static void addPartNames(ItemBodyPart parts) {
        if (!loaded()) return;
        parts.addParts(ZOMBIE, "Head", "Torso", "Arm", "Legs");
        parts.addParts(SKELETON, "Head", "Torso", "Arm", "Legs");
        parts.addParts(ENDERMAN, "Head", "Torso", "Arm", "Legs");
        parts.addParts(CREEPER, "Head", "Torso", "Legs");
    }

    /** Pre-init: the mutant flesh item and the event handlers. */
    public static void preInit() {
        if (!loaded()) return;
        tissue = new ItemMutantTissue().setTranslationKey("necromancy.mutant_tissue");
        LegacyGameRegistry.registerItem(tissue, "mutant_tissue");
        for (int i = 0; i < TISSUE_NAMES.length; i++) ArchaicItem.registerMetaTexture(tissue, i, "mutant_tissue_" + TISSUE_NAMES[i]);
        MinecraftForge.EVENT_BUS.register(new Events());
        Necromancy.loggerNecromancy.info("Mutant Creatures found: mutant body parts enabled");
    }

    /** Post-init (the mutant items exist now): the mutant necro mobs and their recipes. */
    public static void postInit() {
        if (!loaded()) return;
        MOBS.clear();
        MOBS.add(new NecroEntityMutantZombie());
        MOBS.add(new NecroEntityMutantSkeleton());
        MOBS.add(new NecroEntityMutantEnderman());
        MOBS.add(new NecroEntityMutantCreeper());
        for (NecroEntityMutant m : MOBS) {
            m.buildRecipes();
            NecroEntityRegistry.registerEntity(m);
        }
    }

    public static boolean isMutantPart(String name) {
        return name != null && name.startsWith("Mutant");
    }

    public static int mutantParts(String[] names) {
        int n = 0;
        for (String s : names) if (isMutantPart(s)) n++;
        return n;
    }

    public static ItemStack item(String name) {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MODID, name));
        return i == null ? ItemStack.EMPTY : new ItemStack(i);
    }

    public static ItemStack tissue(int meta) {
        return tissue == null ? ItemStack.EMPTY : new ItemStack(tissue, 1, meta);
    }

    static String mutantId(Entity e) {
        ResourceLocation id = EntityList.getKey(e);
        return id != null && MODID.equals(id.getNamespace()) ? id.getPath() : null;
    }

    /** The mutant flesh items. */
    public static class ItemMutantTissue extends Item {
        ItemMutantTissue() {
            setHasSubtypes(true);
            setMaxDamage(0);
            setCreativeTab(Necromancy.tabNecromancy);
        }

        @Override
        @SuppressWarnings("deprecation")
        public String getItemStackDisplayName(ItemStack stack) {
            int m = Math.max(0, Math.min(TISSUE_NAMES.length - 1, stack.getMetadata()));
            return I18n.translateToLocal("item.necromancy.mutant_tissue." + TISSUE_NAMES[m] + ".name");
        }

        @Override
        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (!isInCreativeTab(tab)) return;
            for (int i = 0; i < TISSUE_NAMES.length; i++) items.add(new ItemStack(this, 1, i));
        }
    }

    public static final class Events {
        /** Mutants leave flesh to sew from. */
        @SubscribeEvent
        public void onDrops(LivingDropsEvent e) {
            String id = mutantId(e.getEntityLiving());
            if (id == null || e.getEntityLiving().world.isRemote) return;
            int meta;
            switch (id) {
                case "mutant_zombie": meta = TISSUE_ZOMBIE; break;
                case "mutant_enderman": meta = TISSUE_ENDERMAN; break;
                case "mutant_creeper": meta = TISSUE_CREEPER; break;
                default: return;
            }
            EntityLivingBase m = e.getEntityLiving();
            int n = 2 + m.getRNG().nextInt(3) + e.getLootingLevel();
            e.getDrops().add(new EntityItem(m.world, m.posX, m.posY + 0.5, m.posZ, new ItemStack(tissue, n, meta)));
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onAttacked(LivingAttackEvent e) {
            if (e.getEntityLiving() instanceof IMinionBody && MutantPowers.dodge(e.getEntityLiving(), e.getSource())) e.setCanceled(true);
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public void onHurt(LivingHurtEvent e) {
            if (e.getEntityLiving() instanceof IMinionBody) {
                e.setAmount(MutantPowers.onHurt(e.getEntityLiving(), e.getSource(), e.getAmount()));
                if (e.getAmount() <= 0) e.setCanceled(true);
            }
            Entity src = e.getSource().getTrueSource();
            if (src instanceof IMinionBody && src instanceof EntityLivingBase && e.getSource().getImmediateSource() == src) {
                MutantPowers.onHit((EntityLivingBase) src, e.getEntityLiving());
            }
        }

        @SubscribeEvent
        public void onFall(LivingFallEvent e) {
            if (e.getEntityLiving() instanceof IMinionBody && MutantPowers.ignoresFall(e.getEntityLiving())) e.setDamageMultiplier(0);
        }

        @SubscribeEvent
        public void onLightning(EntityStruckByLightningEvent e) {
            if (e.getEntity() instanceof IMinionBody && e.getEntity() instanceof EntityLivingBase) {
                if (MutantPowers.recharge((EntityLivingBase) e.getEntity())) e.setCanceled(true);
            }
        }
    }

    /** For tooltips and chat: the mutant mob behind a part name. */
    public static NecroEntityBase mob(String name) {
        return NecroEntityRegistry.registeredEntities.get(name);
    }
}
