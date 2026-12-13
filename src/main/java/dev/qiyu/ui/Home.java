package dev.qiyu.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import dev.qiyu.client.Option;
import static dev.qiyu.client.Option.*;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import static org.lwjgl.opengl.GL11.*;
import javax.imageio.ImageIO;
import java.io.*;

public final class Home extends Screen {
    @Override boolean vanillaButtons(){return false;}
    private static ResourceLocation image;
    private static boolean failed;
    public Home(){super(null);}
    public void initGui(){super.initGui();Display.setTitle("Reitsil Client 3.1.2");brand();}
    private static ResourceLocation logo;
    private void brand(){
        if(logo!=null)return;
        try(InputStream in=Home.class.getResourceAsStream("/assets/qiyu/icon.png")){
            java.awt.image.BufferedImage source=ImageIO.read(in);
            int[] sizes={16,32,48,256};
            java.nio.ByteBuffer[] icons=new java.nio.ByteBuffer[sizes.length];
            for(int i=0;i<sizes.length;i++){
                int size=sizes[i];
                java.awt.image.BufferedImage icon=new java.awt.image.BufferedImage(size,size,2);
                java.awt.Graphics2D g=icon.createGraphics();
                try{g.drawImage(source.getScaledInstance(size,size,java.awt.Image.SCALE_AREA_AVERAGING),0,0,null);}
                finally{g.dispose();}
                if(size==256)logo=mc.getTextureManager().getDynamicTextureLocation("reitsil-icon",new DynamicTexture(icon));
                java.nio.ByteBuffer pixels=icons[i]=org.lwjgl.BufferUtils.createByteBuffer(size*size*4);
                for(int y=0;y<size;y++)for(int x=0;x<size;x++){
                    int rgba=icon.getRGB(x,y);pixels.putInt(rgba<<8|rgba>>>24);
                }
                pixels.flip();
            }
            Display.setIcon(icons);
        }catch(Exception ignored){}
    }
    private void mark(int offset){
        int x=panelLeft+116,y=panelTop+1+offset;
        glColor4f(offset==0?1:0,offset==0?1:0,offset==0?1:0,offset==0?1:.25f);
        glBegin(GL_QUADS);
        glTexCoord2f(0,0);glVertex2i(x,y);glTexCoord2f(0,1);glVertex2i(x,y+78);
        glTexCoord2f(1,1);glVertex2i(x+78,y+78);glTexCoord2f(1,0);glVertex2i(x+78,y);
        glEnd();
    }
    static void lake(Minecraft mc,int w,int h){
        if(image==null && !failed)try(InputStream in=Home.class.getResourceAsStream("/assets/qiyu/lake.png")){
            image=mc.getTextureManager().getDynamicTextureLocation("reitsil-lake",new DynamicTexture(ImageIO.read(in)));
        }catch(Exception e){failed=true;}
        if(image==null){drawRect(0,0,w,h,0xff211c36);return;}
        double t=UI_ANIM.on()?System.nanoTime()/1e9*2*Math.PI/32:0;
        double scale=Math.max(w/1920.,h/1080.)*1.04;
        double u=w/3840./scale,v=h/2160./scale,a=.5+.015*Math.sin(t),b=.5+.009*Math.sin(t*2);
        mc.getTextureManager().bindTexture(image);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glColor4f(1,1,1,1);
        glBegin(GL_QUADS);
        glTexCoord2d(a-u,b-v);glVertex2i(0,0);glTexCoord2d(a-u,b+v);glVertex2i(0,h);
        glTexCoord2d(a+u,b+v);glVertex2i(w,h);glTexCoord2d(a+u,b-v);glVertex2i(w,0);
        glEnd();
        drawRect(0,0,w,h,0x30110e23);
        if(UI_ANIM.on())for(int i=0;i<38;i++){
            int x=(int)(w*(.5+.49*Math.sin(i*41.3)+.01*Math.sin(2*t+i)));
            int y=(int)(h*(.52+.42*Math.cos(i*81.2)+.02*Math.sin(t*3+i)));
            drawRect(x,y,x+1,y+1,((int)(88+75*Math.cos(t*4+i))<<24)|0xede3ff);
        }
    }
    void paint(int x,int y){
        int r=width-panelLeft-100,top=6-panelTop;
        button("Animations  "+UI_ANIM.display(),r,top,94,UI_ANIM.on(),x,y);
        button("Access Token",6-panelLeft,top,88,false,x,y);
        if(logo!=null){
            mc.getTextureManager().bindTexture(logo);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
            glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
            mark(2);mark(0);
        }
        surface(58,78,194,134,10,0x64141028,0x40e0d8ff);
        surface(65,85,180,24,6,over(x,y,65,85,180,24)?0xfa8465bf:0xee684d9e,0xffe5d9ff);
        center("Multiplayer",155,93,LIGHT);
        button("Singleplayer",65,113,180,false,x,y);
        button("Client Settings",65,137,180,true,x,y);
        button("Customization",65,161,180,false,x,y);
        button("Options",65,185,88,false,x,y);button("Quit",157,185,88,false,x,y);
        text("1.7.10   /   3.1.2",6-panelLeft,height-panelTop-13,GRAY);
        right(mc.getSession().getUsername(),width-panelLeft-6,height-panelTop-13,LIGHT);
    }
    protected void mouseClicked(int mx,int my,int b){
        if(b!=0)return;
        int x=mx-panelLeft,y=my-panelTop;
        if(over(mx,my,width-100,6,94,20)){UI_ANIM.cycle(1);Option.save();}
        else if(over(mx,my,6,6,88,20))mc.displayGuiScreen(new AccountScreen(this));
        else if(over(x,y,65,85,180,24))mc.displayGuiScreen(new Servers(this));
        else if(over(x,y,65,113,180,20))mc.displayGuiScreen(new GuiSelectWorld(this));
        else if(over(x,y,65,137,180,20))mc.displayGuiScreen(new Panel(this));
        else if(over(x,y,65,161,180,20))mc.displayGuiScreen(new Wardrobe(this));
        else if(over(x,y,65,185,88,20))mc.displayGuiScreen(new GuiOptions(this,mc.gameSettings));
        else if(over(x,y,157,185,88,20))mc.shutdown();
    }
    protected void keyTyped(char c,int k){if(k==Keyboard.KEY_RSHIFT)mc.displayGuiScreen(new Panel(this));}
}
