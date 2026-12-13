package dev.qiyu.ui;

import static dev.qiyu.client.Option.UI_ANIM;

final class Scroll {
    private float pos,target,grab;
    private int top,height,max,thumb;
    private long last;
    private boolean held;
    void reset(){pos=target=0;held=false;}
    private float clamp(float v){return Math.max(0,Math.min(max,v));}
    void layout(int y,int h,int total){
        top=y;height=h;max=Math.max(0,total-h);
        thumb=Math.max(18,h*h/(max+h));
        pos=clamp(pos);target=clamp(target);
    }
    void move(float d){if(!held)target=clamp(target+d);}
    int offset(){return Math.round(pos);}
    float update(){
        long now=System.nanoTime();
        float dt=Math.min(.05f,(now-last)*1e-9f);last=now;
        pos+=UI_ANIM.on()?(target-pos)*(1-(float)Math.exp(-dt*21)):target-pos;
        if(Math.abs(target-pos)<.1f)pos=target;
        return dt;
    }
    private float start(){return top+(height-thumb)*pos/Math.max(1,max);}
    boolean press(int y){
        if(max==0||y<top||y>=top+height)return false;
        grab=y-start();if(grab<0||grab>thumb)grab=thumb/2f;
        held=true;drag(y);return true;
    }
    void drag(int y){if(held)target=pos=clamp((y-top-grab)*max/Math.max(1,height-thumb));}
    void release(){held=false;}
    void paint(Screen s,int x){
        if(max==0)return;
        s.surface(x,top,3,height,1.5f,0x30ffffff,0x88ded7ff);
        s.surface(x-0.5f,start(),4,thumb,2,held?Screen.LIGHT:Screen.GREEN,0);
    }
}
