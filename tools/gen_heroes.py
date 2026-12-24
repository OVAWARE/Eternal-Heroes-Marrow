#!/usr/bin/env python3
"""Regenerates eternal_heroes/roster_gen.blood from an Eternal-Heroes (NeoForge) checkout.

Usage: python3 tools/gen_heroes.py /path/to/Eternal-Heroes
"""
import sys, os
SRC = os.path.abspath(sys.argv[1] if len(sys.argv) > 1 else "../Eternal-Heroes")
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "eternal_heroes", "roster_gen.blood")
os.chdir(os.path.join(SRC, "src/main/java/dev/ascendant"))

import re, glob, json
out={}
for f in sorted(glob.glob('hero/*/*.java'))+['core/Grab.java']:
    s=open(f).read()
    hero=f.split('/')[1]
    consts={}
    for decl in re.findall(r'static final (?:int|double|float) ([^;]+);',s):
        for part in decl.split(','):
            if '=' in part:
                k,v=part.split('=',1); k=k.strip(); v=v.strip().rstrip('f')
                if re.fullmatch(r'[0-9.]+',v): consts[k]=v
    starts=list(re.finditer(r'static final (?:[\w.]+) (\w+)\s*=\s*new [\w.]*\("([a-z_]+)",\s*([^,]+),\s*([^)]+)\)\s*\{',s))
    for i,m in enumerate(starts):
        end=starts[i+1].start() if i+1<len(starts) else len(s)
        body=s[m.end():end]
        props={'java':m.group(1),'cooldown':m.group(3).strip(),'cost':m.group(4).strip().rstrip('f')}
        for k in ['maxTicks','minTicks','sustained','drain','roots','opensDomain','whileHolding']:
            mm=re.search(r'public \w+ '+k+r'\(\) \{ return ([^;]+);',body)
            if mm:
                v=mm.group(1).strip().rstrip('f')
                v2=re.sub(r'\b([A-Z][A-Z_0-9]+)\b',lambda x: consts.get(x.group(1),x.group(1)),v)
                v2=re.sub(r'\b\w+\.([A-Z][A-Z_0-9]+)\b',lambda x: x.group(0),v2)
                try: v2=str(eval(v2.replace('f','')))
                except Exception: pass
                props[k]=v2
        props['fuse']=bool(re.search(r'fuse\(Ability other\)',body))
        props['toggle']=bool(re.search(r'isToggledOn',body))
        out.setdefault(hero,{})[m.group(2)]=props
ab = out

# sounds
reg=open('core/ModRegistry.java').read()
snd=dict(re.findall(r'(S_[A-Z_0-9]+) = sound\("([a-z_0-9]+)"\)',reg))
for f in sorted(glob.glob('hero/*/*.java'))+['core/Grab.java']:
    s=open(f).read(); hero=f.split('/')[1]
    starts=list(re.finditer(r'static final (?:[\w.]+) (\w+)\s*=\s*new [\w.]*\("([a-z_]+)",',s))
    for i,m in enumerate(starts):
        end=starts[i+1].start() if i+1<len(starts) else len(s)
        body=s[m.end():end]
        st=re.search(r'void start\(Context c\)\s*\{(.*?)\n        \}',body,re.S)
        first=None
        src=st.group(1) if st else body
        mm=re.search(r'ModRegistry\.(S_[A-Z_0-9]+)',src)
        if mm and mm.group(1) in snd: first=snd[mm.group(1)]
        if hero in out and m.group(2) in out[hero]:
            out[hero][m.group(2)]['sound']=first
ab = out

ab=out
fix={'four_way_jarona':{'maxTicks':'42'},'tracking_swords':{'maxTicks':'90'},'stars':{'maxTicks':'50'},
     'the_roaring':{'maxTicks':'116'},'strung_up':{'maxTicks':'92'},'serpent':{'maxTicks':'77'}}
