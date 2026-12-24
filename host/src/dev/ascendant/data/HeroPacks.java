package dev.ascendant.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import dev.ascendant.Ascendant;
import dev.ascendant.core.Hero;
import dev.ascendant.core.Heroes;
import dev.ascendant.net.Net;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.Reader;
import java.util.*;

/** Everything datapacks say about heroes, read again on every /reload. A file with a mistake in it is skipped and reported; the rest still load. */

public final class HeroPacks  {
    private static final FileToIdConverter HEROES = FileToIdConverter.json("ascendant/hero"), SOURCES = FileToIdConverter.json("ascendant/source");
    private static final String FALLBACK = "default";

    public record Entry(Identifier id, PowerSource source) {}

    /** @param sources strongest first */
    public record Loaded(Map<String, HeroRules> rules, List<Entry> sources, List<String> problems) {}

    private static volatile Loaded loaded = new Loaded(Map.of(), List.of(), List.of());

    public static HeroRules rules(Hero hero) { return loaded.rules.getOrDefault(hero.id(), HeroRules.DEFAULT); }
    public static List<Entry> sources() { return loaded.sources; }
    public static List<String> problems() { return loaded.problems; }

    public static void reload(ResourceManager files) {
        loaded = load(files);
        Grants.forgive();
        loaded.problems.forEach(p -> Ascendant.LOG.error("Datapack: {}", p));
        if (!loaded.sources.isEmpty()) Ascendant.LOG.info("Loaded {} power sources", loaded.sources.size());
    }

    private static Loaded load(ResourceManager files) {
        DynamicOps<JsonElement> ops = com.mojang.serialization.JsonOps.INSTANCE;
        List<String> problems = new ArrayList<>();

        // Packs are laid over one another field by field, whichever namespace they use, so each only has to say what it changes.
        List<PackResources> order = files.listPacks().toList();
        Map<String, JsonObject> said = new HashMap<>();
        HEROES.listMatchingResourceStacks(files).entrySet().stream().flatMap(e -> e.getValue().stream().map(r -> Map.entry(e.getKey(), r)))
                .sorted(Comparator.comparingInt((Map.Entry<Identifier, Resource> e) -> order.indexOf(e.getValue().source())).thenComparing(Map.Entry::getKey)).forEach(e -> {
                    String hero = HEROES.fileToId(e.getKey()).getPath();
                    JsonObject json = read(e.getKey(), e.getValue(), ops, HeroRules.KEYS, problems);
                    if (json == null) return;
                    if (Heroes.get(hero) == null && !hero.equals(FALLBACK)) problems.add(e.getKey() + ": there is no hero called '" + hero + "'");
                    // Checked by itself, so that the blame lands on the right file and a bad one spoils nothing else.
                    else if (parse(HeroRules.CODEC, ops, json, e.getKey(), problems) != null) json.entrySet().forEach(f -> said.computeIfAbsent(hero, k -> new JsonObject()).add(f.getKey(), f.getValue()));
                });
        Map<String, HeroRules> rules = new LinkedHashMap<>();
        for (Hero h : Heroes.all()) {
            JsonObject json = said.getOrDefault(FALLBACK, new JsonObject()).deepCopy();
            said.getOrDefault(h.id(), new JsonObject()).entrySet().forEach(f -> json.add(f.getKey(), f.getValue()));
            rules.put(h.id(), HeroRules.CODEC.parse(ops, json).result().orElse(HeroRules.DEFAULT));
        }

        List<Entry> sources = new ArrayList<>();
        SOURCES.listMatchingResources(files).forEach((file, resource) -> {
            JsonObject json = read(file, resource, ops, PowerSource.KEYS, problems);
            PowerSource source = json == null ? null : parse(PowerSource.CODEC, ops, json, file, problems);
            if (source != null) sources.add(new Entry(SOURCES.fileToId(file), source));
        });
        sources.sort(Comparator.comparingInt((Entry e) -> -e.source.priority()).thenComparing(Entry::id));
        return new Loaded(Collections.unmodifiableMap(rules), List.copyOf(sources), Collections.synchronizedList(problems));
    }

    private static JsonObject read(Identifier file, Resource resource, DynamicOps<JsonElement> ops, Set<String> keys, List<String> problems) {
        try (Reader in = resource.openAsReader()) {
            JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
            if (json.has("neoforge:conditions")) return null;
            json.remove("neoforge:conditions");
            boolean strange = false;
            for (String key : json.keySet()) if (!keys.contains(key) && !key.startsWith("_")) {
                strange = true;
                problems.add(file + ": '" + key + "' means nothing here. It can be " + String.join(", ", new TreeSet<>(keys)));
            }
            // A source with its condition misspelled has no condition, and would hand its powers to everyone.
            return strange && keys == PowerSource.KEYS ? null : json;
        } catch (Exception e) {
            problems.add(file + ": " + e.getMessage());
            return null;
        }
    }

    private static <T> T parse(Codec<T> codec, DynamicOps<JsonElement> ops, JsonObject json, Identifier file, List<String> problems) {
        return codec.parse(ops, json).resultOrPartial(m -> problems.add(file + ": " + m)).orElse(null);
    }
}
