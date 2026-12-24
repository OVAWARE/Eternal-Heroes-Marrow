package dev.ascendant.data;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ascendant.Ascendant;
import dev.ascendant.core.Hero;
import dev.ascendant.core.Heroes;

import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * One way of getting powers: {@code data/<any>/ascendant/source/<name>.json}. While its conditions hold, the player has what it gives.
 *
 * @param wearing short for the usual case: items or #tags, every one of which has to be in some armour slot
 * @param when    anything else, as an entity predicate or a list of loot conditions, exactly as advancements write them
 * @param costume overrides the hero's own setting while this is where the powers come from
 */
public record PowerSource(List<Hero> heroes, Gives gives, List<Worn> wearing, Optional<EntityPredicate> when, int priority,
                          Optional<Boolean> costume, Optional<Component> name) {
    public static final Set<String> KEYS = Set.of("hero", "gives", "wearing", "when", "priority", "costume", "name");

    public enum Gives implements StringRepresentable {
        /** Turns the player into the hero, for as long as it holds. */
        POWERS("powers"),
        /** Lets them pick the hero from the menu, for as long as it holds. */
        CHOICE("choice"),
        /** Lets them pick the hero from the menu from then on. */
        UNLOCK("unlock");

        static final Codec<Gives> CODEC = StringRepresentable.fromEnum(Gives::values);
        private final String name;
        Gives(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    /** An item id or #tag. */
    public record Worn(String id, Predicate<ItemStack> test) {
        static final Codec<Worn> CODEC = Codec.STRING.comapFlatMap(Worn::parse, Worn::id);

        private static DataResult<Worn> parse(String s) {
            boolean tag = s.startsWith("#");
            Identifier id = Identifier.tryParse(tag ? s.substring(1) : s);
            if (id == null) return DataResult.error(() -> "'" + s + "' is not an item id");
            if (tag) {
                TagKey<Item> key = TagKey.create(Registries.ITEM, id);
                return DataResult.success(new Worn(s, i -> i.is(key)));
            }
            return BuiltInRegistries.ITEM.getOptional(id).map(item -> DataResult.success(new Worn(s, i -> i.is(item)))).orElseGet(() -> DataResult.error(() -> "There is no item called '" + s + "'"));
        }
    }

    private static final Codec<List<Hero>> HEROES = Codec.either(Codec.STRING, Codec.STRING.listOf(1, 1024)).comapFlatMap(PowerSource::heroes,
            l -> l.size() == 1 ? Either.left(l.getFirst().id()) : Either.right(l.stream().map(Hero::id).toList()));

    static final Codec<PowerSource> CODEC = RecordCodecBuilder.<PowerSource>create(i -> i.group(
            HEROES.fieldOf("hero").forGetter(PowerSource::heroes),
            Gives.CODEC.optionalFieldOf("gives", Gives.POWERS).forGetter(PowerSource::gives),
            Codec.either(Worn.CODEC, Worn.CODEC.listOf()).<List<Worn>>xmap(e -> e.map(List::of, l -> l), Either::right).optionalFieldOf("wearing", List.of()).forGetter(PowerSource::wearing),
            EntityPredicate.CODEC.optionalFieldOf("when").forGetter(PowerSource::when),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(PowerSource::priority),
            Codec.BOOL.optionalFieldOf("costume").forGetter(PowerSource::costume),
            ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(PowerSource::name)
    ).apply(i, PowerSource::new)).validate(s -> s.gives == Gives.POWERS && s.heroes.size() != 1
            ? DataResult.error(() -> "\"gives\": \"powers\" takes exactly one hero; use \"choice\" or \"unlock\" for several") : DataResult.success(s));

    private static DataResult<List<Hero>> heroes(Either<String, List<String>> ids) {
        List<String> list = ids.map(List::of, l -> l);
        if (list.equals(List.of("*"))) return DataResult.success(Heroes.all());
        for (String id : list) if (hero(id) == null) return DataResult.error(() -> "There is no hero called '" + id + "'");
        return DataResult.success(list.stream().map(PowerSource::hero).toList());
    }

    /** With or without the mod's own namespace. */
    private static Hero hero(String id) { return Heroes.get(id.startsWith(Ascendant.ID + ":") ? id.substring(Ascendant.ID.length() + 1) : id); }

    public Hero hero() { return heroes.getFirst(); }

    boolean holds(ServerPlayer p) {
        for (Worn w : wearing) {
            boolean on = false;
            for (EquipmentSlot slot : EquipmentSlot.values()) on |= slot.isArmor() && slot != EquipmentSlot.BODY && w.test.test(p.getItemBySlot(slot));
            if (!on) return false;
        }
        return when.isEmpty() || when.get().matches(p, p);
    }
}
