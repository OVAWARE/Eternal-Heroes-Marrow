package dev.ascendant.core;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Spoken lines. Each has its own sound event, a caption that pops up on screen, and a matching file name players can
 * drop their own recording in as (see {@code VoiceClips}).
 */
public enum Voice {
    WATCH_AND_LEARN(true), JARONA(true), JUST_KIDDING(true), LAST_JARONA(true), JA_ORANGE(true), LEND_ME_YOUR_POWER(true),
    POWERS_COMBINED(true), OMEGA_FLOWERY(true), PRISM_BLOW(true), TAKE_THAT(true), ONE_MORE_FOR_THE_FANS(true), HOO(false), HUH(false),
    CHAOS_CHAOS(true), I_CAN_DO_ANYTHING(true), METAMORPHOSIS(true), FINAL_CHAOS(true), UEE_HEE(false),
    HEYA(true), NOPE(true), SHORTCUT(true), GRAVITY(true), BAD_TIME(true), THAT_ALL(true);

    /** Grunts have no caption. */
    public final boolean caption;
    public final Supplier<SoundEvent> sound;

    Voice(boolean caption) {
        this.caption = caption;
        sound = ModRegistry.sound("voice." + id());
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public MutableComponent text() { return Component.translatable("voice.ascendant." + id()); }

    public static Voice byId(int id) { return values()[Math.floorMod(id, values().length)]; }
    public static void bootstrap() {}
}
