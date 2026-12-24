package dev.ascendant;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

public final class Ascendant {
    public static final String ID = "ascendant";
    public static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    public static Identifier id(String name) { return Identifier.fromNamespaceAndPath(ID, name); }
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, id("bosses"));
    public static final TagKey<Block> GLASS = TagKey.create(Registries.BLOCK, id("glass"));
    public static final TagKey<Block> PANES = TagKey.create(Registries.BLOCK, id("panes"));
}
