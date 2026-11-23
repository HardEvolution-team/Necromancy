package com.electrifiedded.necromancy.compat.mutants;

import com.electrifiedded.necromancy.api.BodyPartLocation;
import com.electrifiedded.necromancy.api.WorkTraits;

/**
 * Work buffs of mutant parts for a minion working as a villager: far above the vanilla mobs' (the stitched
 * mutant is a pet worth the effort). Each arm counts separately.
 */
final class MutantTraits {

    private MutantTraits() {}

    static WorkTraits get(String mob, BodyPartLocation loc) {
        boolean arm = loc == BodyPartLocation.ArmLeft || loc == BodyPartLocation.ArmRight;
        WorkTraits t = new WorkTraits();
        switch (loc) {
            case Head: t.nightWork().fortune(1); break;
            case Torso: t.health(30).toolWear(0.6F); break;
            case Legs: t.move(1.3F).health(10); break;
            default:
        }
        if (arm) t.dig(1.45F).health(6);
        switch (mob) {
            case MutantCompat.ZOMBIE:
                if (loc == BodyPartLocation.Torso) t.health(50);
                if (arm) t.dig(1.6F);
                break;
            case MutantCompat.SKELETON:
                if (loc == BodyPartLocation.Legs) t.move(1.5F);
                if (arm) t.toolWear(0.8F);
                break;
            case MutantCompat.ENDERMAN:
                if (loc == BodyPartLocation.Head) t.fortune(2);
                if (loc == BodyPartLocation.Legs) t.move(1.45F);
                break;
            case MutantCompat.CREEPER:
                if (loc == BodyPartLocation.Torso) t.fireProof();
                break;
            default:
        }
        return t;
    }
}
