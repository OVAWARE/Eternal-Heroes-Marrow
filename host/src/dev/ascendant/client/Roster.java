package dev.ascendant.client;

import dev.ascendant.Ascendant;
import dev.ascendant.core.*;
import dev.ascendant.net.Net;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.*;
import static com.mojang.blaze3d.platform.InputConstants.*;

/** Portrait browser and detail pages. All controls work at the minimum GUI size. */
final class Roster extends Screen {
    private static final int WHITE=0xfff4f7ff, MUTED=0xffacc1dc, PANEL=0xff152039, GOLD=0xffffc556;
    private static final Path FILE=Path.of("config","ascendant","favourites.txt");
    private final Set<String> stars=new HashSet<>();
    private final List<String> groups=new ArrayList<>(List.of("all","favourites"));
    private final List<Hero> shown=new ArrayList<>();
    private int group, selected;
    private String query="";
    private boolean grid;

    Roster(Hero current) {
        super(Component.translatable("screen.ascendant.select"));
        if (Files.isRegularFile(FILE)) try { stars.addAll(Files.readAllLines(FILE)); }
        catch (java.io.IOException ex) { Ascendant.LOG.warn("Cannot read favourites",ex); }
        for (Hero hero:Heroes.all()) {
            String name=Controls.group(hero);
            if (!groups.contains(name)) groups.add(name);
        }
        filter();
        selected=Math.max(0,shown.indexOf(current));
        grid=current==null || !shown.contains(current);
    }
    private void filter() {
        shown.clear();
        for (Hero h:Heroes.all()) {
            if (Controls.hidden(h)) continue;
            if (group==1 && !stars.contains(h.id()) || group>=2 && !groups.get(group).equals(Controls.group(h))) continue;
            if (!query.isEmpty()) {
                StringBuilder words=new StringBuilder(h.displayName().getString()).append(' ').append(h.epithet().getString())
                    .append(' ').append(Component.translatable("hero.ascendant."+h.id()+".desc").getString());
                for (Ability a:h.abilities()) words.append(' ').append(a.displayName().getString()).append(' ').append(a.description().getString());
                if (!words.toString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) continue;
            }
            shown.add(h);
        }
        selected=0;
        if (shown.isEmpty()) grid=true;
    }
    private void star(Hero h) {
        if (!stars.remove(h.id())) stars.add(h.id());
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE,stars);
        } catch (java.io.IOException e) { Ascendant.LOG.warn("Cannot save favourites",e); }
        if (group==1) filter();
    }
    private void choose() {
        if (shown.isEmpty()) return;
        if (grid) { grid=false; return; }
        Hero h=shown.get(selected);
        if (Controls.locked(h)) return;
        Net.send(1,Net.index(h),0);
        onClose();
    }
    private void toggle() {
        if (shown.isEmpty()) return;
        int id=Net.index(shown.get(selected));
        Net.send(8,id,(Controls.plain&(1<<id))==0?0:1);
    }
    private void move(int step) {
        if (!shown.isEmpty()) selected=Math.floorMod(selected+step,shown.size());
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean keyPressed(KeyEvent e) {
        switch(e.key()) {
            case KEY_TAB -> grid=!grid || shown.isEmpty();
            case KEY_RETURN, KEY_NUMPADENTER -> choose();
            case KEY_RIGHT -> move(1);
            case KEY_LEFT -> move(-1);
            case KEY_DOWN -> move(grid?5:1);
            case KEY_UP -> move(grid?-5:-1);
            case KEY_BACKSPACE -> {
                if (grid && !query.isEmpty()) { query=query.substring(0,query.offsetByCodePoints(query.length(),-1)); filter(); }
            }
            case KEY_K -> { if (!grid) toggle(); }
            case KEY_ESCAPE -> { if (grid && !query.isEmpty()) { query=""; filter(); } else onClose(); }
            default -> { return super.keyPressed(e); }
        }
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (!grid || !e.isAllowedChatCharacter() || query.length()>=40) return false;
        query+=e.codepointAsString();
        filter();
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        move(dy>0?-1:1);
        return true;
    }
    private int left() { return (width-310)/2; }
    private int top() { return (height-222)/2; }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        int x=(int)e.x()-left(),y=(int)e.y()-top();
        if (x<0 || x>=310 || y<0 || y>=222) return false;
        if (y<24 && x<90) { grid=true; return true; }
        if (y<24 && x>234) { Net.send(1,0,0); onClose(); return true; }
        if (grid) {
            if (x<73 && y>=44) {
                int i=(y-44)/19;
                if (i<groups.size()) { group=i; filter(); }
            } else if (x>=75 && x<305 && y>=44 && y<194) {
                int i=(x-75)/46+5*((y-44)/50);
                if (i<shown.size()) {
                    selected=i;
                    if (e.button()==1) star(shown.get(i)); else choose();
                }
            }
        } else if (y>=181 && y<204) {
            if (x<104) toggle(); else if (x<181) star(shown.get(selected)); else choose();
        } else if (x<122 && y>26 && y<146) move(x<62?-1:1);
        return true;
    }
    private void portrait(GuiGraphicsExtractor g,Hero h,int x,int y,int size) {
        g.blit(Ascendant.id("textures/hero/"+h.id()+"/portrait.png"),x,y,x+size,y+size,0,1,0,1);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        int x=left(),y=top(),mx=g.mouseX()-x,my=g.mouseY()-y;
        g.fill(0,0,width,height,0xbf030712);
        g.fill(x,y,x+310,y+222,0xfb090f1d);
        g.fill(x,y,x+310,y+2,GOLD);
        g.text(font,"ALL HEROES",x+8,y+9,GOLD);
        g.centeredText(font,"ETERNAL",x+155,y+9,WHITE);
        g.text(font,"Clear hero",x+243,y+9,MUTED);
        if (grid) {
            g.fill(x+6,y+24,x+304,y+39,PANEL);
            g.text(font,query.isEmpty()?"Type to search heroes and powers":font.plainSubstrByWidth(query,282,true),x+12,y+28,query.isEmpty()?MUTED:WHITE);
            for (int i=0;i<groups.size() && i<8;i++) {
                int row=y+44+i*19;
                if (group==i) g.fill(x+6,row,x+70,row+17,PANEL);
                String label=i==0?"All":i==1?"Favourites":Component.translatableWithFallback("group.ascendant."+groups.get(i),groups.get(i)).getString();
                g.text(font,font.plainSubstrByWidth(label,60),x+9,row+4,group==i?GOLD:MUTED);
            }
            for (int i=0;i<shown.size();i++) {
                Hero h=shown.get(i);
                int u=x+75+i%5*46,v=y+44+i/5*50;
                boolean over=g.mouseX()>=u && g.mouseX()<u+46 && g.mouseY()>=v && g.mouseY()<v+50;
                g.fill(u,v,u+43,v+48,over || selected==i?h.primary():PANEL);
                portrait(g,h,u+3,v+2,37);
                g.centeredText(font,font.plainSubstrByWidth(h.displayName().getString(),41),u+21,v+39,WHITE);
                if (stars.contains(h.id())) g.text(font,"★",u+3,v+3,GOLD);
                if (Controls.locked(h)) g.fill(u,v,u+43,v+48,0x88000000);
            }
            if (shown.isEmpty()) g.centeredText(font,"No matches",x+189,y+114,MUTED);
            g.centeredText(font,"Enter  Details     Right click  Favourite     Esc  Back",x+155,y+207,MUTED);
        } else {
            Hero h=shown.get(selected);
            portrait(g,h,x+8,y+26,110);
            g.centeredText(font,h.displayName(),x+63,y+142,h.primary());
            g.centeredText(font,"<    "+(selected+1)+" / "+shown.size()+"    >",x+63,y+157,MUTED);
            g.text(font,font.plainSubstrByWidth(h.epithet().getString(),176),x+126,y+27,h.primary());
            int line=0;
            for (var text:font.split(Component.translatable("hero.ascendant."+h.id()+".desc"),175)) {
                if (line>=4) break;
                g.text(font,text,x+126,y+41+10*line++,MUTED);
            }
            for (int i=0;i<h.abilities().size();i++) {
                Ability a=h.ability(i);
                int v=y+82+i*16;
                g.blit(a.icon(),x+126,v,x+140,v+14,0,1,0,1);
                g.text(font,h.keys()[i]<0?"Z+X":font.plainSubstrByWidth(Bindings.POWER[h.keys()[i]].getTranslatedKeyMessage().getString(),20),x+144,v+3,h.primary());
                g.text(font,font.plainSubstrByWidth(a.displayName().getString(),134),x+165,v+3,WHITE);
                if (mx>=126 && my>=v-y && my<v-y+16)
                    g.setTooltipForNextFrame(font,List.of(a.description()),Optional.empty(),g.mouseX(),g.mouseY());
            }
            g.fill(x+6,y+181,x+103,y+202,PANEL);
            g.fill(x+106,y+181,x+178,y+202,PANEL);
            g.fill(x+181,y+181,x+304,y+202,h.primary());
            g.centeredText(font,"Costume "+((Controls.plain&(1<<Net.index(h)))==0?"ON":"OFF"),x+54,y+188,WHITE);
            g.centeredText(font,stars.contains(h.id())?"★ Saved":"Favourite",x+142,y+188,GOLD);
            g.centeredText(font,Controls.locked(h)?"Locked":"Select hero",x+242,y+188,WHITE);
            g.centeredText(font,"Tab  All heroes     K  Costume     Enter  Select",x+155,y+208,MUTED);
        }
    }
}
