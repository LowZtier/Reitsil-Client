package dev.qiyu.render;

import java.io.*;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.EXTFramebufferObject.*;

public final class Blur {
    public static boolean failed;
    private static int width,height,current,history,output,fbo,program,weight;
    private static boolean ready;
    private static int pendingW,pendingH;
    private static long stableAfter;
    private static void resize(int texture){
        glBindTexture(GL_TEXTURE_2D,texture);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,(ByteBuffer)null);
    }
    private static final String VERTEX="#version 120\nvarying vec2 uv; void main(){ gl_Position=gl_Vertex; uv=gl_Vertex.xy*0.5+0.5; }";
    private static String fragment() throws IOException {
        try (InputStream in=Blur.class.getResourceAsStream("/assets/qiyu/blur.frag")) {
            if (in==null) throw new FileNotFoundException();
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            byte[] chunk=new byte[1024];
            for (int n;(n=in.read(chunk))>0;) bytes.write(chunk,0,n);
            return bytes.toString("UTF-8");
        }
    }
    private static void attach(int type,String code) {
        int id=glCreateShader(type);
        try {
            glShaderSource(id,code);
            glCompileShader(id);
            if (glGetShaderi(id,GL_COMPILE_STATUS)==0) throw new IllegalStateException();
            glAttachShader(program,id);
        } finally { glDeleteShader(id); }
    }
    private static int texture() {
        int id=glGenTextures();
        glBindTexture(GL_TEXTURE_2D,id);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,(ByteBuffer)null);
        return id;
    }
    private static void create(int w,int h) throws IOException {
        width=w; height=h;
        program=glCreateProgram();
        attach(GL_VERTEX_SHADER,VERTEX);
        attach(GL_FRAGMENT_SHADER,fragment());
        glLinkProgram(program);
        if (glGetProgrami(program,GL_LINK_STATUS)==0) throw new IllegalStateException();
        glUseProgram(program);
        glUniform1i(glGetUniformLocation(program,"currentFrame"),0);
        glUniform1i(glGetUniformLocation(program,"previousFrame"),1);
        weight=glGetUniformLocation(program,"persistence");
        current=texture(); history=texture(); output=texture();
        fbo=glGenFramebuffersEXT();
    }
    public static void reset() {
        if (fbo!=0) glDeleteFramebuffersEXT(fbo);
        if (program!=0) glDeleteProgram(program);
        if (current!=0) glDeleteTextures(current);
        if (history!=0) glDeleteTextures(history);
        if (output!=0) glDeleteTextures(output);
        fbo=program=current=history=output=0;
        ready=false;
    }
    private static void quad(float mix) {
        glUniform1f(weight,mix);
        glBegin(GL_QUADS);
        glVertex2f(-1,-1); glVertex2f(1,-1); glVertex2f(1,1); glVertex2f(-1,1);
        glEnd();
    }
    public static void apply(int w,int h,float persistence) {
        if (failed || w<1 || h<1) return;
        ContextCapabilities caps=GLContext.getCapabilities();
        if (!caps.OpenGL21 || !caps.GL_EXT_framebuffer_object) { failed=true; return; }
        if (program!=0 && (width!=w || height!=h)) {
            ready=false;
            if(pendingW!=w || pendingH!=h){
                pendingW=w; pendingH=h; stableAfter=System.nanoTime()+150000000L;
            }
            if(System.nanoTime()<stableAfter)return;
        }else pendingW=pendingH=0;
        int oldProgram=glGetInteger(GL_CURRENT_PROGRAM);
        int oldUnit=glGetInteger(GL_ACTIVE_TEXTURE);
        int oldFbo=glGetInteger(GL_FRAMEBUFFER_BINDING_EXT);
        boolean separate=caps.GL_EXT_framebuffer_blit || caps.GL_ARB_framebuffer_object;
        int oldRead=separate?glGetInteger(0x8CAA):oldFbo;
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        try {
            glActiveTexture(GL_TEXTURE0);
            if (program==0) create(w,h);
            else if(width!=w || height!=h){
                width=w; height=h; resize(current); resize(history); resize(output);
            }
            glUseProgram(program);
            glDisable(GL_SCISSOR_TEST); glDisable(GL_DEPTH_TEST); glDisable(GL_STENCIL_TEST);
            glDisable(GL_BLEND); glDisable(GL_CULL_FACE); glDisable(GL_ALPHA_TEST);
            glDisable(GL_COLOR_LOGIC_OP);
            glColorMask(true,true,true,true);
            glPolygonMode(GL_FRONT_AND_BACK,GL_FILL);
            glViewport(0,0,w,h);
            glBindFramebufferEXT(GL_FRAMEBUFFER_EXT,oldFbo);
            glBindTexture(GL_TEXTURE_2D,current);
            glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h);
            glActiveTexture(GL_TEXTURE1);
            glBindTexture(GL_TEXTURE_2D,ready?history:current);
            glBindFramebufferEXT(GL_FRAMEBUFFER_EXT,fbo);
            glFramebufferTexture2DEXT(GL_FRAMEBUFFER_EXT,GL_COLOR_ATTACHMENT0_EXT,GL_TEXTURE_2D,output,0);
            glDrawBuffer(GL_COLOR_ATTACHMENT0_EXT);
            if (glCheckFramebufferStatusEXT(GL_FRAMEBUFFER_EXT)!=GL_FRAMEBUFFER_COMPLETE_EXT)
                throw new IllegalStateException();
            quad(ready?persistence:0);
            glBindFramebufferEXT(GL_FRAMEBUFFER_EXT,oldFbo);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D,output);
            quad(0);
            int tmp=history; history=output; output=tmp;
            ready=true;
        } catch (IOException | RuntimeException ex) { failed=true; }
        finally {
            glBindFramebufferEXT(GL_FRAMEBUFFER_EXT,oldFbo);
            if (oldRead!=oldFbo) glBindFramebufferEXT(0x8CA8,oldRead);
            glUseProgram(oldProgram);
            glActiveTexture(oldUnit);
            glPopAttrib();
            if (failed) reset();
        }
    }
}
