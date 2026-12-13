package dev.qiyu.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import static dev.qiyu.client.Option.*;
import static org.lwjgl.opengl.GL11.*;

final class PotionHud extends Hud {
    private static final ResourceLocation INVENTORY=new ResourceLocation("textures/gui/container/inventory.png");
    // Cache labels, never an effect, player or world. Each active ID appears at most once.
    private final Row[] cache=new Row[Potion.potionTypes.length],rows=new Row[cache.length];
    private int count;
    private PotionEffect preview;
    private static final class Row {
        int amplifier,second=Integer.MIN_VALUE,icon;
        Object language;
        String name,time;
        void update(PotionEffect effect,Potion potion,Object current) {
            if (name==null || amplifier!=effect.getAmplifier() || current!=language) {
                language=current;
                amplifier=effect.getAmplifier();
                name=I18n.format(potion.getName());
                if (amplifier>0) name+=" "+(amplifier<10?I18n.format("enchantment.level."+(amplifier+1)):amplifier+1);
                icon=potion.hasStatusIcon()?potion.getStatusIconIndex():-1;
            }
            int remaining=effect.getIsPotionDurationMax()?-1:effect.getDuration()/20;
            if (remaining!=second) {
                second=remaining;
                time=Potion.getDurationString(effect);
            }
        }
    }
    PotionHud() { super(POTION_HUD,POTION_STYLE,PX,PY,PS); }
    private void add(PotionEffect effect,Object language) {
        int id=effect.getPotionID();
        if (id<0 || id>=cache.length || Potion.potionTypes[id]==null || count>=rows.length) return;
        if (cache[id]==null) cache[id]=new Row();
        cache[id].update(effect,Potion.potionTypes[id],language);
        rows[count++]=cache[id];
    }
    @Override boolean prepare(Minecraft mc,int sw,int sh,boolean edit) {
        if (!edit && mc.currentScreen instanceof GuiContainer) return false;
        count=0;
        Object language=mc.getLanguageManager().getCurrentLanguage();
        if (mc.thePlayer!=null) {
            for (Object effect:mc.thePlayer.getActivePotionEffects()) add((PotionEffect)effect,language);
        }
        if (count==0) {
            if (!edit) return false;
            if (preview==null) preview=new PotionEffect(Potion.moveSpeed.id,1800,1);
            add(preview,language);
        }
        FontRenderer font=mc.fontRendererObj;
        int max=style.v==2?38:82;
        for (int i=0;i<count;i++) {
            Row row=rows[i];
            int label=font.getStringWidth(row.time);
            if (style.v!=2) label=Math.max(label,font.getStringWidth(row.name));
            max=Math.max(max,label+(style.v==2?10:31));
        }
        size(max,count*(style.v==2?13:22)+2,sw,sh);
        return true;
    }
    @Override void render(Minecraft mc,boolean edit) {
        FontRenderer font=mc.fontRendererObj;
        for (int i=0;i<count;i++) {
            Row row=rows[i];
            int color=row.second>=0 && row.second<=10?0xffff856e:0xffc5fff2;
            if (style.v==2) {
                font.drawStringWithShadow(row.time,5,4+i*13,color);
                continue;
            }
            int y=i*22+3;
            if (row.icon>=0) {
                glColor4f(1,1,1,1);
                mc.getTextureManager().bindTexture(INVENTORY);
                drawTexturedModalRect(5,y,row.icon%8*18,198+row.icon/8*18,18,18);
            }
            font.drawStringWithShadow(row.name,26,y,0xfff8ffff);
            font.drawStringWithShadow(row.time,26,y+10,color);
        }
    }
}
