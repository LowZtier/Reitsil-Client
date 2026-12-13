package dev.qiyu.ui;

import dev.qiyu.client.Option;
import dev.qiyu.render.Hud;
import org.lwjgl.input.Mouse;

public final class HudEditor extends Screen {
    private Hud drag;
    private int dx,dy;
    HudEditor(Panel panel) { super(panel); }
    @Override void paint(int mx,int my) {
        text("Drag to move    /    Scroll to scale",66,99,LIGHT);
        text("Right click to reset    /    Esc to save",54,113,GREEN);
        for (Hud item:Hud.ITEMS) item.paint(mc,width,height,true);
    }
    private Hud hit(int x,int y) {
        for (int i=Hud.ITEMS.length-1;i>=0;i--)
            if (Hud.ITEMS[i].hit(x,y,width,height)) return Hud.ITEMS[i];
        return null;
    }
    @Override protected void mouseClicked(int x,int y,int b) {
        Hud item=hit(x,y);
        if (item==null) return;
        if (b==1) { drag=null; item.reset(); }
        if (b==0) {
            drag=item;
            dx=x-drag.left(width); dy=y-drag.top(height);
        }
    }
    @Override protected void mouseClickMove(int x,int y,int b,long elapsed) {
        if (drag!=null) drag.move(x-dx,y-dy,width,height);
    }
    @Override protected void mouseReleased(int x,int y,int b) { drag=null; }
    @Override public void handleMouseInput() {
        super.handleMouseInput();
        int wheel=Mouse.getEventDWheel();
        if (wheel!=0) {
            Hud item=hit(Mouse.getEventX()*width/mc.displayWidth,height-1-Mouse.getEventY()*height/mc.displayHeight);
            if (item!=null) item.zoom(Integer.signum(wheel));
        }
    }
    @Override public void onGuiClosed() { Option.save(); }
}
