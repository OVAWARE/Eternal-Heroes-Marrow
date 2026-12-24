package dev.ascendant.core;

import dev.ascendant.Ascendant;
import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

/** Server settings shared by the command dispatcher and the ability implementations. */
public final class AscendantConfig {
    private static final Path FILE = Path.of("config", "ascendant", "server.properties");
    private static final Properties settings = load();
    public static final Value<Boolean> BLOCK_DAMAGE = new Value<>("blockDamage", flag("blockDamage",true));
    public static final Value<Boolean> FREE_CASTING = new Value<>("freeCasting", flag("freeCasting",false));
    public static final Value<Double> DAMAGE_SCALE = new Value<>("damageScale", scale());

    private static Properties load() {
        Properties props = new Properties();
        if (Files.isRegularFile(FILE)) try (var input = Files.newInputStream(FILE)) {
            props.load(input);
        } catch (IOException | IllegalArgumentException e) {
            Ascendant.LOG.warn("Failed to load {}",FILE,e);
        }
        return props;
    }
    private static boolean flag(String key,boolean fallback) {
        return Boolean.parseBoolean(settings.getProperty(key,Boolean.toString(fallback)));
    }
    private static double scale() {
        try {
            double value=Double.parseDouble(settings.getProperty("damageScale","1"));
            if (Double.isFinite(value)) return Math.clamp(value,0,100);
        } catch (NumberFormatException e) {
            Ascendant.LOG.warn("Invalid damageScale in {}",FILE);
        }
        return 1;
    }
    public static float damage(float base) { return (float)(base * DAMAGE_SCALE.get()); }

    public static final class Value<T> {
        private final String key;
        private T value;
        Value(String key,T value) { this.key=key; this.value=value; }
        public T get() { return value; }
        public void set(T value) { this.value=value; }
        public void save() {
            settings.setProperty(key,value.toString());
            try {
                Files.createDirectories(FILE.getParent());
                try (var out=Files.newOutputStream(FILE)) { settings.store(out,"Eternal Heroes"); }
            } catch (IOException e) { Ascendant.LOG.error("Failed to save {}",FILE,e); }
        }
    }
}
