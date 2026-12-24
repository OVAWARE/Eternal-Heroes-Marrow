package dev.ascendant.client;

import dev.ascendant.Ascendant;
import net.minecraft.client.KeyMapping;
import static com.mojang.blaze3d.platform.InputConstants.*;
import java.util.Arrays;

/** Install before Options loads its saved key bindings. Minecraft 26.4 uses SDL scan codes. */
public final class Bindings {
    private static final KeyMapping.Category CATEGORY=KeyMapping.Category.register(Ascendant.id("heroes"));
    static final KeyMapping SELECT=key("select",KEY_H), LOCK=key("lock_on",KEY_V);
    static final KeyMapping[] POWER={
        key("ability_1",KEY_Z),key("ability_2",KEY_X),key("ability_3",KEY_C),
        key("ultimate",KEY_R),key("grab",KEY_G)
    };
    private static KeyMapping key(String name,int code) {
        return new KeyMapping("key.ascendant."+name,code,CATEGORY);
    }
    public static KeyMapping[] append(KeyMapping[] vanilla) {
        int n=vanilla.length;
        KeyMapping[] all=Arrays.copyOf(vanilla,n+2+POWER.length);
        all[n]=SELECT;
        all[n+1]=LOCK;
        System.arraycopy(POWER,0,all,n+2,POWER.length);
        return all;
    }
}
