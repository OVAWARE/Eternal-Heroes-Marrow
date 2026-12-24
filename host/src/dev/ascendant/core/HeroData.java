package dev.ascendant.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Per-player hero state. The chosen hero, what they have unlocked and their toggles persist; the rest is runtime. */
public final class HeroData {
    public static final int SLOTS = 6;

    public static final Codec<HeroData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("hero", "").forGetter(d -> d.chosen == null ? "" : d.chosen.id()),
            Codec.BOOL.optionalFieldOf("infinity", false).forGetter(d -> d.infinity),
            Codec.BOOL.optionalFieldOf("locked", false).forGetter(d -> d.locked),
            Codec.BOOL.optionalFieldOf("given", false).forGetter(d -> d.given),
            Codec.STRING.listOf().optionalFieldOf("unlocked", List.of()).forGetter(d -> List.copyOf(d.unlocked)),
            Codec.STRING.listOf().optionalFieldOf("plain", List.of()).forGetter(d -> List.copyOf(d.plain)),
            Codec.FLOAT.optionalFieldOf("exp", 0f).forGetter(d -> d.exp)
    ).apply(i, HeroData::new));

    /** Who they are now, which is where their powers come from first and what they {@link #chosen chose} second. */
    private Hero hero;
    /** Their own pick, or a command's. */
    public Hero chosen;
    /** A command's: it holds whether or not they could have picked it. */
    public boolean given;
    /** Heroes earned for good, and the ones a datapack is lending them at the moment. By id, so that nothing is lost if one goes missing. */
    public final java.util.Set<String> unlocked = new java.util.LinkedHashSet<>(), allowed = new java.util.HashSet<>();
    /** Heroes they would rather be without the costume. */
    public final java.util.Set<String> plain = new java.util.LinkedHashSet<>();
    /** Where the current powers come from, if not from a choice. */
    public dev.ascendant.data.HeroPacks.Entry source;
    /** Whether the hero's look replaces their own. Synced. */
    public boolean costume = true;
    /** What the client was last told it may pick. */
    public dev.ascendant.net.Net.Access told;
    public boolean infinity;
    /** Set by an admin: this player can't change hero themselves. */
    public boolean locked;

    public float energy = 100;
    public final int[] cooldown = new int[SLOTS];
    public final int[] cooldownMax = new int[SLOTS];
    public int activeSlot = -1;
    public int activeTicks;
    public boolean releaseQueued;
    public FlightMode flight = FlightMode.NONE;

    // server runtime
    public Vec3 lastPos;
    public Vec3 motion = Vec3.ZERO;
    public boolean supersonic;
    public int landingGrace;
    public int evadedAt = -100;
    public int punchLock;
    /** Where the pressure wave was last checked for glass. */
    public net.minecraft.world.phys.Vec3 waveAt;
    /** Ticks in a row without a position update while in boost flight. */
    public int stalled;
    public int blinkLock;
    /** Tick the hero last went through terrain. */
    public int plowSound = -100;
    /** Ability keys currently down, by slot. */
    public final boolean[] pressed = new boolean[SLOTS];
    /** Entity id of the locked target, or -1. */
    public int lockTarget = -1;
    public net.minecraft.world.entity.LivingEntity held;
    /** Mouse buttons down while a power or a captive has claimed them: left, right. */
    public final boolean[] mouse = new boolean[2];
    /** A grab waiting for the next body flown into. Synced. */
    public boolean seeking;
    /** The current power is in its second gear, e.g. narrowed Heat Vision. Synced. */
    public boolean focused;
    /** How a charged power was let go: 0 by its key, 1 left click, 2 right click. */
    public int variant;
    /** How far out a steered power is being held, or 0 while it is still finding its place. */
    public double reach;
    /** Someone thrown and not yet landed, to be caught again. */
    public net.minecraft.world.entity.LivingEntity tossed;
    public int tossedAt;
    /** Winding up to throw whoever is held, for how long so far, and how many blows in a row they have had. Only the first is synced. */
    public boolean winding;
    public int wind, blows, blowAt;
    public boolean tossedClear;
    public Entity summoned;
    // Flowery. The first group is public and synced; the rest is server bookkeeping.
    /** Friends called so far, one bit each. */
    public int petals;
    public int friendNext;
    /** Ticks left of being something else: Omega, or Midnight. */
    public int omega;
    /** Which half of the ultimate is playing out; see FloweryAbilities. */
    public int act;
    /** How far into a string of Jaronas. */
    public int chain;
    /** Friend lending the current Jarona its colour, or -1. */
    public int element = -1;
    public int chainWindow, petalFade, dashLeft, cycle, stepCount, parriedAt = -1;
    public boolean refreshed;
    public final java.util.Set<Integer> dashStruck = new java.util.HashSet<>();
    public Vec3 stepAt;

    // Overdrive
    /** Ticks of stopped time left. Synced. */
    public int stop;
    /** Lightning gathered in the hand, 0..1. */
    public float charge;
    /** Last open spot while phasing, or null when not. */
    public Vec3 safe;
    public boolean inWall;
    public int riders;
    /** Who the current Blitz goes through, in order. */
    public final List<net.minecraft.world.entity.LivingEntity> blitz = new ArrayList<>();
    /** Damage dealt during stopped time, waiting for time to notice. */
    public final java.util.Map<net.minecraft.world.entity.LivingEntity, Float> banked = new java.util.LinkedHashMap<>();

    // Gloam
    /** Whether the hounds are out, and whatever else is and has to be told things. */
    public boolean pack;
    public Entity shade;

    // Jevil. His current suit is in {@link #element}, since that is synced already.
    /** Ticks left of everything hurting more, and until another ring of spades. */
    public int boon, ring;
    public int lastSpin, saidAt;
    /** Spins that haven't come up yet. */
    public final List<Integer> spins = new ArrayList<>();

    // Ironclad
    /** Who has been painted for a missile, once for each, and what the shield has taken. */
    public final List<Integer> locks = new ArrayList<>();
    public float stored;

    // Knight
    /** Above 0: curled up and untouchable. Below: until the next dodge. */
    public int dodge;
    /** Weaver: the thread he is swinging on, how many there have been, ticks until he can sidestep another shot, and the flight out of a Loom Shot. */
    public dev.ascendant.entity.ThreadEntity line;
    public int swings, reflex, hurl;
    public float hurlPower;
    public final java.util.Set<Integer> hurlHit = new java.util.HashSet<>();
    /** Weaver: angle of whoever he is whirling round. */
    public double whirl;

    // Frisk. The first group is public and synced, all of it in one number.
    /** LV, what is in their hand, what is in their pocket, and which line of the ACT menu is picked. */
    public int love = 1, weapon, item, option;
    /** Ticks left of nobody on their side being able to die. */
    /** Ticks for which there is nobody there: nothing touches them, and they can't move or do anything either. On the client, whether. */
    public int absent;
    public int dreams;
    public dev.ascendant.hero.frisk.Frisk.Save save;
    private boolean savedThere;
    public float exp;
    /** Where the client saw the bar when the key came up, or -1. */
    public int mark = -1;
    public boolean thrown;
    /** Game time from which they can refuse to die again. Changing hero doesn't bring it any closer. */
    public long refused;
    public dev.ascendant.entity.SaveStar star;
    /** Whoever they are fighting, for the sake of anybody who wants to help. */
    public net.minecraft.world.entity.LivingEntity foe;
    public int foeAt;
    public final List<net.minecraft.world.entity.LivingEntity> doomed = new ArrayList<>();

    /** Whether there is a star to go back to. */
    public boolean saved() { return save != null || savedThere; }

    public int frisk() { return love | weapon << 5 | item << 7 | option << 9 | (dreams > 0 ? 1 << 11 : 0) | (save != null ? 1 << 12 : 0) | (absent > 0 ? 1 << 13 : 0); }

    public void frisk(int all) {
        love = all & 31;
        weapon = all >> 5 & 3;
        item = all >> 7 & 3;
        option = all >> 9 & 3;
        dreams = all >> 11 & 1;
        savedThere = (all >> 12 & 1) == 1;
        absent = all >> 13 & 1;
    }

    // Meridian. Ticks of Midnight left are in {@link #omega}, since that is synced already.
    /** What he has stopped in the air, and the game time from which being nearly dead can let it out again. */
    public final List<Entity> still = new ArrayList<>();
    public long snapped;

    private final List<Task> tasks = new ArrayList<>();
    public boolean dirty;

    private static final class Task {
        int delay;
        Runnable run;
    }

    public HeroData() {}

    private HeroData(String hero, boolean infinity, boolean locked, boolean given, List<String> unlocked, List<String> plain, float exp) {
        this.hero = chosen = Heroes.get(hero);
        this.given = given;
        this.unlocked.addAll(unlocked);
        this.plain.addAll(plain);
        this.locked = locked;
        this.infinity = infinity;
        this.exp = exp;
        love = dev.ascendant.hero.frisk.Frisk.level(exp);
    }

    public static HeroData get(Player player) {
        return dev.ascendant.core.Session.data(player);
    }

    public Hero hero() { return hero; }
    public String heroId() { return hero == null ? "" : hero.id(); }
    public boolean is(Hero h) { return hero == h; }

    public void setHero(Hero hero) {
        if (this.hero == hero) return;
        this.hero = hero;
        infinity = false;
        activeSlot = -1;
        activeTicks = 0;
        flight = FlightMode.NONE;
        supersonic = false;
        energy = hero == null ? 0 : hero.maxEnergy();
        java.util.Arrays.fill(cooldown, 0);
        java.util.Arrays.fill(pressed, false);
        java.util.Arrays.fill(mouse, false);
        seeking = focused = winding = false;
        wind = blows = 0;
        tossed = null;
        variant = 0;
        reach = 0;
        tasks.clear();
        petals = friendNext = omega = act = chain = chainWindow = dashLeft = 0;
        element = -1;
        refreshed = pack = false;
        shade = null;
        boon = ring = dodge = reflex = 0;
        spins.clear();
        locks.clear();
        stored = 0;
        stepAt = null;
        weapon = item = option = dreams = absent = 0;
        exp = 0;
        love = 1;
        save = null;
        savedThere = false;
        foe = null;
        doomed.clear();
        stop = 0;
        charge = 0;
        blitz.clear();
        banked.clear();
        still.clear();
        dirty = true;
    }

    /** How this player flies right now. */
    public FlightProfile flightProfile() {
        return hero == null ? null : hero.logic().flight(hero, this);
    }

    public Ability activeAbility() {
        return hero == null ? null : hero.ability(activeSlot);
    }

    public boolean isActive(Ability ability) {
        return ability != null && activeAbility() == ability;
    }

    /** Runs something {@code delay} ticks from now on the server, e.g. so a hit lands on the animation's contact frame. */
    public void schedule(int delay, Runnable run) {
        Task t = new Task();
        t.delay = delay;
        t.run = run;
        tasks.add(t);
    }

    void runTasks() {
        if (tasks.isEmpty()) return;
        for (Task t : new ArrayList<>(tasks)) {
            if (--t.delay <= 0) {
                tasks.remove(t);
                t.run.run();
            }
        }
    }
}
