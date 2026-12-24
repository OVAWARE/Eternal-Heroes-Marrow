package dev.ascendant.net;
import dev.ascendant.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.marrow.mc264.MarrowPayload;
import java.nio.ByteBuffer;
import net.minecraft.network.protocol.common.*;
import net.minecraft.server.network.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import java.util.*;
public final class Net {
    public record Access(java.util.Set<String> open, java.util.Set<String> plain, java.util.Optional<net.minecraft.network.chat.Component> source, boolean dressed) {}
    // Marrow's pre-registered raw carrier. Only consume our protocol and version.
    private static final int MAGIC = 0x45485201;
    private static MarrowPayload packet(ByteBuffer b) {
        return new MarrowPayload(MarrowPayload.typeFor("marrow:raw"),Arrays.copyOf(b.array(),b.position()));
    }
    public static ByteBuffer read(Object payload) {
        if (!(payload instanceof MarrowPayload mp) || !mp.type().id().toString().equals("marrow:raw") || mp.data().length < 5) return null;
        ByteBuffer b = ByteBuffer.wrap(mp.data());
        return b.getInt() == MAGIC ? b : null;
    }
    public static void send(int op,int a,int b) {
        dev.ascendant.client.Controls.send(packet(ByteBuffer.allocate(13).putInt(MAGIC).put((byte)op).putInt(a).putInt(b)));
    }
    public static void plow(List<BlockPos> blocks) {
        if (blocks.isEmpty() || blocks.size()>128) return;
        ByteBuffer b = ByteBuffer.allocate(5+8*blocks.size()).putInt(MAGIC).put((byte)10);
        for (BlockPos pos:blocks) b.putLong(pos.asLong());
        dev.ascendant.client.Controls.send(packet(b));
    }
    public static boolean receive(ServerCommonPacketListenerImpl listener,ServerboundCustomPayloadPacket payload) {
        ByteBuffer b = read(payload.payload());
        if (b==null) return false;
        if (!(listener instanceof ServerGamePacketListenerImpl game)) return true;
        ServerPlayer player = game.player;
        player.level().getServer().execute(() -> {
            if (player.isRemoved() || !player.isAlive()) return;
            int op = b.get();
            if (op==10 && b.remaining()<=1024 && b.remaining()%8==0) {
                List<BlockPos> blocks = new ArrayList<>();
                while (b.hasRemaining()) blocks.add(BlockPos.of(b.getLong()));
                Plow.server(player,blocks);
                return;
            }
            if (b.remaining()!=8) return;
            int a = b.getInt(), value = b.getInt();
            HeroData d = HeroData.get(player);
            switch (op) {
                case 1 -> { if (a>=0 && a<=Heroes.all().size()) HeroServer.selectHero(player, a==0 ? "" : Heroes.all().get(a-1).id()); }
                case 2 -> { if (d.hero()!=null && d.hero().ability(a)!=null) HeroServer.abilityInput(player,a,value>0,Math.clamp(-value,0,d.activeTicks+3)); }
                case 3 -> HeroServer.flightInput(player,a);
                case 4 -> HeroServer.blink(player,a);
                case 5 -> HeroServer.lock(player,a);
                case 6 -> HeroServer.punch(player,a,value);
                case 7 -> HeroServer.mouse(player,a!=0,value!=0);
                case 8 -> { if (a>0 && a<=Heroes.all().size()) HeroServer.costume(player,Heroes.all().get(a-1).id(),value!=0); }
                case 9 -> dev.ascendant.hero.flowery.Flowery.feint(player);
            }
        });
        return true;
    }
    public static int index(Hero h) { return h==null ? 0 : Heroes.all().indexOf(h)+1; }
    public static void roster(ServerPlayer p) {
        if (p.connection==null) return;
        HeroData d=HeroData.get(p);
        ByteBuffer b=ByteBuffer.allocate(15*256+13).putInt(MAGIC).put((byte)3).putLong(0);
        int hidden=0, locked=0;
        for (Hero hero:Heroes.all()) {
            var rule=dev.ascendant.data.HeroPacks.rules(hero);
            if (!dev.ascendant.data.Grants.available(d,hero)) {
                locked |= 1<<index(hero);
                if (rule.menu()==dev.ascendant.data.HeroRules.Menu.HIDDEN) hidden |= 1<<index(hero);
            }
            byte[] name=rule.group().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            int n=Math.min(255,name.length);
            b.put((byte)n).put(name,0,n);
        }
        b.putInt(5,hidden).putInt(9,locked);
        p.connection.send(new ClientboundCustomPayloadPacket(packet(b)));
    }
    public static void syncState(ServerPlayer p) {
        HeroData d=HeroData.get(p);
        ByteBuffer b=ByteBuffer.allocate(128).putInt(MAGIC).put((byte)1).putInt(p.getId());
        b.put((byte)index(d.hero())).put((byte)d.flight.ordinal()).put((byte)d.activeSlot).putInt(d.activeTicks)
         .putFloat(d.energy).putInt(d.held==null ? -1 : d.held.getId()).putInt(d.frisk())
         .putInt(d.omega).putInt(d.petals).putInt(d.friendNext).putInt(d.act).putInt(d.chain).putInt(d.element).putInt(d.stop)
         .put((byte)((d.infinity?1:0)|(d.costume?2:0)|(d.focused?4:0)|(d.winding?8:0)|(d.seeking?16:0)));
        for (int i=0;i<6;i++) b.putInt(d.cooldown[i]).putInt(d.cooldownMax[i]);
        int plain=0;
        for (Hero h:Heroes.all()) if (d.plain.contains(h.id())) plain |= 1<<index(h);
        b.putInt(plain);
        var update = new ClientboundCustomPayloadPacket(packet(b));
        if (p.connection!=null) p.connection.send(update);
        if (d.dirty || p.tickCount%20==0) for (var other:p.level().players())
            if (other!=p && other.distanceToSqr(p)<256*256) other.connection.send(update);
    }
    public static void anim(ServerPlayer p,String anim) {
        byte[] clip=anim.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var data=ByteBuffer.allocate(9+clip.length).putInt(MAGIC).put((byte)2).putInt(p.getId()).put(clip);
        var update=new ClientboundCustomPayloadPacket(packet(data));
        for (var other:p.level().players()) if (other.distanceToSqr(p)<256*256) other.connection.send(update);
    }
    public static void voice(ServerPlayer p, Voice v) {
        if(v.caption) p.sendSystemMessage(v.text(),true);
        p.playSound(v.sound.get(),1,1);
    }
    public static void trace(dev.ascendant.entity.PowerEntity e) {
        if (e.level() instanceof ServerLevel l && e.owner()!=null)
            dust(l,e.position(),e.owner(),4,0.22);
    }
    private static void dust(ServerLevel l,Vec3 pos,Entity source,int count,double radius) {
        Hero h = source instanceof ServerPlayer p ? HeroData.get(p).hero() : null;
        int color = h==null ? 0xffffff : (l.getGameTime()%4<2 ? h.primary() : h.secondary());
        l.sendParticles(new DustParticleOptions(color & 0xffffff,1.25f),pos.x,pos.y,pos.z,count,radius,radius,radius,0.02);
    }
    public static void fx(ServerLevel l,Fx f,Vec3 pos,Vec3 dir,float scale,Entity source) { fx(l,f,pos,dir,scale,source,0); }
    public static void fx(ServerLevel l,Fx f,Vec3 pos,Vec3 dir,float scale,Entity source,int data) {
        dust(l,pos,source,Math.clamp((int)(12*scale),3,48),Math.clamp(scale*0.4,0.1,3));
    }
}
