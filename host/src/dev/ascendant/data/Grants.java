package dev.ascendant.data;

import dev.ascendant.Ascendant;
import dev.ascendant.core.Hero;
import dev.ascendant.core.HeroData;
import dev.ascendant.core.HeroServer;
import dev.ascendant.core.ModRegistry;
import dev.ascendant.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;

/**
 * Works out who a player is. Powers from a {@link PowerSource} come before whatever they chose themselves, which is remembered and
 * comes back when the source goes away.
 */
public final class Grants {
    /** How often everybody's conditions are looked at again, in ticks. */
    public static final int EVERY = 5;
    /** Sources whose conditions threw. Asking again would only throw again. */
    private static final Set<Identifier> BROKEN = new HashSet<>();

    private Grants() {}

    static void forgive() { BROKEN.clear(); }

    /** @param quiet without the transformation: they were already like this, they have only just arrived */
    public static void update(ServerPlayer p, boolean quiet) {
        if (p.isSpectator() || !p.isAlive() && !quiet) return;
        HeroData d = HeroData.get(p);
        HeroPacks.Entry best = null;
        Set<String> choice = new HashSet<>();
        for (HeroPacks.Entry e : HeroPacks.sources()) {
            PowerSource s = e.source();
            if (s.gives() == PowerSource.Gives.POWERS && (best != null || d.locked)) continue;
            if (s.gives() == PowerSource.Gives.UNLOCK && s.heroes().stream().allMatch(h -> d.unlocked.contains(h.id()))) continue;
            if (BROKEN.contains(e.id()) || !holds(e, p)) continue;
            switch (s.gives()) {
                case POWERS -> best = e;
                case CHOICE -> s.heroes().forEach(h -> choice.add(h.id()));
                case UNLOCK -> s.heroes().forEach(h -> unlock(p, d, h));
            }
        }
        d.allowed.clear();
        d.allowed.addAll(choice);
        d.source = best;
        // Something they were only borrowing, or that a pack has since locked away.
        if (d.chosen != null && !d.given && !d.locked && !available(d, d.chosen)) {
            p.sendSystemMessage(Component.translatable("message.ascendant.lost", d.chosen.displayName()), true);
            d.chosen = null;
        }
        HeroServer.setHero(p, best != null ? best.source().hero() : d.chosen, quiet);
        HeroServer.dress(p, d);
        sync(p, d);
    }

    private static boolean holds(HeroPacks.Entry e, ServerPlayer p) {
        try {
            return e.source().holds(p);
        } catch (RuntimeException ex) {
            BROKEN.add(e.id());
            String problem = e.id() + ": its conditions can't be checked on a player (" + ex.getMessage() + ")";
            HeroPacks.problems().add(problem);
            Ascendant.LOG.error("Datapack: {}", problem);
            return false;
        }
    }

    /** Whether they could pick this hero from the menu right now. */
    public static boolean available(HeroData d, Hero hero) {
        return HeroPacks.rules(hero).menu() == HeroRules.Menu.OPEN || d.unlocked.contains(hero.id()) || d.allowed.contains(hero.id());
    }

    public static boolean unlock(ServerPlayer p, HeroData d, Hero hero) {
        if (!d.unlocked.add(hero.id())) return false;
        // Not worth saying about something anyone could have picked anyway.
        if (HeroPacks.rules(hero).menu() != HeroRules.Menu.OPEN) {
            p.sendSystemMessage(Component.translatable("message.ascendant.unlocked", hero.displayName()), false);
            p.playSound(ModRegistry.S_UI.get(), 1, 0.8f);
        }
        return true;
    }

    /** What the player should look like: the source has the last word, then the hero's file, then they do. */
    public static boolean costumed(HeroData d) {
        Hero hero = d.hero();
        if (hero == null) return false;
        if (d.source != null && d.source.source().costume().isPresent()) return d.source.source().costume().get();
        return HeroPacks.rules(hero).costume().orElse(!d.plain.contains(hero.id()));
    }

    public static Component sourceName(HeroData d) {
        return d.source == null ? null : d.source.source().name().orElseGet(() -> Component.literal(d.source.id().toString()));
    }

    /** Tells the player what is open to them, if that has changed. */
    public static void sync(ServerPlayer p, HeroData d) {
        Set<String> open = new HashSet<>(d.unlocked);
        open.addAll(d.allowed);
        var name = java.util.Optional.ofNullable(d.source == null ? null : d.source.source().name().orElse(Component.translatable("screen.ascendant.source")));
        Net.Access now = new Net.Access(open, Set.copyOf(d.plain), name, d.source != null && d.source.source().costume().isPresent());
        if (now.equals(d.told)) return;
        d.told = now;
        Net.roster(p);
        Net.syncState(p);
    }
}
