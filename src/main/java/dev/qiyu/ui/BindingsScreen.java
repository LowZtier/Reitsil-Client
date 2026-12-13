package dev.qiyu.ui;

import dev.qiyu.client.Option;
import dev.qiyu.input.Bindings;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

final class BindingsScreen extends Screen {
    private static final int ROWS=6;
    private int page;
    private KeyBinding listening;
    private boolean second;
    private String message;
    BindingsScreen(Panel parent) { super(parent); }
    private KeyBinding[] keys() { return mc.gameSettings.keyBindings; }
    private int pages() { return (keys().length+ROWS-1)/ROWS; }
    private String label(int code) {
        if (code==0) return "-";
        if (code==Keyboard.KEY_CAPITAL) return "Caps Lock";
        return fontRendererObj.trimStringToWidth(GameSettings.getKeyDisplayString(code),68);
    }
    @Override void paint(int mx,int my) {
        heading("Keybinds",(page+1)+" / "+pages());
        text("Action",10,30,GRAY);
        text("Primary",160,30,GRAY);
        text("Alternate",232,30,GRAY);
        for (int i=0;i<ROWS && page*ROWS+i<keys().length;i++) {
            KeyBinding key=keys()[page*ROWS+i];
            int y=43+i*21;
            String action=I18n.format(key.getKeyDescription());
            text(fontRendererObj.trimStringToWidth(action,133),10,y+6,LIGHT);
            boolean pick=listening==key;
            button(pick && !second?"...":label(key.getKeyCode()),146,y,76,pick && !second,mx,my);
            button(pick && second?"...":label(Bindings.alternate(key)),225,y,76,pick && second,mx,my);
        }
        String hint=listening!=null?"Press a key or mouse button   /   Esc cancels":"Click to bind   /   Right click to clear";
        text(message!=null?message:hint,10,176,message!=null?0xffffaa77:GRAY);
        button("Previous",9,193,96,false,mx,my);
        button("Next",107,193,96,false,mx,my);
        button("Done",205,193,96,true,mx,my);
    }
    private void assign(int code) {
        if (!Bindings.assign(keys(),listening,second,code)) message="Key reserved or already in use";
        else {
            if (!second) mc.gameSettings.saveOptions();
            message=Option.save()?null:"Could not save alternate keys";
        }
        listening=null;
    }
    @Override protected void keyTyped(char c,int key) {
        if (listening==null) { super.keyTyped(c,key); return; }
        if (key==Keyboard.KEY_ESCAPE) listening=null;
        else if (key!=0 && !Keyboard.isRepeatEvent()) assign(key);
    }
    @Override protected void mouseClicked(int x,int y,int b) {
        if (listening!=null) { assign(b-100); return; }
        x-=panelLeft; y-=panelTop;
        message=null;
        if (b>1) return;
        for (int i=0;i<ROWS && page*ROWS+i<keys().length;i++) {
            int row=43+i*21;
            second=over(x,y,225,row,76,20);
            if (!second && !over(x,y,146,row,76,20)) continue;
            listening=keys()[page*ROWS+i];
            if (b==1) assign(0);
            return;
        }
        if (over(x,y,9,193,96,20)) page=(page+pages()-1)%pages();
        if (over(x,y,107,193,96,20)) page=(page+1)%pages();
        if (over(x,y,205,193,96,20)) mc.displayGuiScreen(parent);
    }
}
