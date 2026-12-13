package dev.qiyu.client;

import dev.qiyu.input.Bindings;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public enum Option {
    BRIGHT("Full Bright",0), TIME("Time Changer",0), CLOCK("Time",1,"Sunrise","Noon","Sunset","Midnight","Custom"),
    HOUR("Hour",12,0,23,1), WEATHER("Weather Changer",0), SKY("Weather",1,"Server","Clear","Rain","Snow","Thunder"),
    STORM("Strength %",100,0,100,5), SHOW_RAIN_FX("Rain splashes & sound",1),
    GLINT("Glint",0), ITEM_SHINE("Item glint",1), POT_SHINE("Potion glint",0),
    FIRE("Fire Overlay",0), SHOW_FIRE("Show fire",1), FLAME("Height %",50,0,100,5),
    CUSTOM_FX("Particles",0), KIND("Effect",0,"Critical","Magic crit","Potion","Portal","Block"),
    CRIT_ON("Show particles",1), CRIT_COLOR("Color",0,"Original","Theme","White","Rose","Aqua","Green"),
    CRIT_SIZE("Size %",100,25,250,5), CRIT_COUNT("Multiplier",1,1,4,1), CRIT_LIFE("Lifetime %",100,25,250,5),
    MAGIC_ON("Show particles",1), MAGIC_COLOR("Color",0,"Original","Theme","White","Rose","Aqua","Green"),
    MAGIC_SIZE("Size %",100,25,250,5), MAGIC_COUNT("Multiplier",1,1,4,1), MAGIC_LIFE("Lifetime %",100,25,250,5),
    SPELL_ON("Show particles",1), SPELL_COLOR("Color",0,"Original","Theme","White","Rose","Aqua","Green"),
    SPELL_SIZE("Size %",100,25,250,5), SPELL_COUNT("Multiplier",1,1,4,1), SPELL_LIFE("Lifetime %",100,25,250,5),
    PORTAL_ON("Show particles",1), PORTAL_COLOR("Color",0,"Original","Theme","White","Rose","Aqua","Green"),
    PORTAL_SIZE("Size %",100,25,250,5), PORTAL_COUNT("Multiplier",1,1,4,1), PORTAL_LIFE("Lifetime %",100,25,250,5),
    BLOCK_ON("Show particles",1), BLOCK_COLOR("Color",0,"Original","Theme","White","Rose","Aqua","Green"),
    BLOCK_SIZE("Size %",100,25,250,5), BLOCK_COUNT("Multiplier",1,1,4,1), BLOCK_LIFE("Lifetime %",100,25,250,5),

    PERF("Performance",1), SHADOW_CONFIG("Text Shadow",1), UI_ANIM("Animations",1), CPS_SIDE("Mouse buttons",0,"Both","Left","Right"),
    KEYS("Keystrokes",1), KEY_MOUSE("Mouse buttons",1), KEY_SPACE("Jump",1), KEY_CPS("Show CPS",0),
    KEY_LAYOUT("Layout",0,"Classic","Compact"), KEY_ALPHA("Opacity",70,0,100,5), KEY_SHADOW("Shadow",1),
    KEY_STYLE("Background",0,"Panel","Off"), KEY_COLOR("Highlight",0,"Theme","White","Aqua","Rose"),
    POT_COUNT("Potion Counter",0), SOUP("Soup Counter",0), PEARL("Pearl Timer",0),
    COMBO("Combo Counter",0), REACH("Reach Display",0),
    POT_VIEW("Display",2,"Text","Digits","Item"), SOUP_VIEW("Display",2,"Text","Digits","Item"),
    PEARL_VIEW("Display",2,"Text","Digits","Item"), TIMER("Cooldown (s)",16,1,60,1),
    XP_MODE("XP source",0,"Bar","Level","Filling bar"),
    POT_BG("Background",1), SOUP_BG("Background",1), PEARL_BG("Background",0),
    COMBO_STYLE("Combo",0,"Panel","Text","Digits"), REACH_STYLE("Reach",0,"Panel","Text","Digits"),
    NAMES("Nametags",1), SELF("Show self",1), OTHERS("Show others",1), NAME_SHADOW("Name shadow",1),
    NICK_MODE("Replacement",0,"Alias","Stars"), NICK_CHAT("Chat",1), NICK_WORLD("World",1), NICK_HUD("HUD",1),
    CROSS("Crosshair",0), CROSS_SIZE("Pixel size",1,1,5,1), CROSS_ALPHA("Opacity",100,10,100,5),
    CROSS_INVERT("Color mode",0,"Vanilla","Custom"), CROSS_OUT("Outline",0), CROSS_COLOR("Color",0,"Theme","White","Green","Aqua","Rose","Black"),
    SMOOTH("Smooth Scrolling",1), SPEED("Rows per step",2,1,6,1), EASE("Duration ms",120,40,300,10),
    SHOW_SCORE("Scoreboard",1), CHAT_KEY("Chat",1),
    SPRINT("Toggle Sprint",0), SPRINT_INV("Resume after inventory",0), LOOK("Freelook",1,"Off","Hold","Toggle"),
    RAW("Raw mouse",0), CHAT("Hide mode",0,"Render","Visibility"),
    NICK("Nick Hider",0), BLUR("Blur %",0,0,90,5), FPS("FPS",1), CPS("CPS",1),
    HIDE_GLASS("Clear glass",0), GLASS("No streaks",1), CLEAR_CHAT("Transparent chat",1),
    SCORE_SHADOW("Score shadow",1), SCORE_NUMBERS("Score numbers",1),
    EFFECTS("Inventory effects",1), CENTER_INV("Always center inventory",0), POTION_HUD("Potion Effects",1),
    SATURATION("Saturation",1),
    FPS_STYLE("FPS",0,"Panel","Text","Digits"), CPS_STYLE("CPS",0,"Panel","Text","Digits"),
    SAT_STYLE("Saturation",0,"Panel","Text","Digits"), POTION_STYLE("Potions",0,"Panel","Text","Timers"),
    SCORE_STYLE("Scoreboard",0,"Panel","Text"),
    WORLD("World",0,"Vanilla","None","Custom"), HUD("HUD",0,"Vanilla","None","Custom"),
    TEXT("Chat",0,"Vanilla","None","Custom"), MENU("Menus",0,"Vanilla","None","Custom"),
    DX("Shadow X",1,-4,4,1), DY("Shadow Y",1,-4,4,1),
    ENTITY("Mob range",64,0,128,8), TILE("Tile range",48,0,128,8),
    PARTICLES("Particles/tick",100,0,500,25), SHADOWS("Entity shadows",1),
    ANIMATION("Texture animation",1), CHUNKS("Chunks/frame",0,0,8,1),
    KX("x",10,0,1000,1), KY("y",480,0,1000,1), KS("Scale",100,50,250,10),
    PCX("x",330,0,1000,1), PCY("y",755,0,1000,1), PCS("Scale",100,50,250,10),
    SCX("x",430,0,1000,1), SCY("y",755,0,1000,1), SCS("Scale",100,50,250,10),
    ECX("x",535,0,1000,1), ECY("y",755,0,1000,1), ECS("Scale",100,50,250,10),
    CCX("x",370,0,1000,1), CCY("y",100,0,1000,1), CCS("Scale",100,50,250,10),
    RCX("x",630,0,1000,1), RCY("y",100,0,1000,1), RCS("Scale",100,50,250,10),
    FX("fps x",10,0,1000,1), FY("fps y",20,0,1000,1), FS("fps scale",100,50,250,10),
    CX("cps x",10,0,1000,1), CY("cps y",110,0,1000,1), CS("cps scale",100,50,250,10),
    PX("potion x",985,0,1000,1), PY("potion y",20,0,1000,1), PS("potion scale",100,50,250,10),
    AX("sat x",760,0,1000,1), AY("sat y",730,0,1000,1), AS("sat scale",100,50,250,10),
    SX("score x",-1,-1,1000,1), SY("score y",-1,-1,1000,1), SS("score scale",100,50,250,10);

    public final String label;
    public final int min,max;
    public int v;
    private final String[] choices;
    private final int step,initial;
    Option(String label,int value) { this(label,value,"Off","On"); }
    Option(String label,int value,String... names) { this(label,value,0,names.length-1,1,names); }
    Option(String label,int value,int min,int max,int step,String... names) {
        this.label=label; this.v=this.initial=value; this.min=min; this.max=max;
        this.step=step; this.choices=names;
    }
    public boolean on() { return v!=0; }
    public String display() { return choices.length==0 ? Integer.toString(v) : choices[v]; }
    public void cycle(int dir) {
        int next=v+step*dir;
        v=next>max?min:next<min?max:next;
    }
    public void reset() { v=initial; }
    public void set(int x) { v=Math.max(min,Math.min(max,x)); }

    public static final Properties extra=new Properties();
    public static Path dir;
    public static int profile;
    public static final String[] profiles={"Default","PotPvP","Soup","Custom 1","Custom 2"};
    public boolean numeric(){return choices.length==0;}
    public void slide(float f){set(min+Math.round(f*(max-min)/step)*step);}
    public static int number(String key,int fallback){
        try{return Integer.parseInt(extra.getProperty(key));}catch(NumberFormatException e){return fallback;}
    }
    private static Path file;
    public static void select(int id){
        if(id<0||id>=profiles.length||profile==id)return;
        if(!save())return;
        profile=id;
        loadProfile(extra);
        save();
    }
    private static String prefix(){return profile==0?"":"profile."+profile+".";}
    private static void loadProfile(Properties p){
        String prefix=prefix();
        for(Option option:values()){
            option.reset();
            if(profile==1 && option==POT_COUNT || profile==2 && option==SOUP)option.set(1);
            try{option.set(Integer.parseInt(p.getProperty((option==UI_ANIM?"":prefix)+option.name())));}
            catch(NumberFormatException ignored){}
        }
    }
    public static void load(File game) {
        dir=game.toPath().resolve("reitsil");
        file=dir.resolve("settings.properties");
        Properties p=extra; p.clear();
        if (Files.isRegularFile(file)) try (InputStream in=Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException ex) { p.clear(); }
        Bindings.load(p);
        profile=Math.max(0,Math.min(profiles.length-1,number("active",0)));
        loadProfile(p);
    }
    public static boolean save() {
        if (file==null) return false;
        Properties p=extra;
        p.setProperty("active",""+profile);
        p.keySet().removeIf(k->k.toString().startsWith("alternate."));
        Bindings.save(p);
        for (Option option:values()) p.setProperty((option==UI_ANIM?"":prefix())+option.name(),Integer.toString(option.v));
        try {
            Files.createDirectories(file.getParent());
            Path tmp=file.resolveSibling("settings.tmp");
            try (OutputStream out=Files.newOutputStream(tmp)) { p.store(out,"Reitsil 1.7.10"); }
            Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException ex) { return false; }
    }
}
