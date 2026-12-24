package dev.ascendant.client;

import dev.ascendant.core.*;
import dev.ascendant.entity.*;
import dev.ascendant.hero.ironclad.IroncladAbilities;
import dev.ascendant.hero.paragon.ParagonAbilities;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.nio.ByteBuffer;

/** One bounded world snapshot. Keep float offsets local to preserve distant-world precision. */
final class WorldEffects {
    private static final ByteBuffer buf=ByteBuffer.allocate(38+96*32);
    private static Vec3 origin;

    static void publish(Minecraft mc,byte[] hud) {
        origin=mc.player.position();
        buf.clear().put(hud).putDouble(origin.x).putDouble(origin.y).putDouble(origin.z);
        beams(mc.player);
        for (var entity:mc.level.entitiesForRendering()) {
            if (buf.remaining()<32) break;
            if (entity==mc.player || entity.distanceToSqr(origin)>128*128) continue;
            if (entity instanceof Player p) beams(p);
            if (!(entity instanceof PowerEntity e)) continue;
            Vec3 pos=e.position();
            if (e instanceof BlasterEntity b && b.firing(0)) {
                line(b.mouth(0),b.mouth(0).add(b.aim().scale(BlasterEntity.RANGE)),b.size()*0.45f,0x95eaffff);
            } else if (e instanceof ThreadEntity t && t.from()!=null) {
                line(t.from().getBoundingBox().getCenter(),pos,0.035f,0xedefffff);
            } else if (e instanceof BoneEntity b) {
                Vec3 dir=b.mode()==BoneEntity.SHOT?b.getDeltaMovement().normalize():b.way();
                line(pos,pos.add(dir.scale(b.length()*b.out(0))),0.16f,0xfafaffff);
            } else if (e instanceof SlashEntity s) {
                Vec3 axis=s.frame()[0].scale(s.width()*0.5);
                line(pos.subtract(axis),pos.add(axis),0.08f,0xffb4caff);
            } else if (e instanceof SwordRing s) {
                for(int i=0;i<SwordRing.COUNT;i++) {
                    Vec3 tip=pos.add(s.offset(i,s.tickCount,0));
                    line(tip,tip.subtract(s.aim(i,s.tickCount).scale(1.7)),0.12f,0xd6b3ffff);
                }
            } else if (e instanceof FoldEntity f) {
                line(pos,f.to(),0.08f,0x72faffff);
            } else if (e instanceof GateEntity g) {
                circle(pos,g.wide(0)*GateEntity.RADIUS,0x72faffff,true);
                circle(g.far(),g.wide(0)*GateEntity.RADIUS,0xe2ffffff,true);
            } else if (e instanceof Domain d) {
                circle(pos,d.radius(0),0xb68affff,false);
            } else if (e instanceof BlueOrb || e instanceof RedOrb || e instanceof PurpleOrb) {
                int color=e instanceof BlueOrb ? 0x3095ffff : e instanceof RedOrb ? 0xff273aff : 0xba4fffff;
                circle(pos,e.getBbWidth(),color,true);
                circle(pos,e.getBbWidth(),color,false);
            } else if (e.getDeltaMovement().lengthSqr()>0.05) {
                line(pos,pos.subtract(e.getDeltaMovement()),0.07f,0xffdc95ff);
            }
        }
        com.marrow.mc264.Mc264Adapter.active().runtime().pushNetS2c("ascendant:hud",buf.array(),0,buf.position());
    }
    private static void beams(Player p) {
        HeroData d=HeroData.get(p);
        Vec3 eye=p.getEyePosition(),dir=p.getLookAngle();
        if (d.isActive(ParagonAbilities.HEAT_VISION) && d.activeTicks>=ParagonAbilities.HEAT_WINDUP) {
            Vec3 end=Combat.ray(p,eye,dir,ParagonAbilities.HEAT_RANGE,0.15,e->Combat.canHarm(p,e)).getLocation();
            Vec3 side=dir.cross(new Vec3(0,1,0)).normalize().scale(0.105);
            for (int sign : new int[]{-1,1}) {
                Vec3 start=eye.add(side.scale(sign)).add(dir.scale(0.25));
                line(start,end,d.focused?0.045f:0.085f,0xff2315ff);
                line(start,end,0.023f,0xffebcaff);
            }
        } else if (d.isActive(IroncladAbilities.UNIBEAM) && d.activeTicks>=IroncladAbilities.WINDUP) {
            Vec3 end=Combat.clip(p,eye,eye.add(dir.scale(IroncladAbilities.BEAM_RANGE))).getLocation();
            line(p.position().add(0,1.25,0),end,0.65f,0x58daffff);
            line(p.position().add(0,1.25,0),end,0.24f,0xffffffff);
        }
    }
    private static void circle(Vec3 center,double radius,int color,boolean upright) {
        if (radius<=0.01 || buf.remaining()<20*32) return;
        Vec3 last=center.add(radius,0,0);
        for(int i=1;i<=20;i++) {
            double angle=i*Math.PI/10, y=radius*Math.sin(angle);
            Vec3 next=center.add(radius*Math.cos(angle),upright?y:0,upright?0:y);
            line(last,next,0.07f,color);
            last=next;
        }
    }
    private static void line(Vec3 a,Vec3 b,float width,int color) {
        if (buf.remaining()<32 || a.distanceToSqr(b)<0.00001) return;
        offset(a);
        offset(b);
        buf.putFloat(width).putInt(color);
    }
    private static void offset(Vec3 p) {
        buf.putFloat((float)(p.x-origin.x)).putFloat((float)(p.y-origin.y)).putFloat((float)(p.z-origin.z));
    }
}
