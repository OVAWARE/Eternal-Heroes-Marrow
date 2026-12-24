package dev.ascendant.hero.limitless;

import dev.ascendant.core.*;
import dev.ascendant.entity.BlueOrb;
import dev.ascendant.entity.DomainEntity;
import dev.ascendant.entity.PurpleOrb;
import dev.ascendant.entity.RedOrb;
import dev.ascendant.net.Net;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class LimitlessAbilities {
    public static final int RED_FULL = 24;
    private static final double BLUE_NEAR = 2.5, BLUE_FAR = 28;
    /** Hollow Purple timeline, in ticks. The client animation and FX read the same numbers. */
    public static final int PURPLE_MERGE = 26;
    public static final int PURPLE_FIRE = 42;
    public static final int DOMAIN_OPEN = 34;

    /** Attraction. The orb follows your aim while held and implodes on release. */
    public static final Ability BLUE = new Ability("blue", 60, 10) {
        @Override public Ability fuse(Ability other) { return other == RED ? HOLLOW_PURPLE : null; }
        @Override public int maxTicks() { return 120; }
        @Override public int minTicks() { return 14; }
        @Override public boolean sustained() { return true; }
        @Override public float drain() { return 0.55f; }
        @Override public boolean clicks(boolean right) { return true; }

        /** Left sends it further out, right brings it in, for as long as the button is down. */
        @Override
        public void click(Context c, int t, boolean right) { shift(c, right ? -1.2 : 1.2); }

        private void shift(Context c, double by) {
            HeroData d = c.data();
            if (d.summoned == null) return;
            double now = d.summoned.position().distanceTo(c.player().getEyePosition());
            // Coming in starts from where it is, not from wherever it was headed before something got in the way.
            if (d.reach == 0 || by < 0) d.reach = d.reach == 0 ? now : Math.min(d.reach, now + 1.5);
            d.reach = Math.clamp(d.reach + by, BLUE_NEAR, BLUE_FAR);
        }

        @Override
        public void start(Context c) {
            BlueOrb orb = new BlueOrb(ModRegistry.BLUE.get(), c.level());
            orb.setOwner(c.player());
            Vec3 look = c.player().getLookAngle();
            orb.setPos(c.player().getEyePosition().add(look.scale(2.2)));
            c.level().addFreshEntity(orb);
            c.data().summoned = orb;
        }

        @Override
        public void tick(Context c, int t) {
            if (!(c.data().summoned instanceof BlueOrb orb)) return;
            var player = c.player();
            Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
            boolean[] mouse = c.data().mouse;
            if (mouse[0] != mouse[1]) shift(c, mouse[1] ? -0.8 : 0.8);
            double reach = c.data().reach > 0 ? c.data().reach : Math.min(16, 5 + t * 0.8);
            HitResult hit = Combat.clip(player, eye, eye.add(look.scale(reach + 1.5)));
            double d = Math.max(2.5, Math.min(reach, hit.getLocation().distanceTo(eye) - 1.5));
            orb.steer(eye.add(look.scale(d)));
        }

        @Override
        public void end(Context c, int t) {
            if (c.data().summoned instanceof BlueOrb orb) orb.implode();
        }
    };

    /** Repulsion. Charge at the fingertip, then let go. */
    public static final Ability RED = new Ability("red", 80, 18) {
        @Override public Ability fuse(Ability other) { return other == BLUE ? HOLLOW_PURPLE : null; }
        @Override public int maxTicks() { return 100; }
        @Override public int minTicks() { return 9; }
        @Override public boolean sustained() { return true; }
        @Override public boolean clicks(boolean right) { return true; }

        /** Left splits it into three. Right lets it off where he stands, pushing everything away. */
        @Override
        public void click(Context c, int t, boolean right) {
            c.data().variant = right ? 2 : 1;
            c.data().releaseQueued = true;
        }

        private void fire(Context c, Vec3 dir, float charge, float share) {
            RedOrb orb = new RedOrb(ModRegistry.RED.get(), c.level());
            orb.setOwner(c.player());
            orb.setCharge(charge);
            orb.share = share;
            orb.setPos(c.player().getEyePosition().add(dir.scale(1.2)));
            orb.setDeltaMovement(dir.scale(1.8 + charge * 0.9));
            c.level().addFreshEntity(orb);
        }

        @Override
        public void start(Context c) {
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_RED_CHARGE.get(), c.player().getSoundSource(), 0.9f, 1);
        }

        @Override
        public void end(Context c, int t) {
            var player = c.player();
            float charge = Math.min(1, t / (float) RED_FULL);
            Vec3 look = player.getLookAngle();
            if (c.data().variant == 2) {
                Vec3 centre = player.position().add(0, 1, 0);
                Net.anim(player, "red_repel");
                Combat.shockwave(player, centre, 5 + 5 * charge, 8 + 10 * charge, 1.3 + 1.3 * charge);
                Net.fx(c.level(), Fx.RED_REPEL, centre, look, 0.5f + 0.5f * charge, player);
                c.level().playSound(null, player.blockPosition(), ModRegistry.S_RED_BLAST.get(), player.getSoundSource(), 1.6f, 1.25f - 0.2f * charge);
                return;
            }
            if (c.data().variant == 1) {
                Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
                for (int i = -1; i <= 1; i++) fire(c, look.add(side.scale(i * 0.22)).normalize(), charge * 0.4f, 0.55f);
            } else fire(c, look, charge, 1);
            Net.anim(player, "red_fire");
            c.level().playSound(null, player.blockPosition(), ModRegistry.S_RED_FIRE.get(), player.getSoundSource(), 1.3f, 1.1f - 0.2f * charge);
        }
    };

    public static final Ability INFINITY = new Ability("infinity", 10, 0) {
        @Override public boolean isToggledOn(HeroData data) { return data.infinity; }

        @Override
        public void start(Context c) {
            c.data().infinity = !c.data().infinity;
            if (c.data().infinity) Net.anim(c.player(), "infinity");
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_INFINITY_ON.get(), c.player().getSoundSource(), 0.7f, c.data().infinity ? 1 : 0.7f);
        }
    };

    /** Blue and Red, collided: hold both. Letting either go before they merge loses it. */
    public static final Ability HOLLOW_PURPLE = new Ability("hollow_purple", 400, 45) {
        @Override public int maxTicks() { return 54; }
        @Override public boolean roots() { return true; }
        @Override public boolean sustained() { return true; }
        @Override public boolean fusedFrom(Ability part) { return part == BLUE || part == RED; }
        @Override public boolean canRelease(int t) { return t < PURPLE_MERGE; }
        @Override public int cooldownAfter(int t) { return t <= PURPLE_FIRE ? 30 : cooldown(); }

        @Override
        public void end(Context c, int t) {
            if (t > PURPLE_FIRE) return;
            c.data().energy += cost() * 0.7f;
            Net.anim(c.player(), "purple_fizzle");
            Vec3 at = c.player().getEyePosition().add(c.player().getLookAngle().scale(1.3)).add(0, -0.3, 0);
            Net.fx(c.level(), Fx.PURPLE_FIZZLE, at, c.player().getLookAngle(), 1, c.player());
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_INFINITY_BLOCK.get(), c.player().getSoundSource(), 1f, 0.6f);
        }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "hollow_purple");
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_PURPLE_CAST.get(), c.player().getSoundSource(), 1.6f, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != PURPLE_FIRE) return;
            var player = c.player();
            Vec3 look = player.getLookAngle();
            PurpleOrb orb = new PurpleOrb(ModRegistry.PURPLE.get(), c.level());
            orb.setOwner(player);
            orb.setPos(player.getEyePosition().add(look.scale(2.4)));
            orb.setDeltaMovement(look.scale(1.5));
            c.level().addFreshEntity(orb);
            Net.fx(c.level(), Fx.PURPLE_LAUNCH, orb.position(), look, 1, player);
            c.level().playSound(null, player.blockPosition(), ModRegistry.S_PURPLE_FIRE.get(), player.getSoundSource(), 3, 1);
        }
    };

    /** Domain Expansion: Infinite Void. */
    public static final Ability DOMAIN_EXPANSION = new Ability("domain_expansion", 900, 60) {
        @Override public int maxTicks() { return 48; }
        @Override public boolean roots() { return true; }
        @Override public boolean opensDomain() { return true; }

        @Override
        public void start(Context c) {
            Net.anim(c.player(), "domain_expansion");
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_DOMAIN_CAST.get(), c.player().getSoundSource(), 2, 1);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != DOMAIN_OPEN) return;
            DomainEntity domain = new DomainEntity(ModRegistry.DOMAIN.get(), c.level());
            domain.setOwner(c.player());
            domain.setPos(c.player().position());
            domain.setYRot(c.player().getYRot());
            c.level().addFreshEntity(domain);
            c.level().playSound(null, c.player().blockPosition(), ModRegistry.S_DOMAIN_OPEN.get(), c.player().getSoundSource(), 3, 1);
        }
    };

    private LimitlessAbilities() {}
}
