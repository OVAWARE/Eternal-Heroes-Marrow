package dev.ascendant.hero.flowery;

import dev.ascendant.core.*;
import dev.ascendant.entity.FriendEntity;
import dev.ascendant.entity.JaronaClone;
import dev.ascendant.entity.ThicketEntity;
import dev.ascendant.net.Net;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Timelines here are shared: client animation, movement and effects read the same numbers. */
public final class FloweryAbilities {
    /** Wind-up of the first Jarona, and of the ones chained onto it. */
    public static final int WINDUP = 9, QUICK_WINDUP = 5;
    public static final int DASH = 7, CHAIN = 3, CHAIN_WINDOW = 20;
    public static final double DASH_SPEED = 2.5;
    public static final int THICKET_RISE = 6;
    public static final int SPLIT = 8, SPLIT_GAP = 7, SPLIT_END = SPLIT + SPLIT_GAP * 4 + 6;
    public static final int MERGE = 46, TRANSFORM = 68, OMEGA_TIME = 900;
    public static final int PRISM_CHARGE = 28, PRISM_RUSH = 15;
    /** Values of {@link HeroData#act}. */
    public static final int ACT_TRANSFORM = 1, ACT_PRISM = 2;

    public static int windup(HeroData d) { return d.chain == 0 ? WINDUP : QUICK_WINDUP; }

    /** A dash through whoever is in the way. The movement itself is the client's; the server watches where it went. */
    public static final Ability MY_JARONA = new Ability("my_jarona", 70, 8) {
        @Override public Ability fuse(Ability other) { return other == THICKET ? FOUR_WAY : null; }
        @Override public int maxTicks() { return WINDUP + DASH + 2; }
        @Override public int cooldownAfter(HeroData d, int t) { return d.chain >= CHAIN ? cooldown() : 2; }
        /** The fake-out, for those who'd rather not sneak. */
        @Override public boolean clicks(boolean right) { return right; }
        @Override public void click(Context c, int t, boolean right) { Flowery.feint(c.player()); }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            d.chainWindow = CHAIN_WINDOW;
            d.refreshed = false;
            d.element = d.omega > 0 ? Math.floorMod(d.cycle++, Friend.COUNT) : -1;
            Net.anim(c.player(), d.chain == 0 ? "jarona_windup" : "jarona_windup_quick");
            Flowery.play(c.player(), ModRegistry.S_JARONA_CHARGE.get(), 0.9f, 1 + d.chain * 0.12f);
            Net.voice(c.player(), d.chain == CHAIN - 1 ? Voice.ONE_MORE_FOR_THE_FANS : Voice.JARONA);
        }

        @Override
        public void tick(Context c, int t) {
            HeroData d = c.data();
            int windup = windup(d);
            if (t == windup) {
                d.dashLeft = DASH + 8;
                d.dashStruck.clear();
                Net.anim(c.player(), "jarona_dash");
                Net.fx(c.level(), Fx.JARONA, c.player().position().add(0, 0.95, 0), c.player().getLookAngle(), 1, c.player(), d.element + 1);
                Flowery.play(c.player(), ModRegistry.S_JARONA_DASH.get(), 1.2f, 1 + d.chain * 0.08f);
            }
            if (t >= windup + DASH + 1) HeroServer.stopAbility(c.player(), d, false);
        }