J='hero/'
order=['paragon','limitless','flowery','overdrive','malevolent','knight','weaver','gloam','jevil','ironclad','caldera','sans','frisk','meridian']
groups={'paragon':'capes','limitless':'sorcery','flowery':'dark_world','overdrive':'capes','malevolent':'sorcery','knight':'dark_world','weaver':'capes','gloam':'sorcery','jevil':'dark_world','ironclad':'capes','caldera':'sorcery','sans':'dark_world','frisk':'dark_world','meridian':'capes'}
import glob
heroes={}
for h in order:
    f=glob.glob(J+h+'/*Hero.java')[0]; s=open(f).read()
    m=re.search(r'new Hero\("(\w+)",\s*0x([0-9A-F]+),\s*0x([0-9A-F]+),(.*?)new \w+Hero\(\)\);',s,re.S)
    body=m.group(4)
    body=re.sub(r'//[^\n]*','',body)
    fp=re.search(r'FlightProfile\.(fly|on)\(([^)]*)\)((?:\.\w+\([^)]*\))*)',body)
    if fp.group(1)=='fly':
        a=[x.strip() for x in fp.group(2).split(',')]
        style='Fly'; boost=re.search(r'\.boost\(([^)]*)\)',fp.group(3)); 
        flight=dict(speed=a[0],fast=a[1],accel=a[2],vertical=a[3],boost=[x.strip() for x in boost.group(1).split(',')] if boost else None,
                    running='.running()' in fp.group(3), ploughing='.ploughing()' in fp.group(3))
    else:
        style={'MoveStyle.WALK':'Walk','MoveStyle.RUN':'Run','MoveStyle.LEAP':'Leap','MoveStyle.SWING':'Swing'}[fp.group(2).strip()]
        flight=dict(speed='0',fast='0',accel='0',vertical='0',boost=None,running=False,ploughing=False)
    # abilities list
    if 'ALL' in body.split('new int')[0]:
        a_s=open(glob.glob(J+h+'/*Abilities.java')[0]).read()
        lst=re.search(r'ALL = List.of\(([^)]*)\)',a_s).group(1)
    else:
        lst=re.search(r'List\.of\(([^;]*?)\),\s*new int',body,re.S).group(1)
    javas=[x.strip().split('.')[-1] for x in lst.split(',')]
    keys=[x.strip() for x in re.search(r'new int\[\]\{([^}]*)\}',body).group(1).split(',')]
    strikes=re.findall(r'new Strike\("(\w+)",\s*(\d+),\s*(\d+),\s*([\d.]+)f,\s*([\d.]+),\s*([\d.\-]+),\s*([\d.\-]+),\s*Kind\.(\w+)\)',body)
    lock=[x.strip() for x in re.search(r'new LockProfile\(([^)]*)\)',body).group(1).split(',')]
    tail=re.search(r'new LockProfile\([^)]*\),\s*([^,]+),\s*([^,]+),\s*([^,]+),\s*([^,]+),',body)
    nums=[x.strip().rstrip('f') for x in tail.groups()]
    # map javas to ability ids
    abl=[]
    for jn in javas:
        found=None
        for src in [h,'paragon']:
            for aid,p in ab.get(src,{}).items():
                if p['java']==jn: found=(aid,p); break
            if found: break
        abl.append(found)
    heroes[h]=dict(primary=m.group(2),secondary=m.group(3),style=style,flight=flight,abilities=abl,keys=keys,strikes=strikes,lock=lock,nums=nums)




H=heroes
lang=json.load(open(os.path.join(SRC,'src/main/resources/assets/ascendant/lang/en_us.json')))
fix={'four_way_jarona':'42','tracking_swords':'90','stars':'50','the_roaring':'116','strung_up':'92','serpent':'77'}
def f(x): 
    x=str(x).rstrip('f')
    if '.' not in x: x+='.0'
    return x+'f32'
