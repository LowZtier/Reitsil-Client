package dev.qiyu.render;

import dev.qiyu.client.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import static dev.qiyu.client.Option.*;
import static org.lwjgl.opengl.GL11.*;

public final class ScoreHud extends Hud {
    private int body;
    private boolean visible;
    ScoreHud() { super(null,SCORE_STYLE,SX,SY,SS); }

    public void beginFrame() { visible=false; }
    @Override int defaultTop(int sh) {
        return Math.max(0,Math.min(sh-h(),sh/2+body/3-h()));
    }
    // The vanilla loop paints in absolute coordinates. Map its original bounds into our HUD.
    public void begin(int sw,int sh,int textWidth,int rows,int fontHeight) {
        visible=rows>0;
        body=rows;
        size(textWidth+4,rows+fontHeight+1,sw,sh);
        State.begin();
        try {
            transform(sw,sh);
            glTranslatef(-(sw-width-1),-(sh/2+body/3-height),0);
        } catch (RuntimeException | Error failure) {
            State.end();
            throw failure;
        }
    }
    @Override boolean prepare(Minecraft mc,int sw,int sh,boolean edit) {
        if (mc.theWorld==null || mc.gameSettings.hideGUI) visible=false;
        if (!visible) {
            body=mc.fontRendererObj.FONT_HEIGHT;
            size(82,body*2+6,sw,sh);
        }
        return true;
    }
    @Override void render(Minecraft mc,boolean edit) {
        if (visible) return; // The real objective is already visible behind the editor.
        FontRenderer font=mc.fontRendererObj;
        Hooks.scoreRect(0,0,width,height,0xce163037);
        Hooks.scoreText(font,"Scoreboard",(width-font.getStringWidth("Scoreboard"))/2,3,0xffffffff);
        Hooks.scoreText(font,"Player",5,body+3,0xffffffff);
        if (SCORE_NUMBERS.on()) Hooks.scoreText(font,"42",width-17,body+3,0xffff7878);
    }
}
