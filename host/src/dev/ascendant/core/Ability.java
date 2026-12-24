package dev.ascendant.core;

import dev.ascendant.Ascendant;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-side ability logic. An ability starts on key press, ticks while active and ends either on its own
 * ({@link #maxTicks()}) or, for sustained abilities, when the key is released.
 */
public abstract class Ability {
    private final String id;
    private final int cooldown;
    private final float cost;

    protected Ability(String id, int cooldown, float cost) {
        this.id = id;
        this.cooldown = cooldown;
        this.cost = cost;
    }

    public record Context(ServerPlayer player, HeroData data, ServerLevel level) {}

    public final String id() { return id; }
    public final int cooldown() { return cooldown; }
    public final float cost() { return cost; }

    /** Hard limit on the active phase. 0 means the ability is instantaneous. */
    public int maxTicks() { return 0; }
    /** Releasing the key before this many ticks keeps the ability running until it is reached. */
    public int minTicks() { return 0; }
    /** Whether letting go at this point ends the ability now. */
    public boolean canRelease(int ticks) { return ticks >= minTicks(); }
    /** As above, for abilities that can't be let go of just anywhere. */
    public boolean canRelease(HeroData data, int ticks) { return canRelease(ticks); }
    /** Cooldown to charge after running for {@code ticks}. */
    public int cooldownAfter(int ticks) { return cooldown; }
    /** As above, for abilities whose cooldown depends on what they led to. */
    public int cooldownAfter(HeroData data, int ticks) { return cooldownAfter(ticks); }
    /** Conditions beyond energy and cooldown. */
    public boolean ready(HeroData data) { return true; }
    /** Whether there is room for it here. Refusing costs nothing, and says why. */
    public boolean possible(ServerPlayer player) { return true; }
    /** Pressing {@code other}'s key while this is active turns both into the returned ability. */
    public Ability fuse(Ability other) { return null; }
    /** True if this ability needs {@code part} to stay held. */
    public boolean fusedFrom(Ability part) { return false; }
    /** Whether the hero can do this with someone in their grip. */
    public boolean whileHolding() { return true; }
    /** True if releasing the key ends the ability. */
    public boolean sustained() { return false; }
    /** Energy drained each active tick; running dry ends the ability. */
    public float drain() { return 0; }
    /** Domain expansions: what someone caught in one may still answer with. */
    public boolean opensDomain() { return false; }
    /** Rooted abilities hold the caster in place while active. */
    public boolean roots() { return false; }
    /** Toggles show as "on" in the HUD. */
    public boolean isToggledOn(HeroData data) { return false; }

    /** Whether the left or right mouse button does something of its own while this is active. */
    public boolean clicks(boolean right) { return false; }
    /** Another ability's key that changes this one while both are held, as an index into the key bindings, or -1. Only for the prompt on screen. */
    public int alongside() { return -1; }
    /** A click while this is active. For buttons that are held down, see {@link HeroData#mouse}. */
    public void click(Context c, int t, boolean right) {}

    public void start(Context c) {}
    public void tick(Context c, int t) {}
    /** @param t how many ticks the ability was active */
    public void end(Context c, int t) {}

    public MutableComponent displayName() {
        return Component.translatable("ability.ascendant." + id);
    }

    public MutableComponent description() {
        return Component.translatable("ability.ascendant." + id + ".desc");
    }

    public Identifier icon() {
        return Ascendant.id("textures/gui/ability/" + id + ".png");
    }
}
