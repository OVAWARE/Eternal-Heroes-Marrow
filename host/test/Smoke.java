import dev.ascendant.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import java.util.*;

public class Smoke {
    public static void main(String[] args) throws Exception {
        Class.forName("com.marrow.mc264.Mc264Adapter");
        if (com.marrow.mc264.Mc264Adapter.active()==null || com.marrow.mc264.Mc264Adapter.active().runtime().activeClotPaths().isEmpty()) throw new AssertionError("Marrow pack missing");
        var pack=com.marrow.mc264.Mc264Adapter.active().runtime().getVirtualPack();
        if (pack.getResource(true,"minecraft","damage_type/ascendant/impact.json")==null || pack.getResource(false,"ascendant","textures/hero/paragon/suit.png")==null) throw new AssertionError("Missing damage types or suits");
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        dev.ascendant.HostAgent.verifyHooks();
        Set<Ability> abilities = new HashSet<>();
        int strikes = 0;
        for (Hero hero : Heroes.all()) {
            if (hero.keys().length!=hero.abilities().size()) throw new AssertionError(hero.id());
            for (String asset:List.of("portrait","suit","suit_slim")) {
                if (pack.getResource(false,"ascendant","textures/hero/"+hero.id()+"/"+asset+".png")==null)
                    throw new AssertionError(hero.id()+" "+asset);
            }
            for (Ability a:hero.abilities()) {
                if (pack.getResource(false,"ascendant",a.icon().getPath())==null)
                    throw new AssertionError(a.icon());
            }
            abilities.addAll(hero.abilities());
            strikes+=hero.combo().size();
            for (var strike:hero.combo()) if (dev.ascendant.client.anim.Clips.get(strike.clip())==null) throw new AssertionError(strike.clip());
            var d = new HeroData();
            d.setHero(hero);
            if (d.hero()!=hero || d.energy!=hero.maxEnergy()) throw new AssertionError(hero.id());
        }
        if (Heroes.all().size()!=15 || abilities.size()!=86 || strikes!=82 || ModRegistry.types.size()!=56) throw new AssertionError(abilities.size()+" abilities");
        for (var field:Combat.class.getFields()) {
            if (field.getType()==net.minecraft.resources.ResourceKey.class) {
                var id=((net.minecraft.resources.ResourceKey<?>)field.get(null)).identifier();
                if (pack.getResource(true,id.getNamespace(),"damage_type/"+id.getPath()+".json")==null)
                    throw new AssertionError("Missing damage type "+id);
            }
        }
        var hero = Heroes.LIMITLESS;
        var blue = hero.ability(0);
        var red = hero.ability(1);
        if (blue.fuse(red)!=hero.ability(2) || red.fuse(blue)!=hero.ability(2)) throw new AssertionError("Hollow Purple");
        var state = new HeroData();
        state.chosen=hero;
        state.plain.add("limitless");
        state.unlocked.add("paragon");
        var ops=com.mojang.serialization.JsonOps.INSTANCE;
        var restored=HeroData.CODEC.parse(ops,HeroData.CODEC.encodeStart(ops,state).getOrThrow()).getOrThrow();
        if (restored.chosen!=hero || !restored.plain.equals(state.plain) || !restored.unlocked.equals(state.unlocked))
            throw new AssertionError("Player persistence");
        ModRegistry.types.forEach((name,type)->{
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals("ascendant:"+name)) throw new AssertionError(name);
        });
        System.out.println("Verified 15 heroes, "+abilities.size()+" powers, "+strikes+" strikes, "+ModRegistry.types.size()+" entity types");
    }
}
