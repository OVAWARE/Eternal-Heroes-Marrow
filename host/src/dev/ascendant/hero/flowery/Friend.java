package dev.ascendant.hero.flowery;

/** Flowery's six companions, in the order they answer. */
public enum Friend {
    ORANGE(0xFF8A24), GREEN(0x55D943), SETH(0xB05CFF), AQUA(0x66E6F5), BLUE(0x4068FF), YELLOW(0xFFD935);

    public static final int COUNT = 6, ALL = (1 << COUNT) - 1;
    public final int rgb;

    Friend(int rgb) { this.rgb = rgb; }

    public static Friend byId(int id) { return values()[Math.floorMod(id, COUNT)]; }
}
