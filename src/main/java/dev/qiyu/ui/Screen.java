package dev.qiyu.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import dev.qiyu.client.Option;
import dev.qiyu.render.State;
import org.lwjgl.input.Keyboard;

abstract class Screen extends GuiScreen {
    static int LIGHT=0xfff8f6ff,GRAY=0xffc0bad2,GREEN=0xffc7afff;
    final GuiScreen parent;
    int panelLeft,panelTop;
    Screen(GuiScreen parent) { this.parent=parent; }
    @Override public void initGui() { panelLeft=(width-310)/2; panelTop=(height-224)/2; }
    @Override public boolean doesGuiPauseGame() { return parent!=null && parent.doesGuiPauseGame(); }
    @Override public final void drawScreen(int mx,int my,float dt) {
        State.begin();
        try {
            if(mc.theWorld==null) Home.lake(mc,width,height);
            if(!(this instanceof Home))drawRect(0,0,width,height,0x70100d1b);
            paint(mx-panelLeft,my-panelTop);
        } finally { State.end(); }
    }
    abstract void paint(int mx,int my);
    void heading(String title,String sub) {
        surface(0,0,310,224,9,Theme.bg,0xb0ded7ff);
        text("REITSIL",10,12,GREEN);
        text(title,61,12,LIGHT);
        right(sub,300,12,GRAY);
    }
    void surface(float x,float y,float w,float h,float r,int fill,int stroke){
        Surface.draw(panelLeft+x,panelTop+y,w,h,r,fill,stroke);
    }
    void round(int x,int y,int w,int h,int c){surface(x,y,w,h,4,c,0);}
    void clip(float x,float y,float w,float h,float scale){
        int s=new net.minecraft.client.gui.ScaledResolution(mc,mc.displayWidth,mc.displayHeight).getScaleFactor();
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        org.lwjgl.opengl.GL11.glScissor(Math.round((panelLeft+x*scale)*s),mc.displayHeight-Math.round((panelTop+(y+h)*scale)*s),Math.round(w*scale*s),Math.round(h*scale*s));
    }
    String trim(String s,int w){return s==null?"":fontRendererObj.trimStringToWidth(s,w);}
    void center(String s,int x,int y,int c){text(s,x-fontRendererObj.getStringWidth(s)/2,y,c);}
    void box(int x,int y,int w,int h,int color) { drawRect(x+panelLeft,y+panelTop,x+panelLeft+w,y+panelTop+h,color); }
    void text(String s,int x,int y,int color) { fontRendererObj.drawStringWithShadow(s,panelLeft+x,panelTop+y,color); }
    void right(String s,int x,int y,int color) { text(s,x-fontRendererObj.getStringWidth(s),y,color); }
    static boolean over(int mx,int my,int x,int y,int w,int h) {
        return mx>=x && my>=y && mx<x+w && my<y+h;
    }
    void outline(int x,int y,int w,int h,int color) {
        box(x,y,w,1,color);box(x,y+h-1,w,1,color);
        box(x,y+1,1,h-2,color);box(x+w-1,y+1,1,h-2,color);
    }
    boolean vanillaButtons(){return true;}
    // Reuse one widget for immediate-mode screens, including the resource pack's slider thumb.
    private final VanillaButton widget=new VanillaButton();
    private static final class VanillaButton extends GuiButton {
        private Option slider;
        VanillaButton(){super(-1,0,0,200,20,"");}
        void setup(int x,int y,int w,String label,Option slider){
            xPosition=x;yPosition=y;width=w;displayString=label;this.slider=slider;
        }
        @Override public int getHoverState(boolean hover){
            return slider==null?super.getHoverState(hover):0;
        }
        @Override protected void mouseDragged(Minecraft mc,int x,int y){
            if(slider==null)return;
            int offset=Math.round((width-8)*(slider.v-slider.min)/(float)(slider.max-slider.min));
            drawTexturedModalRect(xPosition+offset,yPosition,0,66,4,20);
            drawTexturedModalRect(xPosition+offset+4,yPosition,196,66,4,20);
        }
    }
    void vanilla(String label,int x,int y,int w,boolean active,int mx,int my,Option slider){
        widget.setup(panelLeft+x,panelTop+y,w,label,slider);
        widget.drawButton(mc,panelLeft+mx,panelTop+my);
        outline(x,y,w,20,over(mx,my,x,y,w,20)?0xffe6dcff:active?GREEN:0x98cac1eb);
    }
    void button(String label,int x,int y,int w,boolean active,int mx,int my) {
        if(vanillaButtons()){vanilla(label,x,y,w,active,mx,my,null);return;}
        boolean hover=over(mx,my,x,y,w,20);
        boolean down=hover&&org.lwjgl.input.Mouse.isButtonDown(0);
        int pad=down?1:0;
        int fill=down?0xc6383055:hover?0xb3615285:active?0x99533d88:0x86191430;
        surface(x+pad,y+pad,w-pad*2,20-pad*2,5,fill,hover?GREEN:active?0xb3d9c7ff:0x9bded7ff);
        center(label,x+w/2,y+6+(down?1:0),active&&!hover?GREEN:LIGHT);
    }
    @Override protected void keyTyped(char c,int key) {
        if (key==Keyboard.KEY_ESCAPE || key==Keyboard.KEY_RSHIFT) mc.displayGuiScreen(parent);
    }
}
