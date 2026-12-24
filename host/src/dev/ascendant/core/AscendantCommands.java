package dev.ascendant.core;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import dev.ascendant.Ascendant;
import dev.ascendant.data.Grants;
import dev.ascendant.data.HeroPacks;
import dev.ascendant.entity.PowerEntity;
import dev.ascendant.hero.flowery.Flowery;
import dev.ascendant.hero.flowery.Friend;
import dev.ascendant.net.Net;
import net.minecraft.commands.CommandSourceStack;

import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /ascendant ...}, for operators, command blocks and the server console. */

public final class AscendantCommands {
    private static final String NONE = "none", ALL = "all";
    private static final DynamicCommandExceptionType UNKNOWN_HERO = new DynamicCommandExceptionType(id -> Component.translatable("commands.ascendant.unknown_hero", id));

    private AscendantCommands() {}

    public static void register(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("ascendant").requires(s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .then(literal("hero").then(argument("players", EntityArgument.players()).then(argument("hero", StringArgumentType.word())
                        .suggests((c, b) -> suggest(Stream.concat(Heroes.all().stream().map(Hero::id), Stream.of(NONE)), b))
                        .executes(AscendantCommands::hero))))
                .then(literal("lock").then(argument("players", EntityArgument.players()).then(argument("locked", BoolArgumentType.bool())
                        .executes(c -> {
                            boolean on = BoolArgumentType.getBool(c, "locked");
                            return each(c, on ? "locked" : "unlocked", (p, d) -> {
                                // Whatever they are now is what they stay, armour or no armour.
                                if (on && !d.locked && d.source != null) {
                                    d.chosen = d.hero();
                                    d.given = true;
                                }
                                d.locked = on;
                            });
                        }))))
                .then(access("unlock", "earned", (p, d, h) -> Grants.unlock(p, d, h)))
                .then(access("forget", "forgot", (p, d, h) -> d.unlocked.remove(h.id())))
                .then(literal("data").executes(AscendantCommands::data))
                .then(literal("energy").then(argument("players", EntityArgument.players())
                        .executes(c -> each(c, "energy_full", (p, d) -> { if (d.hero() != null) d.energy = d.hero().maxEnergy(); }))
                        .then(argument("amount", IntegerArgumentType.integer(0)).executes(c -> {
                            int amount = IntegerArgumentType.getInteger(c, "amount");
                            return each(c, "energy", (p, d) -> { if (d.hero() != null) d.energy = Math.min(d.hero().maxEnergy(), amount); }, amount);
                        }))))
                .then(literal("cooldowns").then(argument("players", EntityArgument.players())
                        .executes(c -> each(c, "cooldowns", (p, d) -> Arrays.fill(d.cooldown, 0)))))
                .then(literal("petals").then(argument("players", EntityArgument.players())
                        .executes(c -> each(c, "petals", (p, d) -> {
                            if (!d.is(Heroes.FLOWERY) || d.omega > 0) return;
                            d.petals = Friend.ALL;
                            d.petalFade = Flowery.PETAL_FADE;
                        }))))
                .then(literal("stop").then(argument("players", EntityArgument.players())
                        .executes(c -> each(c, "stopped", (p, d) -> {
                            HeroServer.stopAbility(p, d, true);
                            Grab.drop(p, d);
                            d.infinity = d.seeking = false;
                            d.tossed = null;
                            dev.ascendant.hero.overdrive.Overdrive.leave(p, d);
                        }))))
                .then(literal("clear").executes(AscendantCommands::clear))
                .then(literal("info").then(argument("player", EntityArgument.player()).executes(AscendantCommands::info)))
                .then(literal("rule")
                        .then(rule("blockDamage", AscendantConfig.BLOCK_DAMAGE))
                        .then(rule("freeCasting", AscendantConfig.FREE_CASTING))
                        .then(literal("damageScale")
                                .executes(c -> show(c, "damageScale", AscendantConfig.DAMAGE_SCALE.get()))
                                .then(argument("value", DoubleArgumentType.doubleArg(0, 100)).executes(c -> set(c, "damageScale", AscendantConfig.DAMAGE_SCALE, DoubleArgumentType.getDouble(c, "value")))))));
    }

    private static int hero(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String id = StringArgumentType.getString(c, "hero");
        Hero hero = Heroes.get(id);
        if (hero == null && !id.equals(NONE)) throw UNKNOWN_HERO.create(id);
        int n = each(c, hero == null ? "hero_none" : "hero", (p, d) -> HeroServer.choose(p, hero, true), hero == null ? "" : hero.displayName());
        // Don't claim something that won't be seen to have happened.
        for (ServerPlayer p : EntityArgument.getPlayers(c, "players")) {
            HeroData d = HeroData.get(p);
            if (d.source != null) c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant.hero_later", p.getDisplayName(), Grants.sourceName(d)), false);
        }
        return n;
    }

