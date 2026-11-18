package com.electrifiedded.necromancy.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Locale;

/**
 * Per-player minion settings. Stored in the player's PERSISTED forge data so it survives death/respawn
 * (plain getEntityData() is wiped on respawn) and in its own sub-compound so player names can't collide
 * with other keys.
 */
public final class MinionSettings {

    public enum Relation { NEUTRAL, FRIEND, ENEMY }

    private static final String ROOT = "necromancy";

    private MinionSettings() {
    }

    private static NBTTagCompound root(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        }
        NBTTagCompound tag = persisted.getCompoundTag(ROOT);
        if (!persisted.hasKey(ROOT)) {
            persisted.setTag(ROOT, tag);
        }
        return tag;
    }

    public static boolean isAggressive(EntityPlayer owner) {
        return root(owner).getBoolean("aggressive");
    }

    public static void setAggressive(EntityPlayer owner, boolean aggressive) {
        root(owner).setBoolean("aggressive", aggressive);
    }

    public static Relation getRelation(EntityPlayer owner, String otherName) {
        String r = root(owner).getCompoundTag("relations").getString(otherName.toLowerCase(Locale.ROOT));
        return switch (r) {
            case "friend" -> Relation.FRIEND;
            case "enemy" -> Relation.ENEMY;
            default -> Relation.NEUTRAL;
        };
    }

    public static void setRelation(EntityPlayer owner, String otherName, Relation relation) {
        NBTTagCompound root = root(owner);
        NBTTagCompound rel = root.getCompoundTag("relations");
        String key = otherName.toLowerCase(Locale.ROOT);
        if (relation == Relation.NEUTRAL) {
            rel.removeTag(key);
        } else {
            rel.setString(key, relation.name().toLowerCase(Locale.ROOT));
        }
        root.setTag("relations", rel);
    }
}