        @Override
        public void end(Context c, int t) {
            HeroData d = c.data();
            d.chain = d.refreshed ? 1 : d.chain + 1;
            d.chainWindow = d.refreshed ? CHAIN_WINDOW * 2 : CHAIN_WINDOW;
        }
    };

    public static final Ability THICKET = new Ability("thicket_of_thorns", 130, 20) {
        @Override public Ability fuse(Ability other) { return other == MY_JARONA ? FOUR_WAY : null; }
        @Override public int maxTicks() { return 13; }

        @Override
        public void start(Context c) { Net.anim(c.player(), "thicket"); }

        @Override
        public void tick(Context c, int t) {
            if (t != THICKET_RISE) return;
            ThicketEntity e = new ThicketEntity(ModRegistry.THICKET.get(), c.level());
            e.setOwner(c.player());
            e.plant(c.player(), c.data().omega > 0);
            c.level().addFreshEntity(e);
            Flowery.play(c.player(), ModRegistry.S_THICKET.get(), 1.6f, 1);
            Net.voice(c.player(), Voice.HOO);
        }
    };

    /** Four of him, one after another. Untouchable while split. */
    public static final Ability FOUR_WAY = new Ability("four_way_jarona", 260, 32) {
        @Override public int maxTicks() { return SPLIT_END; }
        @Override public boolean roots() { return true; }
        @Override public boolean fusedFrom(Ability part) { return part == MY_JARONA || part == THICKET; }

        @Override
        public void start(Context c) {
            c.data().chain = 0;
            Net.anim(c.player(), "four_way");
            Flowery.play(c.player(), ModRegistry.S_JARONA_CHARGE.get(), 1.1f, 0.8f);
            Net.voice(c.player(), Voice.LAST_JARONA);
        }

        @Override
        public void tick(Context c, int t) {
            if (t != SPLIT) return;
            var player = c.player();
            LivingEntity target = Flowery.target(player, c.data(), 26);
            Vec3 mid = target != null ? target.position().add(0, Math.min(0.2, target.getBbHeight() * 0.1), 0)
                    : player.position().add(player.getLookAngle().multiply(1, player.onGround() ? 0 : 1, 1).scale(8));
            double from = Math.atan2(player.getZ() - mid.z, player.getX() - mid.x);
            Net.fx(c.level(), Fx.SPLIT, player.position().add(0, 0.95, 0), Vec3.ZERO, 1, player);
            for (int i = 0; i < 4; i++) {
                // Opposite sides alternate, so each pass crosses the last.
                double a = from + Math.PI / 4 + new double[]{0, Math.PI, Math.PI / 2, -Math.PI / 2}[i];
                JaronaClone e = new JaronaClone(ModRegistry.CLONE.get(), c.level());
                e.setOwner(player);
                e.aim(target, mid, mid.add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 4 + i * SPLIT_GAP, i, c.data().omega > 0 ? Friend.byId(i + c.data().cycle).ordinal() : -1);
                c.level().addFreshEntity(e);
            }
            c.data().cycle += 4;
        }
    };

    public static final Ability FRIENDS = new Ability("flower_friends", 80, 14) {
        @Override public int cooldownAfter(HeroData d, int t) { return d.omega > 0 ? 200 : cooldown(); }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            Net.anim(c.player(), "friend_call");
            if (d.omega > 0) {
                for (Friend f : Friend.values()) FriendEntity.call(c.player(), d, f, f.ordinal(), true);
                Net.voice(c.player(), Voice.ONE_MORE_FOR_THE_FANS);
            } else {
                Friend f = Friend.byId(d.friendNext);
                FriendEntity.call(c.player(), d, f, -1, false);
                d.friendNext = (f.ordinal() + 1) % Friend.COUNT;
                boolean full = d.petals == Friend.ALL;
                d.petals |= 1 << f.ordinal();
                d.petalFade = Flowery.PETAL_FADE;
                Net.voice(c.player(), switch (f) {
                    case ORANGE -> Voice.JA_ORANGE;
                    case SETH -> Voice.HUH;
                    case AQUA -> Voice.TAKE_THAT;
                    case BLUE -> Voice.HOO;
                    default -> Voice.LEND_ME_YOUR_POWER;
                });
                if (!full && d.petals == Friend.ALL) Flowery.play(c.player(), ModRegistry.S_PETALS_FULL.get(), 1f, 1);
            }
            Flowery.play(c.player(), ModRegistry.S_FRIEND.get(), 1f, 0.9f + 0.05f * d.friendNext);
        }
    };

    public static final Ability HONEY_KISS = new Ability("honey_kiss", 240, 20) {
        @Override
        public void start(Context c) {
            Net.anim(c.player(), "honey_kiss");
            c.data().schedule(7, () -> Flowery.kiss(c.player(), c.data()));
        }
    };

    /** With all six petals lit: the evolution. Once evolved: the charge that spends it. */
    public static final Ability OMEGA = new Ability("omega_flowery", 60, 0) {
        @Override public boolean ready(HeroData d) { return d.omega > 0 || d.petals == Friend.ALL || AscendantConfig.FREE_CASTING.get(); }
        @Override public boolean isToggledOn(HeroData d) { return d.omega > 0 || d.petals == Friend.ALL; }
        @Override public int maxTicks() { return TRANSFORM; }
        @Override public boolean roots() { return true; }

        @Override
        public void start(Context c) {
            HeroData d = c.data();
            d.act = d.omega > 0 ? ACT_PRISM : ACT_TRANSFORM;
            boolean prism = d.act == ACT_PRISM;
            Net.anim(c.player(), prism ? "prism_charge" : "omega_transform");
            Flowery.play(c.player(), (prism ? ModRegistry.S_PRISM_CHARGE : ModRegistry.S_OMEGA_MERGE).get(), 1.8f, 1);
            Net.voice(c.player(), prism ? Voice.PRISM_BLOW : Voice.POWERS_COMBINED);
        }

        @Override
        public void tick(Context c, int t) {
            if (c.data().act == ACT_PRISM) Flowery.prism(c.player(), c.data(), t);
            else Flowery.transform(c.player(), c.data(), t);
        }

        @Override public void end(Context c, int t) { c.data().act = 0; }
    };

    private FloweryAbilities() {}
}
