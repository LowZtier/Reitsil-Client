package dev.qiyu;

import dev.qiyu.render.Blur;
import dev.qiyu.render.Hud;
import dev.qiyu.render.State;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.EXTFramebufferObject.*;

public final class GlCheck {
    static int[] snapshot() {
        IntBuffer v=BufferUtils.createIntBuffer(16);
        glGetInteger(GL_VIEWPORT,v);
        return new int[] {glGetInteger(GL_ATTRIB_STACK_DEPTH),glGetInteger(GL_MODELVIEW_STACK_DEPTH),
            glGetInteger(GL_PROJECTION_STACK_DEPTH),glGetInteger(GL_TEXTURE_STACK_DEPTH),
            glGetInteger(GL_MATRIX_MODE),glGetInteger(GL_FRAMEBUFFER_BINDING_EXT),
            glGetInteger(GL_CURRENT_PROGRAM),glGetInteger(GL_ACTIVE_TEXTURE),glGetInteger(GL_TEXTURE_BINDING_2D),
            glIsEnabled(GL_DEPTH_TEST)?1:0,glIsEnabled(GL_BLEND)?1:0,v.get(0),v.get(1),v.get(2),v.get(3)};
    }
    static void verify(int[] original) {
        int[] actual=snapshot();
        int err=glGetError();
        if (Blur.failed || err!=GL_NO_ERROR || !Arrays.equals(original,actual))
            throw new AssertionError(err+" "+Arrays.toString(original)+" -> "+Arrays.toString(actual));
    }
    static void pixel(int r,int b) {
        ByteBuffer data=BufferUtils.createByteBuffer(4);
        glReadPixels(12,12,1,1,GL_RGBA,GL_UNSIGNED_BYTE,data);
        int red=data.get(0)&255,blue=data.get(2)&255;
        if (Math.abs(red-r)>1 || Math.abs(blue-b)>1 || data.get(1)!=0)
            throw new AssertionError("Unexpected red/blue "+red+"/"+blue);
    }
    public static void main(String[] args) throws Exception {
        Display.setDisplayMode(new DisplayMode(64,64));
        Display.create(new PixelFormat(),new ContextAttribs(2,1));
        try {
            dev.qiyu.ui.SurfaceCheck.verify();
            glMatrixMode(GL_PROJECTION);
            glActiveTexture(GL_TEXTURE1);
            int tex=glGenTextures();
            glBindTexture(GL_TEXTURE_2D,tex);
            glEnable(GL_DEPTH_TEST);
            glEnable(GL_BLEND);
            glViewport(3,4,54,52);
            int[] before=snapshot();
            glClearColor(1,0,0,1); glClear(GL_COLOR_BUFFER_BIT);
            Blur.apply(64,64,.5f); verify(before); pixel(255,0);
            glClearColor(0,0,1,1); glClear(GL_COLOR_BUFFER_BIT);
            Blur.apply(64,64,.5f); verify(before); pixel(128,128);
            glClear(GL_COLOR_BUFFER_BIT);
            Blur.apply(48,48,.9f); verify(before); pixel(0,255);
            Hud.SCORE.begin(427,240,52,9,9);
            try {
                if (Hud.SCORE.left(427)!=370 || Hud.SCORE.top(240)!=104
                        || !Hud.SCORE.hit(425,122,427,240) || Hud.SCORE.hit(426,123,427,240))
                    throw new AssertionError("Vanilla scoreboard bounds");
                Hud.SCORE.move(500,500,427,240);
                Hud.SCORE.zoom(1);
            } finally { State.end(); }
            verify(before);
            for (int i=0;i<200;i++) {
                Hud.SCORE.begin(320,240,52,9,9);
                try {
                    if (Hud.SCORE.left(320)!=258 || Hud.SCORE.top(240)!=219
                            || !Hud.SCORE.hit(319,239,320,240) || Hud.SCORE.hit(320,240,320,240))
                        throw new AssertionError("Scaled scoreboard bounds after resize");
                    glTranslatef(1,1,1);
                } finally { State.end(); }
                verify(before);
                Blur.apply(48,48,.4f);
                verify(before);
            }
            Hud.SCORE.reset();
            Blur.reset(); verify(before);
            glDeleteTextures(tex);
            System.out.println("Passed GL "+glGetString(GL_VERSION)+" blend, resize and 200 state checks.");
        } finally { Display.destroy(); }
    }
}
