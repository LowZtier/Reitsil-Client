package dev.qiyu.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.*;
import dev.qiyu.ui.Theme;
import dev.qiyu.client.Hooks;
import static dev.qiyu.client.Option.*;

final class KeysHud extends Hud {
    private final long[] held=new long[7];
    private final String[] labels=new String[7];
    private final int[] codes=new int[7],counts=new int[7];
    private int unit;
    private long now;
    KeysHud(){super(KEYS,KEY_STYLE,KX,KY,KS);}
    boolean background(){return false;}
    boolean prepare(Minecraft mc,int sw,int sh,boolean edit){
        unit=KEY_LAYOUT.on()?18:24;
        size(3*unit-2,2*unit-2+(KEY_MOUSE.on()?unit:0)+(KEY_SPACE.on()?15:0),sw,sh);
        return true;
    }
    void render(Minecraft mc,boolean edit){
        now=System.nanoTime();
        GameSettings g=mc.gameSettings;
        tile(mc,g.keyBindForward,0,unit,0,unit-2,unit-2);
        tile(mc,g.keyBindLeft,1,0,unit,unit-2,unit-2);
        tile(mc,g.keyBindBack,2,unit,unit,unit-2,unit-2);
        tile(mc,g.keyBindRight,3,2*unit,unit,unit-2,unit-2);
        int y=2*unit;
        if(KEY_MOUSE.on()){
            tile(mc,g.keyBindAttack,4,0,y,width/2-1,unit-2);
            tile(mc,g.keyBindUseItem,5,width/2+1,y,width/2-1,unit-2);
            y+=unit;
        }
        if(KEY_SPACE.on())tile(mc,g.keyBindJump,6,0,y,width,13);
    }
    private void tile(Minecraft mc,KeyBinding k,int i,int x,int y,int w,int h){
        int code=k.getKeyCode(),n=KEY_CPS.on()&&(i==4||i==5)?Hooks.clicks.count(i-4,now):-1;
        if(labels[i]==null||codes[i]!=code||counts[i]!=n){
            codes[i]=code;counts[i]=n;
            String s=code==-100?"LMB":code==-99?"RMB":GameSettings.getKeyDisplayString(code);
            if(n>=0)s=s+" "+n;
            if(mc.fontRendererObj.getStringWidth(s)>w-1&&n>=0)s=(i==4?"L ":"R ")+n;
            labels[i]=mc.fontRendererObj.trimStringToWidth(s,w-1);
        }
        if(k.getIsKeyPressed())held[i]=now;
        float f=k.getIsKeyPressed()?1:UI_ANIM.on()?Math.max(0,1-(now-held[i])/145000000f):0;
        int c=KEY_COLOR.v==0?Theme.highlight:KEY_COLOR.v==1?0xffffff:KEY_COLOR.v==2?0x71eeda:0xff96c1;
        if(!KEY_STYLE.on()&&KEY_ALPHA.on()){
            drawRect(x,y,x+w,y+h,(KEY_ALPHA.v*255/100<<24)|(Theme.bg&0xffffff));
            if(f>0)drawRect(x,y,x+w,y+h,((int)(KEY_ALPHA.v*2.55*f)<<24)|(c&0xffffff));
        }
        String s=labels[i]; int left=x+(w-mc.fontRendererObj.getStringWidth(s))/2,top=y+(h-8)/2;
        int color=f>.5f?(KEY_STYLE.on()||!KEY_ALPHA.on()?0xff000000|c:0xff20172b):Theme.textColor();
        if(KEY_SHADOW.on())mc.fontRendererObj.drawStringWithShadow(s,left,top,color);
        else mc.fontRendererObj.drawString(s,left,top,color);
    }
}
