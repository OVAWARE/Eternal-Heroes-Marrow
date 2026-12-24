package dev.ascendant.client;

import com.marrow.mc264.*;
import com.mojang.blaze3d.platform.InputConstants;
import dev.ascendant.Ascendant;
import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.*;
import net.minecraft.network.protocol.common.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.ItemStack;
import java.nio.ByteBuffer;
import java.util.*;

public final class Controls {
    private static final boolean[] pressed = new boolean[6], mouse = new boolean[2], keys = new boolean[350];
    private static int cursor, hiddenMask, lockedMask;
    static int plain;
    private static final String[] groups=new String[16];
    static String group(Hero h) { return Objects.requireNonNullElse(groups[Net.index(h)],"other"); }
    static boolean hidden(Hero h) { return (hiddenMask & (1<<Net.index(h)))!=0; }
    static boolean locked(Hero h) { return (lockedMask & (1<<Net.index(h)))!=0; }
    private static boolean menu;
    private static Player last;

    public static void renderers(WritableRegistry<EntityRendererProvider<?>> registry) {
        ModRegistry.types.forEach((name,type) -> Registry.register(registry, Ascendant.id(name), NoopRenderer::new));
    }
    public static void costume(Object entity, AvatarRenderState state) {
        if (!(entity instanceof Player p)) return;
        HeroData d = HeroData.get(p);
        if (d.hero()==null || !d.costume) return;
        var skin = state.skin;
        var path = Ascendant.id("hero/"+d.heroId()+"/suit"+(skin.model()==PlayerModelType.SLIM?"_slim":""));
        state.skin = PlayerSkin.insecure(new ClientAsset.ResourceTexture(path),null,null,skin.model());
        state.showCape = false;
        state.headEquipment = state.chestEquipment = state.legsEquipment = state.feetEquipment = ItemStack.EMPTY;
    }
    public static void send(MarrowPayload mp) {
        var c = Minecraft.getInstance().getConnection();
        if (c!=null) c.send(new ServerboundCustomPayloadPacket(mp));
    }
    public static boolean receive(ClientboundCustomPayloadPacket payload) {
        var b = Net.read(payload.payload());
        if (b==null) return false;
        Minecraft mc = Minecraft.getInstance();
        int op=b.get();
        if (op==1 && b.remaining()==104) mc.execute(() -> update(mc,b));
        if (op==2 && b.remaining()>4 && b.remaining()<=100) mc.execute(() -> {
            if (mc.level!=null && mc.level.getEntity(b.getInt()) instanceof Player p)
                Animations.play(p,java.nio.charset.StandardCharsets.UTF_8.decode(b).toString());
        });
        if (op==3 && b.remaining()>=23) mc.execute(() -> {
            hiddenMask=b.getInt();
            lockedMask=b.getInt();
            for (int i=1;i<=15 && b.hasRemaining();i++) {
                int length=Byte.toUnsignedInt(b.get());
                if (length>b.remaining()) return;
                byte[] bytes=new byte[length];
                b.get(bytes);
                groups[i]=new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
            }
        });
        return true;
    }
    private static void update(Minecraft mc, ByteBuffer b) {
        if (mc.level==null || !(mc.level.getEntity(b.getInt()) instanceof Player p)) return;
        HeroData d=HeroData.get(p);
        int id = b.get();
        if (id<0 || id>Heroes.all().size()) return;
        Ability before=d.activeAbility();
        d.setHero(id==0?null:Heroes.all().get(id-1));
        d.flight=FlightMode.byId(b.get());
        d.activeSlot=b.get();
        d.activeTicks=b.getInt();
        d.energy=b.getFloat();
        d.held=mc.level.getEntity(b.getInt()) instanceof LivingEntity l ? l : null;
        d.frisk(b.getInt());
        d.omega=b.getInt();
        d.petals=b.getInt();
        d.friendNext=b.getInt();
        d.act=b.getInt();
        d.chain=b.getInt();
        d.element=b.getInt();
        d.stop=b.getInt();
        int flags=b.get();
        d.infinity=(flags&1)!=0;
        d.costume=(flags&2)!=0;
        d.focused=(flags&4)!=0;
        d.winding=(flags&8)!=0;
        d.seeking=(flags&16)!=0;
        for(int i=0;i<6;i++) {
            d.cooldown[i]=b.getInt();
            d.cooldownMax[i]=b.getInt();
        }
        if (p==mc.player) plain=b.getInt();
        Animations.transition(p,before,d.activeAbility());
    }
    private static boolean edge(int code) {
        boolean was=keys[code];
        keys[code]=InputConstants.isKeyDown(code);
        return keys[code] && !was;
    }
    public static boolean claimed(boolean right) {
        Minecraft mc = Minecraft.getInstance();
        var p=mc.player;
        if (p==null || p.isSpectator() || mc.gui.screen()!=null) return false;
        var d=HeroData.get(p);
        if (d.hero()==null) return false;
        if (d.activeAbility()!=null) return d.activeAbility().clicks(right);
        if (d.held!=null || dev.ascendant.hero.overdrive.Overdrive.rider(p)!=null || d.is(Heroes.CREASE) && d.omega>0) return true;
        return right && d.hero().logic().rightClicks() && p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty()
            && (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) || hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS || d.flight.airborne());
    }
    public static boolean attack() {
        var mc=Minecraft.getInstance();
        if (menu || claimed(false)) return true;
        if (mc.player==null || mc.player.isSpectator() || HeroData.get(mc.player).hero()==null || !mc.player.getMainHandItem().isEmpty()
            || LockOn.target()==null && mc.hitResult!=null && mc.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK) return false;
        Melee.attack(mc.player);
        return true;
    }
    public static void tick(Minecraft mc) {
        var p=mc.player;
        if (p!=last) {
            last=p;
            menu=false;
            Melee.reset();
            LockOn.clear();
            FloweryMoves.reset();
            Arrays.fill(pressed,false);
            Arrays.fill(mouse,false);
        }
        ClientHero.tickAll(mc.level);
        if (p==null || Mc264Adapter.active()==null) return;
        Animations.tick();
        HeroData d=HeroData.get(p);
        Hero h=d.hero();
        boolean free=mc.gui.screen()==null && mc.isWindowActive();
        if (free && Bindings.SELECT.consumeClick()) {
            if (!menu && !mc.hasShiftDown()) {
                mc.gui.setScreen(new Roster(h));
                free=false;
            } else {
                menu=!menu;
                cursor=Net.index(h);
            }
        }
        if (menu && free) {
            int step=(edge(InputConstants.KEY_RIGHT)?1:0)-(edge(InputConstants.KEY_LEFT)?1:0)+(edge(InputConstants.KEY_DOWN)?4:0)-(edge(InputConstants.KEY_UP)?4:0);
            cursor=Math.floorMod(cursor+step,16);
            if (edge(InputConstants.KEY_K) && cursor!=0) Net.send(8,cursor,(plain&(1<<cursor))==0?0:1);
            if (edge(InputConstants.KEY_RETURN)) { Net.send(1,cursor,0); menu=false; }
        }
        boolean play=free && !menu && h!=null;
        if (Bindings.LOCK.consumeClick() && play) LockOn.toggle(p);
        if (h!=null) {
            Melee.tick(p);
            LockOn.tick(p);
            LockOn.frame(1);
            FloweryMoves.tick(p);
            WeaverMoves.tick(p);
            KnightMoves.tick(p);
            HeroFlight.carrying=d.held!=null;
            FlightControls.afterTick(p);
            FlightControls.onInput(p);
            for(int i=0;i<h.keys().length;i++) {
                int key=h.keys()[i];
                boolean down=play && key>=0 && Bindings.POWER[key].isDown();
                if (pressed[i]!=down) Net.send(2,i,down?1:-d.activeTicks-1);
                pressed[i]=down;
            }
            for(int i=0;i<2;i++) {
                boolean down=play && claimed(i==1) && (i==0?mc.options.keyAttack:mc.options.keyUse).isDown();
                if (down!=mouse[i]) Net.send(7,i,down?1:0);
                mouse[i]=down;
            }
            if (play && mc.options.keyAttack.isDown()) attack();
        } else LockOn.clear();
        byte[] hud=new byte[14];
        hud[0]=(byte)Net.index(h);
        hud[1]=(byte)(menu?cursor+1:0);
        hud[2]=(byte)Math.clamp((int)d.energy,0,100);
        hud[3]=(byte)(d.activeSlot+1);
        hud[4]=(byte)((plain&(1<<cursor))==0?1:0);
        for(int i=0;i<6;i++) hud[5+i]=(byte)Math.clamp(100*d.cooldown[i]/Math.max(1,d.cooldownMax[i]),0,100);
        hud[11]=(byte)(LockOn.target()==null?0:1);
        hud[12]=(byte)(d.infinity?1:0);
        if (d.isActive(dev.ascendant.hero.frisk.FriskAbilities.FIGHT))
            hud[13]=(byte)(1+Math.clamp((int)(dev.ascendant.hero.frisk.FriskAbilities.bar(d.weapon,d.activeTicks)*100),0,100));
        WorldEffects.publish(mc,hud);
    }
}
