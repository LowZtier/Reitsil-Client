package dev.qiyu.ui;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL11.*;

public final class SurfaceCheck {
    public static void verify() {
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glMatrixMode(GL_PROJECTION);glPushMatrix();glLoadIdentity();
        glOrtho(0,64,64,0,-1,1);
        glMatrixMode(GL_MODELVIEW);glPushMatrix();glLoadIdentity();
        try {
            glViewport(0,0,64,64);
            glClearColor(0,0,0,1);glClear(GL_COLOR_BUFFER_BIT);
            glEnable(GL_CULL_FACE);
            Surface.draw(4,4,56,56,6,0xff443366,0xffddddff);
            if(!glIsEnabled(GL_CULL_FACE))throw new AssertionError("UI leaked face culling");
            ByteBuffer p=BufferUtils.createByteBuffer(4);
            glReadPixels(32,32,1,1,GL_RGBA,GL_UNSIGNED_BYTE,p);
            if((p.get(0)&255)!=68 || (p.get(1)&255)!=51 || (p.get(2)&255)!=102)
                throw new AssertionError("Missing panel fill with world face culling enabled");
            glReadPixels(4,32,1,1,GL_RGBA,GL_UNSIGNED_BYTE,p);
            if((p.get(0)&255)<170)throw new AssertionError("Missing panel border");
        }finally{
            glMatrixMode(GL_MODELVIEW);glPopMatrix();
            glMatrixMode(GL_PROJECTION);glPopMatrix();
            glPopAttrib();
        }
    }
}
