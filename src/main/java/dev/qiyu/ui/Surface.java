package dev.qiyu.ui;

import static org.lwjgl.opengl.GL11.*;

/** Rounded fill, optional hairline and a one-pixel coverage fringe. */
final class Surface {
    private static final int N=9;
    private static final float[] X=new float[N*4],Y=new float[N*4];
    static {
        for(int i=0;i<X.length;i++){
            double angle=(i/N+i%N/(N-1.0))*Math.PI/2;
            X[i]=(float)Math.cos(angle);Y[i]=(float)Math.sin(angle);
        }
    }
    private static void color(int c){glColor4ub((byte)(c>>16),(byte)(c>>8),(byte)c,(byte)(c>>>24));}
    private static void vertex(float x,float y,float w,float h,float radius,float r,int i){
        int q=i/N;
        glVertex2f(x+(q==1||q==2?radius:w-radius)+X[i]*r,y+(q>=2?radius:h-radius)+Y[i]*r);
    }
    static void draw(float x,float y,float w,float h,float r,int fill,int edge){
        if(w<=0||h<=0)return;
        r=Math.min(r,Math.min(w,h)*.5f);
        float inner=Math.max(0,r-(edge==0?.32f:1.1f));
        glPushAttrib(GL_ENABLE_BIT|GL_COLOR_BUFFER_BIT|GL_CURRENT_BIT|GL_LIGHTING_BIT);
        try{
            // The GUI projection flips Y. A world frame can leave back-face culling enabled.
            glDisable(GL_CULL_FACE);
            glDisable(GL_TEXTURE_2D);glDisable(GL_ALPHA_TEST);glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);glShadeModel(GL_SMOOTH);
            color(fill);glBegin(GL_TRIANGLE_FAN);glVertex2f(x+w*.5f,y+h*.5f);
            for(int j=0;j<=X.length;j++)vertex(x,y,w,h,r,inner,j%X.length);
            glEnd();
            if(edge!=0){
                color(edge);glBegin(GL_QUAD_STRIP);
                for(int j=0;j<=X.length;j++){
                    int i=j%X.length;
                    vertex(x,y,w,h,r,inner,i);vertex(x,y,w,h,r,r-.24f,i);
                }
                glEnd();
            }
            glBegin(GL_QUAD_STRIP);
            for(int j=0;j<=X.length;j++){
                int i=j%X.length,c=edge==0?fill:edge;
                color(c);vertex(x,y,w,h,r,edge==0?inner:r-.24f,i);
                color(c&0xffffff);vertex(x,y,w,h,r,r+.32f,i);
            }
            glEnd();
        }finally{glPopAttrib();}
    }
}
