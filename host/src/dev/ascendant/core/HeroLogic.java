package dev.ascendant.core;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.Vec3;

/**
 * Everything about a hero that isn't an ability, a combo or a number: what the server does for them, and when. Each hero has
 * one of these next to their abilities, and the core never needs to know whose it is asking. Everything has a default.
 */
public interface HeroLogic {
    /** For heroes with nothing out of the ordinary about them. */
    HeroLogic PLAIN = new HeroLogic() {};

    /**
     * What becoming them does to a body.
     *
     * @param speed  walking speed, on top of normal
     * @param step   how much more than half a block they can step up
     * @param mining block breaking speed
     * @param scale  height; only while they are wearing the costume
     */
    record Body(double speed, double step, double mining, double scale) {
        public static final Body DEFAULT = new Body(0.25, 0.4, 0, 0);

        public Body scaled(double by) { return new Body(speed, step, mining, by); }
    }

    default Body body() { return Body.DEFAULT; }

    /** Somebody has just become them, with the whole transformation. */
    default void arrive(ServerPlayer p, HeroData d) {}
    default SoundEvent arrival() { return ModRegistry.S_TRANSFORM.get(); }
    /** They are about to stop being them, or have left the game. */
    default void leave(ServerPlayer p, HeroData d) {}

    /** @param previous where they were a tick ago */
    default void tick(ServerPlayer p, HeroData d, Vec3 previous) {}
    /** How much faster than usual energy is coming back. */
    default float regen(ServerPlayer p, HeroData d) { return 1; }

    /** How they move just now, for anybody that changes for. Asked on both sides. */
    default FlightProfile flight(Hero hero, HeroData d) { return hero.flight(); }
    /** They went from one way of moving to another. */
    default void moved(ServerPlayer p, HeroData d, FlightMode old, FlightMode now) {}

    /** A mouse button, with no power in use to claim it. @return whether that was all it was for */
    default boolean click(ServerPlayer p, HeroData d, boolean right) { return false; }
    /** Whether right click with empty hands is something of theirs rather than the block in front of them. Asked by the client. */
    default boolean rightClicks() { return false; }

    /** The string of blows they have at the moment, for anybody it changes for. Asked on both sides. */
    default java.util.List<Strike> combo(Hero hero, HeroData d) { return hero.combo(); }

    /** A blow of their combo has been thrown. */
    default void swing(ServerPlayer p, HeroData d, Strike strike) {}
    /** What their bare hands count as. */
    default ResourceKey<DamageType> fists(Strike strike) { return Combat.IMPACT; }
    default float punchPitch() { return 1.12f; }
    /** Whatever makes everything they do hit harder. */
    default float power(HeroData d) { return 1; }

    /** Something is about to hurt them: cancel it, or change how much. Never asked about what can't be stopped. */
    default void hurt(dev.ascendant.core.Damage event, ServerPlayer p, HeroData d) {}

    /** Whether anybody they carry is spared being dragged along the ground and hit on the way. */
    default boolean carriesGently() { return false; }

    /** The roll some of them share: nothing touches them while it lasts, short of karma. */
    static void rolled(dev.ascendant.core.Damage event, HeroData d) {
        if (d.dodge > 0 && !event.getSource().is(Combat.KARMA)) event.setCanceled(true);
    }
}
