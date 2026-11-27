package com.electrifiedded.necromancy.lib;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ConfigurationNecromancy {
    public static boolean RenderSpecialScythe;

    public static int rarityNightCrawlers;
    public static int rarityIsaacs;

    public static boolean organDropsEnabled = true;
    /** true = only listed mobs/mods drop organs, false = listed mobs/mods never drop them. */
    public static boolean organDropWhitelist = false;
    public static java.util.Set<String> organDropEntities = new java.util.HashSet<>();
    public static java.util.Set<String> organDropModIds = new java.util.HashSet<>();

    public static boolean organDropAllowed(net.minecraft.entity.Entity e) {
        if (!organDropsEnabled) return false;
        net.minecraft.util.ResourceLocation id = net.minecraft.entity.EntityList.getKey(e);
        boolean listed = id != null && (organDropEntities.contains(id.toString()) || organDropModIds.contains(id.getNamespace()));
        return organDropWhitelist == listed;
    }

    public static Configuration config;

    public static void initProperties(FMLPreInitializationEvent event) {
        config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        sync();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ConfigurationNecromancy.class);
    }

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public static void onConfigChanged(net.minecraftforge.fml.client.event.ConfigChangedEvent.OnConfigChangedEvent e) {
        if (ReferenceNecromancy.MOD_ID.equals(e.getModID())) sync();
    }

    public static void sync() {

        RenderSpecialScythe = config.get("special scythes (only for a select number of people)", "Other", true).getBoolean(false);

        rarityNightCrawlers = config.get(Configuration.CATEGORY_GENERAL, "rarityNightcrawlers", 30,
                "Randomly, one in THIS many Zombies will spawn as Nightcrawler instead").getInt();
        rarityIsaacs = config.get(Configuration.CATEGORY_GENERAL, "rarityIsaacs", 30,
                "Randomly, one in THIS many Skeletons will spawn as Isaac instead").getInt();

        String cat = "organ_drops";
        config.setCategoryComment(cat, "Organ drops (brains, hearts, muscles, lungs) from killed mobs. They also respect the doMobLoot gamerule.");
        organDropsEnabled = config.getBoolean("enabled", cat, true, "false = mobs never drop organs at all");
        organDropWhitelist = config.getString("listMode", cat, "blacklist", "blacklist = listed mobs/mods do NOT drop organs; whitelist = ONLY listed mobs/mods drop organs",
                new String[]{"blacklist", "whitelist"}).trim().equalsIgnoreCase("whitelist");
        organDropEntities.clear();
        for (String s : config.getStringList("entities", cat, new String[0], "Entity ids, e.g. minecraft:zombie, minecraft:skeleton"))
            if (!s.trim().isEmpty()) organDropEntities.add(s.trim().toLowerCase(java.util.Locale.ROOT));
        organDropModIds.clear();
        for (String s : config.getStringList("modIds", cat, new String[0], "Whole mods by mod id, e.g. minecraft, mutantbeasts"))
            if (!s.trim().isEmpty()) organDropModIds.add(s.trim().toLowerCase(java.util.Locale.ROOT));

        if (rarityNightCrawlers < 1) rarityNightCrawlers = 1;
        if (rarityIsaacs < 1) rarityIsaacs = 1;

        if (config.hasChanged()) {
            config.save();
        }
    }
}
