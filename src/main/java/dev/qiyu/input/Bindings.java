package dev.qiyu.input;

import java.util.*;
import java.util.function.IntPredicate;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Alternate input for the same vanilla action. Never synthesize a click or a packet. */
public final class Bindings {
    private static final String PREFIX="alternate.";
    private static final Map<String,Integer> extra=new HashMap<>();
    private static final KeyBinding[] byCode=new KeyBinding[356];
    private static final boolean[] down=new boolean[356];

    private static boolean valid(int code) {
        return code!=0 && code>=-100 && code<256 && code!=Keyboard.KEY_ESCAPE
            && code!=Keyboard.KEY_RSHIFT && code!=Keyboard.KEY_H && code!=Keyboard.KEY_LMENU;
    }
    public static void load(Properties p) {
        extra.clear();
        for (String name:p.stringPropertyNames()) if (name.startsWith(PREFIX)) {
            try {
                int code=Integer.parseInt(p.getProperty(name));
                if (valid(code)) extra.put(name.substring(PREFIX.length()),code);
            } catch (NumberFormatException ignored) {}
        }
    }
    public static void save(Properties p) {
        for (Map.Entry<String,Integer> e:extra.entrySet())
            p.setProperty(PREFIX+e.getKey(),e.getValue().toString());
    }
    public static int alternate(KeyBinding key) {
        return extra.getOrDefault(key.getKeyDescription(),0);
    }
    // Restore each binding independently so releasing either key leaves the other held.
    public static void restoreHeld(KeyBinding key,IntPredicate physicalDown) {
        int main=key.getKeyCode(),second=alternate(key);
        if (main!=0 && physicalDown.test(main)) KeyBinding.setKeyBindState(main,true);
        if (second!=0 && physicalDown.test(second)) KeyBinding.setKeyBindState(second,true);
    }
    public static boolean assign(KeyBinding[] keys,KeyBinding key,boolean second,int code) {
        if (code!=0) {
            if (!valid(code)) return false;
            for (KeyBinding k:keys) {
                if ((key!=k || second) && k.getKeyCode()==code) return false;
                if ((key!=k || !second) && alternate(k)==code) return false;
            }
        }
        if (!second) key.setKeyCode(code);
        else if (code==0) extra.remove(key.getKeyDescription());
        else extra.put(key.getKeyDescription(),code);
        KeyBinding.unPressAllKeys();
        KeyBinding.resetKeyBindingArrayAndHash();
        refresh(keys);
        return true;
    }
    public static void refresh(KeyBinding[] keys) {
        clear();
        Arrays.fill(byCode,null);
        Set<Integer> used=new HashSet<>();
        for (KeyBinding k:keys) used.add(k.getKeyCode());
        for (KeyBinding k:keys) {
            int code=alternate(k);
            if (code==0) continue;
            if (used.add(code)) byCode[code+100]=k;
            else extra.remove(k.getKeyDescription());
        }
    }
    public static void clear() { Arrays.fill(down,false); }
    public static KeyBinding resolve(KeyBinding main,int code) {
        return main!=null || code< -100 || code>=256 ? main : byCode[code+100];
    }
    public static boolean held(boolean pressed,int code,KeyBinding key) {
        if (code< -100 || code>=256) return pressed;
        down[code+100]=pressed;
        int other=key.getKeyCode()==code ? alternate(key) : key.getKeyCode();
        return pressed || (other!=0 && other>=-100 && other<256 && down[other+100]);
    }
    public static boolean polled(boolean pressed,KeyBinding key) {
        if (pressed) return true;
        int code=alternate(key);
        return code<0 ? Mouse.isButtonDown(code+100) : code>0 && Keyboard.isKeyDown(code);
    }
    public static int matchingKey(KeyBinding key) {
        int code=alternate(key);
        return code>0 && code==Keyboard.getEventKey() ? code : key.getKeyCode();
    }
}
