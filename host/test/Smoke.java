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
        for (String name : List.of("net.minecraft.client.Minecraft","net.minecraft.client.model.player.PlayerModel","net.minecraft.client.renderer.entity.player.AvatarRenderer","net.minecraft.client.renderer.entity.EntityRenderers","net.minecraft.server.level.ServerLevel","net.minecraft.world.entity.LivingEntity","net.minecraft.world.entity.Mob","net.minecraft.world.entity.player.Player","net.minecraft.server.network.ServerGamePacketListenerImpl")) Class.forName(name,false,Smoke.class.getClassLoader()).getDeclaredMethods();
        Set<Ability> abilities = new HashSet<>();
        int strikes = 0;
        for (Hero hero : Heroes.all()) {
            if (hero.keys().length!=hero.abilities().size()) throw new AssertionError(hero.id());
            System.out.println("ROSTER "+hero.id()+" "+Integer.toHexString(hero.primary())+" "+hero.abilities().stream().map(Ability::id).collect(java.util.stream.Collectors.joining(" ")));
            abilities.addAll(hero.abilities());
            strikes+=hero.combo().size();
            for (var strike:hero.combo()) if (dev.ascendant.client.anim.Clips.get(strike.clip())==null) throw new AssertionError(strike.clip());
            var d = new HeroData();
            d.setHero(hero);
            if (d.hero()!=hero || d.energy!=hero.maxEnergy()) throw new AssertionError(hero.id());
        }
        if (Heroes.all().size()!=15 || abilities.size()!=86 || ModRegistry.types.size()<50) throw new AssertionError(abilities.size()+" abilities");
        ModRegistry.types.forEach((name,type)->{
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).toString().equals("ascendant:"+name)) throw new AssertionError(name);
        });
        System.out.println("Verified 15 heroes, "+abilities.size()+" powers, "+strikes+" strikes, "+ModRegistry.types.size()+" entity types");
    }
}
