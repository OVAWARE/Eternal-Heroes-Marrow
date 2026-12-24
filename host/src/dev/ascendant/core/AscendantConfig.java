package dev.ascendant.core;

public final class AscendantConfig {
    public static final Value<Boolean> BLOCK_DAMAGE = new Value<>("blockDamage", true);
    public static final Value<Boolean> FREE_CASTING = new Value<>("freeCasting", false);
    public static final Value<Double> DAMAGE_SCALE = new Value<>("damageScale", 1.0);
    public static float damage(float base) { return (float)(base * DAMAGE_SCALE.get()); }

    public static final class Value<T> {
        private final String key;
        private T value;
        Value(String key, T value) { this.key = "ascendant." + key; this.value = value; }
        public T get() { return value; }
        public void set(T value) { this.value = value; }
        public void save() { System.setProperty(key, value.toString()); }
    }
}
