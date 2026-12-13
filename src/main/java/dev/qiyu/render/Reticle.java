package dev.qiyu.render;

import dev.qiyu.ui.Theme;
import static dev.qiyu.client.Option.*;
import static org.lwjgl.opengl.GL11.*;

public final class Reticle {
    private static final int[] COLORS={0,0xffffff,0x88ff96,0x76f6ff,0xff7cb9,0};
    private static boolean[] pixels;
    public static int slot(){return Math.max(1,Math.min(5,number("reticle",1)));}
    public static void switchTo(int id){extra.setProperty("reticle",""+id);pixels=null;load();}
    public static void load(){
        if(pixels!=null)return;
        String s=extra.getProperty("pixels."+slot(),"");
        pixels=new boolean[225];
        if(s.length()!=225)preset(0);
        else for(int i=0;i<225;i++)pixels[i]=s.charAt(i)=='1';
    }
    public static void save(){
        StringBuilder b=new StringBuilder();
        for(boolean p:pixels)b.append(p?'1':'0');
        extra.setProperty("pixels."+slot(),b.toString());
    }
    public static boolean[] copy(){load();return pixels.clone();}
    public static void restore(boolean[] data){pixels=data;}
    public static void put(int x,int y,boolean on){pixels[y*15+x]=on;}
    public static boolean at(int x,int y){return x>=0&&y>=0&&x<15&&y<15&&pixels[15*y+x];}
    public static void preset(int mode){
        for(int i=0;i<225;i++){
            int x=i%15-7,y=i/15-7,r=x*x+y*y;
            pixels[i]=mode==0?(x==0||y==0)&&r>=4&&r<=25:mode==1?r<=1:mode==2&&r>=13&&r<=20;
        }
    }
    public static int color(){return CROSS_COLOR.v==0?Theme.accent():0xff000000|COLORS[CROSS_COLOR.v];}
    public static void draw(int cx,int cy,int scale){
        load(); State.begin();
        try{
            glDisable(GL_TEXTURE_2D); glDisable(GL_ALPHA_TEST);glEnable(GL_BLEND);
            float alpha=CROSS_ALPHA.v/100f;
            for(int pass=CROSS_OUT.on()?0:1;pass<=1;pass++){
                boolean outline=pass==0,inverse=!outline&&!CROSS_INVERT.on();
                if(inverse)glBlendFunc(GL_ONE_MINUS_DST_COLOR,GL_ONE_MINUS_SRC_COLOR);
                else glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
                int c=outline?0:inverse?(255*CROSS_ALPHA.v/100)*0x010101:color();
                glColor4f(((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f,alpha);
                glBegin(GL_QUADS);
                try{
                    for(int y=-1;y<=15;y++)for(int x=-1;x<=15;x++){
                        if(at(x,y)==outline)continue;
                        if(outline&&!(at(x-1,y)||at(x+1,y)||at(x,y-1)||at(x,y+1)))continue;
                        int a=cx+(x-7)*scale-scale/2,b=cy+(y-7)*scale-scale/2;
                        glVertex2i(a,b);glVertex2i(a,b+scale);glVertex2i(a+scale,b+scale);glVertex2i(a+scale,b);
                    }
                }finally{glEnd();}
            }
        }finally{State.end();}
    }
}
