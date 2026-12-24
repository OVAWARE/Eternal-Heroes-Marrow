package dev.ascendant.core;

import dev.ascendant.hero.caldera.CalderaHero;
import dev.ascendant.hero.flowery.FloweryHero;
import dev.ascendant.hero.frisk.FriskHero;
import dev.ascendant.hero.gloam.GloamHero;
import dev.ascendant.hero.ironclad.IroncladHero;
import dev.ascendant.hero.jevil.JevilHero;
import dev.ascendant.hero.knight.KnightHero;
import dev.ascendant.hero.limitless.LimitlessHero;
import dev.ascendant.hero.malevolent.MalevolentHero;
import dev.ascendant.hero.overdrive.OverdriveHero;
import dev.ascendant.hero.paragon.ParagonHero;
import dev.ascendant.hero.sans.SansHero;
import dev.ascendant.hero.crease.CreaseHero;
import dev.ascendant.hero.meridian.MeridianHero;
import dev.ascendant.hero.weaver.WeaverHero;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everybody there is, in the order they turned up. */
public final class Heroes {
    private static final Map<String, Hero> BY_ID = new LinkedHashMap<>();

    public static final Hero PARAGON = register(ParagonHero.define());
    public static final Hero LIMITLESS = register(LimitlessHero.define());
    public static final Hero FLOWERY = register(FloweryHero.define());
    public static final Hero OVERDRIVE = register(OverdriveHero.define());
    public static final Hero MALEVOLENT = register(MalevolentHero.define());
    public static final Hero KNIGHT = register(KnightHero.define());
    public static final Hero WEAVER = register(WeaverHero.define());
    public static final Hero GLOAM = register(GloamHero.define());
    public static final Hero JEVIL = register(JevilHero.define());
    public static final Hero IRONCLAD = register(IroncladHero.define());
    public static final Hero CALDERA = register(CalderaHero.define());
    public static final Hero SANS = register(SansHero.define());
    public static final Hero FRISK = register(FriskHero.define());
    public static final Hero MERIDIAN = register(MeridianHero.define());
    public static final Hero CREASE = register(CreaseHero.define());

    private Heroes() {}

    /** Forces class init in a well-defined place. */
    public static void bootstrap() {}

    /** Other mods can add their own from their constructor. */
    public static Hero register(Hero hero) {
        BY_ID.put(hero.id(), hero);
        return hero;
    }

    public static Hero get(String id) {
        return BY_ID.get(id);
    }

    public static List<Hero> all() {
        return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
    }
}
