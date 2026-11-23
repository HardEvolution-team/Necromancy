package com.electrifiedded.necromancy.api;

import java.util.HashMap;
import java.util.Map;

/**
 * Work buffs and debuffs of the Necromancy mobs, per body part. Head: senses and habits (fortune, night
 * shift, sunlight); torso: toughness (health, tool care, fire/water); arms: work speed; legs: walking.
 */
public final class DefaultWorkTraits {

    private static final Map<String, WorkTraits> TABLE = new HashMap<>();

    private DefaultWorkTraits() {}

    private static void put(String mob, BodyPartLocation loc, WorkTraits t) {
        TABLE.put(mob + "|" + loc, t);
    }

    static {
        BodyPartLocation H = BodyPartLocation.Head, T = BodyPartLocation.Torso, A = BodyPartLocation.ArmLeft, L = BodyPartLocation.Legs;
        // zombie: tireless, strong but slow, rots in the sun
        put("Zombie", H, new WorkTraits().nightWork().burnsInSun());
        put("Zombie", T, new WorkTraits().health(4));
        put("Zombie", A, new WorkTraits().dig(1.15F));
        put("Zombie", L, new WorkTraits().move(0.85F));
        // skeleton: light and quick, brittle grip
        put("Skeleton", H, new WorkTraits().nightWork().burnsInSun());
        put("Skeleton", T, new WorkTraits().health(-2));
        put("Skeleton", A, new WorkTraits().dig(0.9F).toolWear(0.85F));
        put("Skeleton", L, new WorkTraits().move(1.15F));
        // pig zombie: nether-born
        put("Pig Zombie", H, new WorkTraits().nightWork());
        put("Pig Zombie", T, new WorkTraits().fireProof().health(2));
        put("Pig Zombie", A, new WorkTraits().dig(1.1F));
        put("Pig Zombie", L, new WorkTraits().move(0.9F));
        // creeper: jittery hands, careful feet
        put("Creeper", H, new WorkTraits().fortune(-1));
        put("Creeper", T, new WorkTraits().toolWear(0.8F));
        put("Creeper", L, new WorkTraits().move(1.05F));
        // spiders: eight eyes find every ore, fast legs, no hands
        put("Spider", H, new WorkTraits().fortune(1).nightWork());
        put("Spider", T, new WorkTraits().health(2));
        put("Spider", L, new WorkTraits().move(1.3F));
        put("CaveSpider", H, new WorkTraits().fortune(1).nightWork());
        put("CaveSpider", T, new WorkTraits().health(-2));
        put("CaveSpider", L, new WorkTraits().move(1.35F));
        // enderman: long strong arms, clumsy with water
        put("Enderman", H, new WorkTraits().nightWork().fortune(-1));
        put("Enderman", T, new WorkTraits().health(4));
        put("Enderman", A, new WorkTraits().dig(1.35F));
        put("Enderman", L, new WorkTraits().move(1.2F));
        // iron golem: a work horse, slow
        put("IronGolem", H, new WorkTraits().fortune(-1));
        put("IronGolem", T, new WorkTraits().health(10).toolWear(0.7F));
        put("IronGolem", A, new WorkTraits().dig(1.6F));
        put("IronGolem", L, new WorkTraits().move(0.75F));
        // villager: knows the trade, careful with tools
        put("Villager", H, new WorkTraits().fortune(1));
        put("Villager", T, new WorkTraits().toolWear(0.8F));
        put("Villager", A, new WorkTraits().dig(1.05F));
        // witch: brews her luck, potion-proof
        put("Witch", H, new WorkTraits().fortune(1).nightWork());
        put("Witch", T, new WorkTraits().fireProof().health(-2));
        put("Witch", A, new WorkTraits().toolWear(0.75F).dig(0.9F));
        // farm animals: weak hooves and wings
        put("Pig", H, new WorkTraits().fortune(1));
        put("Pig", T, new WorkTraits().health(2));
        put("Pig", A, new WorkTraits().dig(0.7F));
        put("Pig", L, new WorkTraits().move(0.9F));
        put("Cow", H, new WorkTraits().dig(0.95F));
        put("Cow", T, new WorkTraits().health(4).toolWear(0.9F));
        put("Cow", A, new WorkTraits().dig(0.75F));
        put("Cow", L, new WorkTraits().move(0.85F));
        put("Sheep", H, new WorkTraits().fortune(-1));
        put("Sheep", T, new WorkTraits().health(2));
        put("Sheep", A, new WorkTraits().dig(0.7F));
        put("Sheep", L, new WorkTraits().move(0.95F));
        put("Chicken", H, new WorkTraits().fortune(-1));
        put("Chicken", T, new WorkTraits().health(-4));
        put("Chicken", A, new WorkTraits().dig(0.55F));
        put("Chicken", L, new WorkTraits().move(1.2F));
        put("Wolf", H, new WorkTraits().fortune(1));
        put("Wolf", A, new WorkTraits().dig(0.8F));
        put("Wolf", L, new WorkTraits().move(1.25F));
        // squid: tentacles grip well under water, flop on land
        put("Squid", H, new WorkTraits().waterBreathing());
        put("Squid", T, new WorkTraits().waterBreathing());
        put("Squid", A, new WorkTraits().dig(0.85F).toolWear(0.9F));
        put("Squid", L, new WorkTraits().move(0.6F));
        // Isaac: cries a lot, lucky
        put("Isaac", H, new WorkTraits().fortune(2).dig(0.8F));
        put("Isaac", T, new WorkTraits().health(-4));
        put("Isaac", A, new WorkTraits().dig(0.8F));
        put("Isaac", L, new WorkTraits().move(1.1F));
    }

    public static WorkTraits get(String mob, BodyPartLocation location) {
        BodyPartLocation key = location == BodyPartLocation.ArmRight ? BodyPartLocation.ArmLeft : location;
        WorkTraits t = TABLE.get(mob + "|" + key);
        if (t == null) return WorkTraits.NONE;
        if (key == BodyPartLocation.ArmLeft) {
            // the table lists both arms together: each arm counts half of the speed change
            WorkTraits half = new WorkTraits();
            half.dig = (float) Math.sqrt(t.dig);
            half.toolWear = (float) Math.sqrt(t.toolWear);
            return half;
        }
        return t;
    }
}
