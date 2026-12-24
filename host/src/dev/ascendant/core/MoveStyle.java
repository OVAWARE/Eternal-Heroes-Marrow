package dev.ascendant.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Set;

/**
 * One way of getting about, shared by everybody who gets about that way: which {@link FlightMode}s it uses, and the physics
 * behind them. The keys that drive it are registered for it in {@code FlightControls}; the numbers come from whoever is
 * moving, in their {@link FlightProfile}. Another mod can bring its own.
 *
 * @param modes  all the server will believe from somebody who moves like this
 * @param evades whether two quick taps to the side are a sidestep, given what they are doing at the time
 * @param travel the physics, run in place of vanilla's
 */
public record MoveStyle(String id, Set<FlightMode> modes, Evades evades, Travel travel) {
    @FunctionalInterface
    public interface Evades { boolean during(FlightMode mode); }

    /** Runs on both sides. Only the local player has anything to move. @return whether vanilla's own movement is to be skipped */
    @FunctionalInterface
    public interface Travel { boolean go(Player player, HeroData data, Vec3 input); }

    /** On their own two feet, like anybody else, only better at getting out of the way. */
    public static final MoveStyle WALK = new MoveStyle("walk", Set.of(), m -> true, (p, d, in) -> {
        if (p.isLocalPlayer() && !p.getAbilities().flying) HeroFlight.slip(p, 1);
        return false;
    });
    /** Floating, and flying flat out. */
    public static final MoveStyle FLY = new MoveStyle("fly", EnumSet.of(FlightMode.HOVER, FlightMode.BOOST), FlightMode::airborne, HeroFlight::fly);
    /** Never leaves the ground, and never slows down for it: {@link SpeedRun}. */
    public static final MoveStyle RUN = new MoveStyle("run", EnumSet.of(FlightMode.RUN), m -> m == FlightMode.RUN, (p, d, in) -> {
        if (d.flight != FlightMode.RUN && !SpeedRun.phasing(p, d)) return false;
        p.resetFallDistance();
        if (p.isLocalPlayer()) SpeedRun.travel(p, d, in);
        return true;
    });
    /** One enormous jump after another: {@link dev.ascendant.core.Leap}. */
    public static final MoveStyle LEAP = new MoveStyle("leap", EnumSet.of(FlightMode.LEAP), m -> false, (p, d, in) -> {
        if (d.flight != FlightMode.LEAP) return false;
        p.resetFallDistance();
        if (p.isLocalPlayer()) Leap.travel(p, in);
        return true;
    });
    /** Short jumps through no distance at all, off nothing: {@link Skip}. */
    public static final MoveStyle SKIP = new MoveStyle("skip", EnumSet.of(FlightMode.LEAP), m -> m == FlightMode.NONE, (p, d, in) -> {
        if (d.flight != FlightMode.LEAP) return WALK.travel().go(p, d, in);
        p.resetFallDistance();
        if (p.isLocalPlayer()) Skip.travel(p, in);
        return true;
    });
    /** On the end of a thread: {@link Swing}. */
    public static final MoveStyle SWING = new MoveStyle("swing", EnumSet.of(FlightMode.SWING, FlightMode.SOAR, FlightMode.CLING), m -> false, (p, d, in) -> {
        if (!d.flight.woven()) return false;
        p.resetFallDistance();
        if (p.isLocalPlayer()) Swing.travel(p, d.flight, in);
        return true;
    });

    public boolean allows(FlightMode mode) { return mode == FlightMode.NONE || modes.contains(mode); }

    public boolean flies() { return modes.contains(FlightMode.HOVER); }
}