    private interface OnHero { void accept(ServerPlayer p, HeroData d, Hero h); }

    /** {@code <name> <players> <hero|all>} */
    private static LiteralArgumentBuilder<CommandSourceStack> access(String name, String message, OnHero action) {
        return literal(name).then(argument("players", EntityArgument.players()).then(argument("hero", StringArgumentType.word())
                .suggests((c, b) -> suggest(Stream.concat(Heroes.all().stream().map(Hero::id), Stream.of(ALL)), b))
                .executes(c -> {
                    String id = StringArgumentType.getString(c, "hero");
                    Hero hero = Heroes.get(id);
                    if (hero == null && !id.equals(ALL)) throw UNKNOWN_HERO.create(id);
                    return each(c, message, (p, d) -> {
                        for (Hero h : hero == null ? Heroes.all() : List.of(hero)) action.accept(p, d, h);
                        Grants.update(p, false);
                    }, hero == null ? Component.translatable("commands.ascendant.everyone") : hero.displayName());
                })));
    }

    /** What the datapacks added up to, and whatever is wrong with them. */
    private static int data(CommandContext<CommandSourceStack> c) {
        CommandSourceStack to = c.getSource();
        to.sendSuccess(() -> Component.translatable("commands.ascendant.data", HeroPacks.sources().size(), HeroPacks.problems().size()), false);
        for (HeroPacks.Entry e : HeroPacks.sources()) {
            String heroes = e.source().heroes().size() == Heroes.all().size() ? "*" : String.join(", ", e.source().heroes().stream().map(Hero::id).toList());
            to.sendSuccess(() -> Component.literal(" " + e.id() + ": " + e.source().gives().getSerializedName() + " (" + heroes + ")").withStyle(net.minecraft.ChatFormatting.GRAY), false);
        }
        for (String p : List.copyOf(HeroPacks.problems())) to.sendSuccess(() -> Component.literal(" " + p).withStyle(net.minecraft.ChatFormatting.RED), false);
        return HeroPacks.sources().size();
    }

    /** Runs something on every player named, then says so once. Success message args: who, then {@code extra}. */
    private static int each(CommandContext<CommandSourceStack> c, String message, BiConsumer<ServerPlayer, HeroData> action, Object... extra) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");
        for (ServerPlayer p : players) {
            HeroData d = HeroData.get(p);
            action.accept(p, d);
            d.dirty = true;
        }
        Object[] args = new Object[extra.length + 1];
        args[0] = players.size() == 1 ? players.iterator().next().getDisplayName() : Component.translatable("commands.ascendant.players", players.size());
        System.arraycopy(extra, 0, args, 1, extra.length);
        c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant." + message, args), true);
        return players.size();
    }

    /** Domains, orbs, thickets, friends: everything a power has left in the world. */
    private static int clear(CommandContext<CommandSourceStack> c) {
        int n = 0;
        for (ServerLevel level : c.getSource().getServer().getAllLevels()) {
            List<Entity> found = new ArrayList<>();
            for (Entity e : level.getAllEntities()) if (e instanceof PowerEntity) found.add(e);
            found.forEach(Entity::discard);
            n += found.size();
        }
        int count = n;
        c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant.cleared", count), true);
        return n;
    }

    private static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        HeroData d = HeroData.get(p);
        Component hero = d.hero() == null ? Component.translatable("commands.ascendant.no_hero") : d.hero().displayName();
        c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant.info", p.getDisplayName(), hero, (int) d.energy,
                Component.translatable(d.locked ? "gui.yes" : "gui.no")), false);
        if (d.source != null) c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant.info_source", d.source.id().toString()), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> rule(String name, AscendantConfig.Value<Boolean> value) {
        return literal(name).executes(c -> show(c, name, value.get()))
                .then(argument("value", BoolArgumentType.bool()).executes(c -> set(c, name, value, BoolArgumentType.getBool(c, "value"))));
    }

    private static int show(CommandContext<CommandSourceStack> c, String name, Object value) {
        c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant.rule", name, String.valueOf(value)), false);
        return 1;
    }

    private static <T> int set(CommandContext<CommandSourceStack> c, String name, AscendantConfig.Value<T> rule, T value) {
        rule.set(value);
        rule.save();

        c.getSource().sendSuccess(() -> Component.translatable("commands.ascendant.rule_set", name, String.valueOf(value)), true);
        return 1;
    }
    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            Stream<String> ids, com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        ids.filter(id -> id.startsWith(b.getRemaining())).forEach(b::suggest);
        return b.buildFuture();
    }
}
