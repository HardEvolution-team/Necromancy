package com.electrifiedded.necromancy.api;

import net.minecraft.entity.Entity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * One-shot attack animations of a stitched creature (melee blow, ground slam, roar, crossbow volley...).
 * The server starts one with {@link #send} (an entity status byte), the client keeps when it started and the
 * body part models read {@link #id} and {@link #tick} while rendering. Only one runs at a time; a plain melee
 * blow never cuts a power animation short.
 */
public final class MinionAnim {

    public static final int NONE = 0, MELEE = 1, SLAM = 2, LEAP = 3, LAND = 4, ROAR = 5, VOLLEY = 6, BLINK = 7,
            SCREAM = 8, POUNCE = 9, BLAST = 10;

    /** Length in ticks of each animation. */
    private static final int[] LENGTH = {0, 14, 24, 30, 14, 50, 30, 12, 40, 22, 14};

    /** Entity status bytes {@code BASE + id} (vanilla uses up to 37). */
    public static final int BASE = 60;

    private static final Map<Entity, int[]> ACTIVE = new WeakHashMap<>();

    /** Partial tick of the frame being rendered (set by the minion model). */
    public static float partial;

    /** Set while the minion model measures parts in their rest pose: no animation then. */
    public static boolean restPose;

    /** Test only (/minion anim ... tick, single player): animations stand still at that tick; -1 = off. */
    public static float freeze = -1;

    private MinionAnim() {}

    public static int length(int id) {
        return id > 0 && id < LENGTH.length ? LENGTH[id] : 0;
    }

    /** Server: plays that animation on every client tracking the entity. */
    public static void send(Entity e, int id) {
        if (!e.world.isRemote) e.world.setEntityState(e, (byte) (BASE + id));
    }

    /** Client: an entity status byte; true when it was one of ours. */
    public static boolean handle(Entity e, byte state) {
        int id = state - BASE;
        if (id <= 0 || id >= LENGTH.length) return false;
        start(e, id);
        return true;
    }

    public static void start(Entity e, int id) {
        if (id == MELEE) {
            int cur = id(e);
            if (cur != NONE && cur != MELEE) return;
        }
        ACTIVE.put(e, new int[]{id, e.ticksExisted});
    }

    /** The running animation, or {@link #NONE}. */
    public static int id(Entity e) {
        int[] a = ACTIVE.get(e);
        if (a == null) return NONE;
        int age = e.ticksExisted - a[1];
        if (freeze < 0 && (age < 0 || age >= length(a[0]))) {
            ACTIVE.remove(e);
            return NONE;
        }
        return a[0];
    }

    /** World tick the running animation started at (to alternate arms between blows). */
    public static int startTick(Entity e) {
        int[] a = ACTIVE.get(e);
        return a == null ? 0 : a[1];
    }

    /** Ticks since the running animation started, with the frame's partial tick. */
    public static float tick(Entity e) {
        int[] a = ACTIVE.get(e);
        if (freeze >= 0) return freeze;
        return a == null ? 0 : e.ticksExisted - a[1] + partial;
    }
}
