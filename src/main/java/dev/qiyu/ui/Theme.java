package dev.qiyu.ui;

import static dev.qiyu.client.Option.*;
import dev.qiyu.client.Option;
import org.lwjgl.input.Keyboard;
import java.awt.Color;
import net.minecraft.client.gui.GuiScreen;

public final class Theme extends Screen {
    public static int bg,highlight;
    public static int accent(){return GREEN;}
    public static int textColor(){return LIGHT;}
    private static final int[] DEFAULT={0xcab3ff,0xf6f3ff,0x161325,0xb499fa,87};
    private static final String[] PART={"Accent","Text","Background","Key press"};
    private static int slot;
    private int part;
    private String hex="";
    private boolean typing;
    Theme(GuiScreen parent){super(parent);}
    static int value(int i){return slot==0?DEFAULT[i]:number("theme."+slot+"."+i,DEFAULT[i]);}
    static void change(int i,int rgb){
        if(slot==0)slot=1;
        extra.setProperty("theme",""+slot);
        extra.setProperty("theme."+slot+"."+i,""+rgb);
        load();
    }
    public static void load(){
        slot=Math.max(0,Math.min(4,number("theme",0)));
        GREEN=0xff000000|value(0); LIGHT=0xff000000|value(1);
        bg=(value(2)&0xffffff)|(Math.max(15,Math.min(100,value(4)))*255/100<<24);
        highlight=0xff000000|value(3);
    }
    void paint(int x,int y){
        heading("Theme Manager",slot==0?"Silver Violet":"Custom "+slot);
        for(int i=0;i<5;i++)button(i==0?"Default":"Slot "+i,10+59*i,29,55,i==slot,x,y);
        for(int i=0;i<4;i++){button(PART[i],10,58+23*i,81,part==i,x,y);box(94,58+23*i,9,20,value(i)|0xff000000);}
        for(int i=0;i<36;i++)for(int j=0;j<15;j++)box(114+i*5,58+j*6,5,6,Color.HSBtoRGB(i/36f,Math.min(1,j/7f),Math.min(1,(15-j)/8f)));
        outline(113,57,182,92,GRAY);
        button("#"+(typing?hex+"_":String.format("%06X",value(part)&0xffffff)),10,155,93,typing,x,y);
        text("Opacity  "+value(4)+"%",114,158,LIGHT);
        box(114,170,180,4,GRAY);box(114,170,value(4)*180/100,4,GREEN);
        outline(113,165,182,15,GRAY);
        button("Back",10,193,72,false,x,y);right("HEX + Enter to apply",295,199,GRAY);
    }
    void pick(int x,int y){
        if(over(x,y,114,58,180,90)){int j=(y-58)/6;change(part,Color.HSBtoRGB((x-114)/180f,Math.min(1,j/7f),Math.min(1,(15-j)/8f))&0xffffff);}
        if(over(x,y,114,165,180,15))change(4,Math.max(15,Math.round((x-114)*100/179f)));
    }
    protected void mouseClicked(int x,int y,int b){
        x-=panelLeft;y-=panelTop;typing=over(x,y,10,155,93,20);hex="";
        if(over(x,y,10,193,72,20))mc.displayGuiScreen(parent);
        else if(over(x,y,10,29,295,20)){extra.setProperty("theme",""+((x-10)/59));load();}
        else if(over(x,y,10,58,93,92))part=(y-58)/23;
        else pick(x,y);
    }
    protected void mouseClickMove(int x,int y,int b,long t){pick(x-panelLeft,y-panelTop);}
    protected void keyTyped(char c,int k){
        if(typing){
            if(k==Keyboard.KEY_RETURN && hex.length()==6){change(part,Integer.parseInt(hex,16));typing=false;}
            else if(k==Keyboard.KEY_BACK && hex.length()>0)hex=hex.substring(0,hex.length()-1);
            else if(k==Keyboard.KEY_V && isCtrlKeyDown()){String s=getClipboardString().replace("#","");if(s.matches("[a-fA-F0-9]{6}"))hex=s;}
            else if(Character.digit(c,16)>=0 && hex.length()<6)hex+=c;
        }
        super.keyTyped(c,k);
    }
    public void onGuiClosed(){Option.save();}
}
