package dev.ascendant.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Optional;
import java.util.Set;

/**
 * What a datapack says about one hero: {@code data/<any>/ascendant/hero/<hero>.json}. Every field is optional, and {@code default.json}
 * fills in whatever a hero's own file leaves out.
 *
 * @param group   which section of the menu it is filed under
 * @param costume whether it changes how the player looks; empty leaves it to them
 */
public record HeroRules(String group, Menu menu, Optional<Component> hint, Optional<Boolean> costume) {
    public static final Set<String> KEYS = Set.of("group", "menu", "hint", "costume");
    public static final HeroRules DEFAULT = new HeroRules("other", Menu.OPEN, Optional.empty(), Optional.empty());

    public enum Menu implements StringRepresentable {
        /** Anyone can pick it. */
        OPEN("open"),
        /** Shown, but it has to be earned. */
        LOCKED("locked"),
        /** Not even shown until it has been. */
        HIDDEN("hidden");

        static final Codec<Menu> CODEC = StringRepresentable.fromEnum(Menu::values);
        static final StreamCodec<ByteBuf, Menu> STREAM = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Menu::ordinal);
        private final String name;
        Menu(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    static final Codec<HeroRules> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("group", DEFAULT.group).forGetter(HeroRules::group),
            Menu.CODEC.optionalFieldOf("menu", DEFAULT.menu).forGetter(HeroRules::menu),
            ComponentSerialization.CODEC.optionalFieldOf("hint").forGetter(HeroRules::hint),
            Codec.BOOL.optionalFieldOf("costume").forGetter(HeroRules::costume)
    ).apply(i, HeroRules::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, HeroRules> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, HeroRules::group, Menu.STREAM, HeroRules::menu,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, HeroRules::hint, ByteBufCodecs.optional(ByteBufCodecs.BOOL), HeroRules::costume, HeroRules::new);
}
