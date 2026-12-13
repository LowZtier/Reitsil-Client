package dev.qiyu.render;

import dev.qiyu.client.Option;
import dev.qiyu.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import static dev.qiyu.client.Option.*;
import static org.lwjgl.opengl.GL11.*;

final class SupplyHud extends Hud {
    private final Option kind,bg;
    private static RenderItem renderer;
    private ItemStack icon;
    private int last=-1,mode=-1;
    private String label="";
    private int len;
    SupplyHud(Option kind,Option style,Option bg,Option x,Option y,Option scale){
        super(kind,style,x,y,scale); this.kind=kind;this.bg=bg;
    }
    boolean background(){return bg.on();}
    boolean prepare(Minecraft mc,int sw,int sh,boolean edit){
        int n=0;
        if(icon==null)icon=new ItemStack(kind==POT_COUNT?Items.potionitem:kind==SOUP?Items.mushroom_stew:Items.ender_pearl,1,kind==POT_COUNT?16421:0);
        if(edit)n=kind==PEARL?123:kind==SOUP?8:23;
        else if(mc.thePlayer==null)return false;
        else if(kind==PEARL){
            float f=mc.thePlayer.experience;
            n=XP_MODE.v==1?Math.max(0,Math.min(TIMER.v,mc.thePlayer.experienceLevel))*10:
                f<=0||f>1?0:(int)Math.ceil((XP_MODE.v==2?1-f:f)*TIMER.v*10);
        }else for(ItemStack s:mc.thePlayer.inventory.mainInventory)
            if(s!=null&&s.getItem()==icon.getItem()&&(kind!=POT_COUNT||s.getMetadata()==16421))n+=s.stackSize;
        if(last!=n||mode!=style.v){
            last=n;mode=style.v;
            label=kind==PEARL?(n==0?"":n/10+"."+n%10):Integer.toString(n);
            if(mode==0)label+=(kind==PEARL?(n==0?"Pearl":"s Pearl"):kind==SOUP?" Soup":" Pots");
            len=mc.fontRendererObj.getStringWidth(label);
        }
        size(mode==2?(kind==PEARL?24+len:Math.max(22,len+6)):len+10,mode==2?22:16,sw,sh);
        return kind!=PEARL||n>0||mode!=1;
    }
    void render(Minecraft mc,boolean edit){
        if(mode!=2||kind==PEARL)mc.fontRendererObj.drawStringWithShadow(label,4,(height-8)/2,Theme.textColor());
        if(mode!=2)return;
        if(renderer==null)renderer=new RenderItem();
        int x=width-19;
        RenderHelper.enableGUIStandardItemLighting();
        try{
            glColor4f(1,1,1,1);
            renderer.renderItemAndEffectIntoGUI(mc.fontRendererObj,mc.getTextureManager(),icon,x,3);
            if(kind!=PEARL)renderer.renderItemOverlayIntoGUI(mc.fontRendererObj,mc.getTextureManager(),icon,x,3,label);
        }finally{RenderHelper.disableStandardItemLighting();}
    }
}
