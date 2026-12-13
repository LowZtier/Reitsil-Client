package dev.qiyu.ui;

import java.util.ArrayDeque;
import dev.qiyu.render.Reticle;
import dev.qiyu.client.Option;
import static dev.qiyu.client.Option.*;

final class PixelEditor extends Screen {
    private final ArrayDeque<boolean[]> history=new ArrayDeque<>();
    private boolean mirror,stroke;
    private static final String[] PRESETS={"Cross","Dot","Ring","Clear"};
    PixelEditor(Panel parent){super(parent);Reticle.load();}
    private void record(){if(history.size()>=64)history.removeFirst();history.addLast(Reticle.copy());}
    void paint(int x,int y){
        heading("Crosshair","Left draw / Right erase");
        for(int j=0;j<15;j++)for(int i=0;i<15;i++)
            box(10+i*10,32+j*10,9,9,Reticle.at(i,j)?Reticle.color():i==7||j==7?0x60483876:0x70090515);
        outline(9,31,152,152,GRAY);
        round(172,32,128,86,0xa0141025);
        Reticle.draw(panelLeft+236,panelTop+75,CROSS_SIZE.v);
        for(int k=0;k<4;k++)button(PRESETS[k],172+65*(k%2),123+k/2*23,62,false,x,y);
        button("Slot "+Reticle.slot(),172,169,62,true,x,y);button("Undo",237,169,62,false,x,y);
        button("Mirror "+(mirror?"ON":"OFF"),10,194,85,mirror,x,y);
        button("Vanilla",100,194,60,!CROSS.on(),x,y);button("Apply",172,194,127,true,x,y);
    }
    private void put(int x,int y,int b){
        if(!over(x,y,10,32,150,150))return;
        int u=(x-10)/10,v=(y-32)/10;
        Reticle.put(u,v,b==0);if(mirror)Reticle.put(14-u,v,b==0);
    }
    protected void mouseClicked(int a,int d,int b){
        int x=a-panelLeft,y=d-panelTop;
        if(over(x,y,10,32,150,150)&&b<2){stroke=true;record();put(x,y,b);return;}
        for(int k=0;k<4;k++)if(over(x,y,172+65*(k%2),123+k/2*23,62,20)){record();Reticle.preset(k);return;}
        if(over(x,y,172,169,62,20)){Reticle.save();Reticle.switchTo(Reticle.slot()%5+1);history.clear();}
        if(over(x,y,237,169,62,20)&&!history.isEmpty())Reticle.restore(history.removeLast());
        if(over(x,y,10,194,85,20))mirror=!mirror;
        if(over(x,y,100,194,60,20)){CROSS.set(0);mc.displayGuiScreen(parent);}
        if(over(x,y,172,194,127,20)){CROSS.set(1);mc.displayGuiScreen(parent);}
    }
    protected void mouseClickMove(int a,int d,int b,long t){if(stroke)put(a-panelLeft,d-panelTop,b);}
    protected void mouseReleased(int x,int y,int b){stroke=false;}
    public void onGuiClosed(){Reticle.save();Option.save();}
}
