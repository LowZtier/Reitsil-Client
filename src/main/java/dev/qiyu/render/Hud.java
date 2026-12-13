package dev.qiyu.render;

import dev.qiyu.client.Hooks;
import dev.qiyu.client.Option;
import dev.qiyu.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import static dev.qiyu.client.Option.*;
import static org.lwjgl.opengl.GL11.*;

public abstract class Hud extends Gui {
    public static final ScoreHud SCORE=new ScoreHud();
    public static final Hud[] ITEMS={SCORE,new Counter(FPS,FPS_STYLE,FX,FY,FS,60),
        new Counter(CPS,CPS_STYLE,CX,CY,CS,80),new Counter(SATURATION,SAT_STYLE,AX,AY,AS,64),new PotionHud(),
        new Counter(COMBO,COMBO_STYLE,CCX,CCY,CCS,62),new Counter(REACH,REACH_STYLE,RCX,RCY,RCS,68),
        new KeysHud(),new SupplyHud(POT_COUNT,POT_VIEW,POT_BG,PCX,PCY,PCS),
        new SupplyHud(SOUP,SOUP_VIEW,SOUP_BG,SCX,SCY,SCS),new SupplyHud(PEARL,PEARL_VIEW,PEARL_BG,ECX,ECY,ECS)};
    private final Option enabled,x,y,scale;
    final Option style;
    int width,height;
    private float factor;

    Hud(Option enabled,Option style,Option x,Option y,Option scale) {
        this.enabled=enabled; this.style=style; this.x=x; this.y=y; this.scale=scale;
    }
    final void size(int width,int height,int sw,int sh) {
        this.width=width; this.height=height;
        factor=Math.min(scale.v/100f,Math.min(sw/(float)width,sh/(float)height));
    }
    final int w() { return Math.round(width*factor); }
    final int h() { return Math.round(height*factor); }
    public int left(int sw) {
        return x.v<0?Math.max(0,sw-w()-1):Math.round((sw-w())*x.v/1000f);
    }
    public int top(int sh) {
        return y.v<0?defaultTop(sh):Math.round((sh-h())*y.v/1000f);
    }
    int defaultTop(int sh) { return 0; }
    public boolean hit(int mx,int my,int sw,int sh) {
        int l=left(sw),t=top(sh);
        return mx>=l && mx<l+w() && my>=t && my<t+h();
    }
    public void move(int mx,int my,int sw,int sh) {
        x.set(Math.round(Math.max(0,mx)*1000f/Math.max(1,sw-w())));
        y.set(Math.round(Math.max(0,my)*1000f/Math.max(1,sh-h())));
    }
    public void zoom(int dir) { scale.set(scale.v+dir*10); }
    public void reset() { x.reset(); y.reset(); scale.reset(); }
    final void transform(int sw,int sh) {
        glTranslatef(left(sw),top(sh),0);
        glScalef(factor,factor,1);
    }
    boolean background(){return style.v==0;}
    abstract boolean prepare(Minecraft mc,int sw,int sh,boolean edit);
    abstract void render(Minecraft mc,boolean edit);
    public final void paint(Minecraft mc,int sw,int sh,boolean edit) {
        if (!edit && (enabled==null || !enabled.on())) return;
        if (!prepare(mc,sw,sh,edit)) return;
        State.begin();
        try {
            transform(sw,sh);
            if (background() && this!=SCORE) {
                int bg=Theme.bg;
                drawRect(1,0,width-1,1,bg);drawRect(1,height-1,width-1,height,bg);
                drawRect(0,1,width,height-1,bg);
                drawRect(0,1,1,height-1,enabled.on()?Theme.accent():0xff73838a);
            }
            render(mc,edit);
            if (edit) {
                int edge=enabled==null || enabled.on()?Theme.accent():0xff73838a;
                drawRect(0,0,width,1,edge); drawRect(0,height-1,width,height,edge);
                drawRect(0,1,1,height-1,edge); drawRect(width-1,1,width,height-1,edge);
            }
        } finally { State.end(); }
    }
    private static final class Counter extends Hud {
        private final Option kind;
        private final int panelWidth;
        private int a=-1,b=-1,mode=-1,side=-1;
        private String label="";
        Counter(Option kind,Option style,Option x,Option y,Option scale,int panelWidth) {
            super(kind,style,x,y,scale);
            this.kind=kind; this.panelWidth=panelWidth;
        }
        @Override boolean prepare(Minecraft mc,int sw,int sh,boolean edit) {
            int left,right=0;
            if (kind==FPS) left=Hooks.fps;
            else if(kind==COMBO)left=Hooks.combo;
            else if(kind==REACH)left=Hooks.reach;
            else if (kind==CPS) {
                long now=System.nanoTime();
                left=Hooks.clicks.count(0,now); right=Hooks.clicks.count(1,now);
            } else {
                left=mc.thePlayer==null?50:Math.round(mc.thePlayer.getFoodStats().getSaturationLevel()*10);
            }
            if (left!=a || right!=b || mode!=style.v || side!=CPS_SIDE.v) {
                side=CPS_SIDE.v; a=left; b=right; mode=style.v;
                if (kind==FPS) label=a+(mode==2?"":" FPS");
                else if (kind==CPS) label=(side==0?a+" | "+b:Integer.toString(side==1?a:b))+(mode==2?"":" CPS");
                else if(kind==COMBO)label=a+(mode==2?"":" Combo");
                else if(kind==REACH)label=a/100+"."+(a%100<10?"0":"")+a%100+(mode==2?"":" blocks");
                else label=a/10+"."+a%10+(mode==2?"":" SAT");
            }
            size(Math.max(mode==2?32:panelWidth,mc.fontRendererObj.getStringWidth(label)+11),16,sw,sh);
            return true;
        }
        @Override void render(Minecraft mc,boolean edit) {
            mc.fontRendererObj.drawStringWithShadow(label,5,4,kind.on()?Theme.textColor():0xff8e9fa6);
        }
    }

    private static int lastWidth,lastHeight,lastScale;
    private static boolean unicode;
    private static ScaledResolution res;
    public static void draw(Minecraft mc) {
        if (res==null || lastWidth!=mc.displayWidth || lastHeight!=mc.displayHeight
                || lastScale!=mc.gameSettings.guiScale || unicode!=mc.isUnicode()) {
            lastWidth=mc.displayWidth; lastHeight=mc.displayHeight; lastScale=mc.gameSettings.guiScale;
            unicode=mc.isUnicode();
            res=new ScaledResolution(mc,lastWidth,lastHeight);
        }
        for (Hud item:ITEMS) item.paint(mc,res.getScaledWidth(),res.getScaledHeight(),false);
    }
}
