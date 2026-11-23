package com.electrifiedded.necromancy.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What a body part brings to a minion that works as a villager (Helpful Villagers integration): buffs and
 * debuffs. Parts of all five slots are combined with {@link #combine}: factors multiply, bonuses add, flags OR.
 * Addons give their mobs traits by overriding {@link NecroEntityBase#getWorkTraits(BodyPartLocation)}.
 */
public final class WorkTraits {

    /** mining / chopping / harvesting speed factor */
    public float dig = 1.0F;
    /** walking speed factor */
    public float move = 1.0F;
    /** chance a tool wears on use (lower = tools last longer) */
    public float toolWear = 1.0F;
    /** extra fortune levels (negative: clumsy, fewer drops) */
    public int fortune;
    /** extra max health (half hearts) */
    public float health;
    /** works through the night */
    public boolean nightWork;
    /** immune to fire and lava */
    public boolean fireProof;
    /** breathes under water */
    public boolean waterBreathing;
    /** burns in daylight (undead heads without a helmet) */
    public boolean burnsInSun;

    public static final WorkTraits NONE = new WorkTraits();

    public WorkTraits dig(float f) { dig = f; return this; }
    public WorkTraits move(float f) { move = f; return this; }
    public WorkTraits toolWear(float f) { toolWear = f; return this; }
    public WorkTraits fortune(int f) { fortune = f; return this; }
    public WorkTraits health(float h) { health = h; return this; }
    public WorkTraits nightWork() { nightWork = true; return this; }
    public WorkTraits fireProof() { fireProof = true; return this; }
    public WorkTraits waterBreathing() { waterBreathing = true; return this; }
    public WorkTraits burnsInSun() { burnsInSun = true; return this; }

    public static WorkTraits combine(Iterable<WorkTraits> parts) {
        WorkTraits t = new WorkTraits();
        for (WorkTraits p : parts) {
            if (p == null) continue;
            t.dig *= p.dig;
            t.move *= p.move;
            t.toolWear *= p.toolWear;
            t.fortune += p.fortune;
            t.health += p.health;
            t.nightWork |= p.nightWork;
            t.fireProof |= p.fireProof;
            t.waterBreathing |= p.waterBreathing;
            t.burnsInSun |= p.burnsInSun;
        }
        t.dig = clamp(t.dig, 0.25F, 4.0F);
        t.move = clamp(t.move, 0.4F, 2.0F);
        t.toolWear = clamp(t.toolWear, 0.1F, 1.0F);
        t.fortune = Math.max(-3, Math.min(3, t.fortune));
        return t;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Short "+30% dig, -10% speed, night shift" style lines for chat and tooltips. */
    public List<String> describe() {
        List<String> out = new ArrayList<>();
        pct(out, "dig speed", dig);
        pct(out, "walk speed", move);
        if (toolWear < 0.999F) out.add("§atools wear " + Math.round((1 - toolWear) * 100) + "% slower");
        if (fortune != 0) out.add((fortune > 0 ? "§a+" : "§c") + fortune + " fortune");
        if (health != 0) out.add((health > 0 ? "§a+" : "§c") + Math.round(health) + " health");
        if (nightWork) out.add("§anever sleeps: works at night");
        if (fireProof) out.add("§afire and lava proof");
        if (waterBreathing) out.add("§abreathes under water");
        if (burnsInSun) out.add("§cburns in daylight");
        return out;
    }

    private static void pct(List<String> out, String what, float f) {
        int p = Math.round((f - 1) * 100);
        if (p != 0) out.add((p > 0 ? "§a+" : "§c") + p + "% " + what);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "dig=%.2f move=%.2f wear=%.2f fortune=%d hp=%.0f night=%b fire=%b water=%b sun=%b",
                dig, move, toolWear, fortune, health, nightWork, fireProof, waterBreathing, burnsInSun);
    }
}
