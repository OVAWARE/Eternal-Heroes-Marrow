package dev.ascendant.core;

import dev.ascendant.Ascendant;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * A playable form. What it can do lives in its {@link Ability}s, how it gets about in its {@link FlightProfile}, and everything
 * else the server has to do for it in its {@link HeroLogic}. What it looks like is a {@code HeroLook}, on the client. Adding one
 * means a folder under {@code hero}, a line in {@link Heroes} and a line in {@code HeroLooks}.
 */
public record Hero(String id, int primary, int secondary, FlightProfile flight, List<Ability> abilities,
                   int[] keys, List<Strike> combo,
                   LockProfile lock, float maxEnergy, float energyRegen, float bonusHealth, float punchDamage, HeroLogic logic) {
    /** Somebody with nothing more to them than their abilities. */
    public Hero(String id, int primary, int secondary, FlightProfile flight, List<Ability> abilities, int[] keys, List<Strike> combo,
                LockProfile lock, float maxEnergy, float energyRegen, float bonusHealth, float punchDamage) {
        this(id, primary, secondary, flight, abilities, keys, combo, lock, maxEnergy, energyRegen, bonusHealth, punchDamage, HeroLogic.PLAIN);
    }

    /** Key index meaning "no key of its own": the ability is cast by fusing two others. */
    public static final int FUSED = -1;
    public static final int KEY_ULTIMATE = 3, KEY_GRAB = 4;

    public MutableComponent displayName() {
        return Component.translatable("hero.ascendant." + id);
    }

    public MutableComponent epithet() {
        return Component.translatable("hero.ascendant." + id + ".epithet");
    }

    public Identifier suitTexture() {
        return Ascendant.id("textures/hero/" + id + "/suit.png");
    }

    public Ability ability(int slot) {
        return slot >= 0 && slot < abilities.size() ? abilities.get(slot) : null;
    }

    public int slotOf(Ability ability) {
        return abilities.indexOf(ability);
    }
}