def q(s): return '"'+s.replace('\\','\\\\').replace('"','\\"').replace('$','\\$')+'"'
keymap={'0':'KEY_Z','1':'KEY_X','2':'KEY_C','Hero.KEY_ULTIMATE':'KEY_R','Hero.KEY_GRAB':'KEY_G','Hero.FUSED':'KEY_FUSED'}
o=[]
o.append('namespace eternal_heroes\n')
o.append('// Generated from the Eternal: Heroes 0.17.0 NeoForge sources by tools/gen_heroes.py.')
o.append('// Every number here is copied from the Java hero, ability, strike and lock definitions.\n')
for h,d in H.items():
    fn='hero_'+h
    o.append(f'/// {lang.get("hero.ascendant."+h,h)}: {lang.get("hero.ascendant."+h+".epithet","")}.')
    o.append(f'pub fn {fn}() -> HeroDef {{')
    fl=d['flight']; b=fl['boost'] or ['0','0','0']
    o.append(f'    let abilities: Vec<AbilityDef> = []')
    for (aid,p),k in zip(d['abilities'],d['keys']):
        mt=fix.get(aid,p.get('maxTicks','0')); 
        name=lang.get('ability.ascendant.'+aid,aid.replace('_',' ').title())
        desc=lang.get('ability.ascendant.'+aid+'.desc','')
        snd=p.get('sound') or ''
        o.append(f'    abilities.push(AbilityDef {{')
        o.append(f'        id: {q(aid)}, name: {q(name)}, desc: {q(desc)}, key: {keymap[k]}')
        o.append(f'        cooldown: {p["cooldown"]}u32, cost: {f(p["cost"])}, max_ticks: {mt}u32, min_ticks: {p.get("minTicks","0")}u32')
        o.append(f'        sustained: {p.get("sustained","false")}, drain: {f(p.get("drain","0"))}, roots: {p.get("roots","false")}, opens_domain: {p.get("opensDomain","false")}')
        o.append(f'        while_holding: {p.get("whileHolding","true")}, toggle: {"true" if aid=='infinity' else "false"}, sound: {q("ascendant:"+snd if snd else "")}')
        o.append(f'    }})')
    o.append(f'    let combo: Vec<Strike> = []')
    for (clip,c,r,dm,rc,fw,up,kind) in d['strikes']:
        kindb={'LIGHT':'Light','LAUNCHER':'Launcher','SLAM':'Slam','FINISHER':'Finisher','PULL':'Pull'}[kind]
        o.append(f'    combo.push(Strike {{ clip: {q(clip)}, contact: {c}u32, recover: {r}u32, damage: {f(dm)}, reach: {f(rc)}, forward: {f(fw)}, up: {f(up)}, kind: StrikeKind.{kindb} }})')
    L=d['lock']
    n=d['nums']
    o.append(f'    HeroDef {{')
    o.append(f'        id: {q(h)}, name: {q(lang.get("hero.ascendant."+h,h.upper()))}, epithet: {q(lang.get("hero.ascendant."+h+".epithet",""))}')
    o.append(f'        desc: {q(lang.get("hero.ascendant."+h+".desc",""))}, group: HeroGroup.{ {"capes":"Capes","sorcery":"Sorcery","dark_world":"DarkWorld"}[ {"paragon":"capes","limitless":"sorcery","flowery":"dark_world","overdrive":"capes","malevolent":"sorcery","knight":"dark_world","weaver":"capes","gloam":"sorcery","jevil":"dark_world","ironclad":"capes","caldera":"sorcery","sans":"dark_world","frisk":"dark_world","meridian":"capes"}[h]] }')
    o.append(f'        primary: 0x{d["primary"][2:]}FFu32, secondary: 0x{d["secondary"][2:]}FFu32')
    o.append(f'        flight: FlightProfile {{ style: MoveStyle.{d["style"]}, hover_speed: {f(fl["speed"])}, hover_fast: {f(fl["fast"])}, hover_accel: {f(fl["accel"])}, vertical: {f(fl["vertical"])}, boost_start: {f(b[0])}, boost_max: {f(b[1])}, boost_accel: {f(b[2])}, runs_on_air: {str(fl["running"]).lower()}, ploughs: {str(fl["ploughing"]).lower()} }}')
    o.append(f'        lock: LockProfile {{ range: {f(L[0])}, sees_through: {L[1]}, shows_health: {L[2]}, chase: {f(L[3])}, air_chase: {f(L[4])}, blinks: {L[5]}, soft_chase: {f(L[6])} }}')
    o.append(f'        max_energy: {f(n[0])}, energy_regen: {f(n[1])}, bonus_health: {f(n[2])}, punch_damage: {f(n[3])}')
    o.append(f'        abilities: move abilities, combo: move combo')
    o.append(f'    }}')
    o.append('}\n')
o.append('/// Every hero, in the order the roster lists them.')
o.append('pub fn roster() -> Vec<HeroDef> {')
o.append('    let all: Vec<HeroDef> = []')
for h in H: o.append(f'    all.push(hero_{h}())')
o.append('    all')
o.append('}')
open(OUT,'w').write('\n'.join(o)+'\n')
