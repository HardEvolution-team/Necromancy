package com.electrifiedded.necromancy.entity;

import net.minecraft.entity.player.EntityPlayer;

/**
 * Hook into an optional worker mod (Helpful Villagers). Set by reflection only when that mod is loaded, so
 * Necromancy itself never links against it.
 */
public interface WorkerBridge {

    /** Turns the minion into its working form. */
    void toWorker(EntityMinion minion, @javax.annotation.Nullable EntityPlayer owner);

    boolean isWorker(net.minecraft.entity.Entity e);

    /** Calls a worker back into a minion. */
    void toMinion(net.minecraft.entity.Entity worker, @javax.annotation.Nullable EntityPlayer owner);

    /** Client side setup (renderers); called from preInit on the client. */
    default void clientPreInit() {}
}
