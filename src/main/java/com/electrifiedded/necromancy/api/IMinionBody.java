package com.electrifiedded.necromancy.api;

/**
 * An entity rendered from Necromancy body parts (the minion itself, its working form under Helpful
 * Villagers, the altar preview). The model only needs these to put the creature together.
 */
public interface IMinionBody {

    /** Mob names of head, torso, left arm, right arm, legs (see {@link BodyPartLocation}). */
    String[] getBodyPartsNames();

    /** Ticks left of the melee swing animation (0 when idle). */
    default int getAttackTimer() {
        return 0;
    }

    /** Pose flags of mutant powers (bit 1: aiming the crossbow), synced to the client. */
    default int getMutantFlags() {
        return 0;
    }

    default boolean getSaddled() {
        return false;
    }
}
