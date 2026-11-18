package com.electrifiedded.necromancy.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** World-global count of living minions per owner UUID (works while the owner is offline). */
public class MinionCounter extends WorldSavedData {

    private static final String NAME = "necromancy_minions";
    private final Map<UUID, Integer> counts = new HashMap<>();

    public MinionCounter() {
        this(NAME);
    }

    public MinionCounter(String name) {
        super(name);
    }

    public static MinionCounter get(World world) {
        MapStorage storage = world.getMapStorage();
        MinionCounter data = (MinionCounter) storage.getOrLoadData(MinionCounter.class, NAME);
        if (data == null) {
            data = new MinionCounter();
            storage.setData(NAME, data);
        }
        return data;
    }

    public int count(UUID owner) {
        return owner == null ? 0 : counts.getOrDefault(owner, 0);
    }

    public void add(UUID owner, int delta) {
        if (owner == null) return;
        int v = Math.max(0, count(owner) + delta);
        if (v == 0) counts.remove(owner); else counts.put(owner, v);
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        counts.clear();
        for (String key : nbt.getKeySet()) {
            try {
                counts.put(UUID.fromString(key), nbt.getInteger(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        counts.forEach((k, v) -> nbt.setInteger(k.toString(), v));
        return nbt;
    }
}
