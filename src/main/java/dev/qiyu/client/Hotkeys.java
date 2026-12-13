package dev.qiyu.client;

import static dev.qiyu.client.Option.*;
import org.lwjgl.input.*;

public final class Hotkeys {
    private static final Option[] MODULES={SPRINT,RAW,BLUR,FPS,CPS,NICK,KEYS,SHOW_SCORE,
        POT_COUNT,SOUP,PEARL,REACH,COMBO,POTION_HUD,SATURATION,NAMES,CROSS,CHAT_KEY,LOOK,BRIGHT,TIME,WEATHER,CUSTOM_FX,GLINT,FIRE};
    private static final int[] codes=new int[MODULES.length];
    public static void reload(){
        for(int i=0;i<codes.length;i++){
            Option o=MODULES[i];
            int k=number("hot."+o,o==LOOK?Keyboard.KEY_LMENU:o==CHAT_KEY?Keyboard.KEY_H:0);
            codes[i]=k>=-100 && k<256 && k!=Keyboard.KEY_RSHIFT?k:0;
        }
    }
    public static int get(Option o){
        for(int i=0;i<codes.length;i++)if(MODULES[i]==o)return codes[i];
        return Integer.MIN_VALUE;
    }
    public static boolean bind(Option o,int k){
        if(get(o)==Integer.MIN_VALUE || k==Keyboard.KEY_RSHIFT || k<=-101 || k>255)return false;
        for(int i=0;i<codes.length;i++)if(k!=0 && codes[i]==k && MODULES[i]!=o)return false;
        extra.setProperty("hot."+o,""+k); reload(); return true;
    }
    public static boolean held(Option o){
        int k=get(o);
        return k>0?Keyboard.isKeyDown(k):k>=-100 && k<0 && k+100<Mouse.getButtonCount() && Mouse.isButtonDown(k+100);
    }
    public static void toggle(Option o){
        String key="last."+o;
        if(o.on())extra.setProperty(key,""+o.v);
        o.set(o.on()?0:Math.max(1,number(key,o==BLUR?35:1)));
        if(o==CHAT_KEY || o==CHAT)Hooks.resetChat();
    }
    public static void press(int key,boolean down){
        if(key==0)return;
        for(int i=0;i<codes.length;i++)if(codes[i]==key){
            Option o=MODULES[i];
            if(o==LOOK || o==CHAT_KEY)Hooks.control(o,down);
            else if(down)toggle(o);
        }
    }
}
