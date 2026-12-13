package dev.qiyu.ui;

import dev.qiyu.client.Option;
import dev.qiyu.auth.Skins;
import dev.qiyu.render.State;
import java.nio.file.*;
import java.io.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.concurrent.FutureTask;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.ImageBufferDownload;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.util.*;
import static org.lwjgl.opengl.GL11.*;
import static dev.qiyu.client.Option.*;

public final class Wardrobe extends Screen {
    private static final ModelBiped preview=new ModelBiped();
    private static final Map<ModelBiped,ModelRenderer[]> arms=new IdentityHashMap<>();
    private static final ResourceLocation[][] textures=new ResourceLocation[3][];
    private static final int[] active=new int[3];
    private static int speed,swing;
    private static boolean slim,loaded;
    private int page,slot=1,drag=-1,confirm;
    private float angle=22;
    private String status="Enter a player name or copy a PNG path";
    private FutureTask<byte[]> job;
    Wardrobe(GuiScreen parent){super(parent);init();slot=Math.max(1,active[0]);}
    private static String key(int page,int id){return (page==0?"skin.":"cape.")+id;}
    private static Path file(int p,int n){return dir.resolve("wardrobe").resolve(key(p,n)+".png");}
    private static void init(){
        if(loaded||dir==null)return;
        loaded=true;
        slim=number("slim",0)==1;speed=Math.max(1,Math.min(20,number("cape.fps",8)));
        swing=Math.max(0,Math.min(200,number("cape.swing",100)));
        for(int i=0;i<2;i++){
            int id=number(key(i,0),0);
            if(id>0&&(i==1||id<=8))try{equip(i,id);}catch(Exception ignored){}
        }
    }
    private static byte[] read(Path path)throws IOException{
        if(!Files.isRegularFile(path)||Files.size(path)>2097152)throw new IOException();
        return Files.readAllBytes(path);
    }
    static BufferedImage decode(byte[] bytes,int page)throws IOException{
        DataInputStream h=new DataInputStream(new ByteArrayInputStream(bytes));
        if(h.readLong()!=0x89504e470d0a1a0aL||h.readInt()!=13||h.readInt()!=0x49484452)throw new IOException();
        int w=h.readInt(),y=h.readInt();
        if(page==0?(w!=64||y!=32&&y!=64):((w!=64&&w!=128&&w!=256)||y<=0||y%(w/2)!=0||y>w*16))throw new IOException();
        try(MemoryCacheImageInputStream in=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
            javax.imageio.ImageReader reader=ImageIO.getImageReadersByFormatName("png").next();
            try{
                reader.setInput(in,true,true);
                if(reader.getWidth(0)!=w||reader.getHeight(0)!=y)throw new IOException();
                return reader.read(0);
            }finally{reader.dispose();}
        }
    }
    private static byte[] encode(BufferedImage image)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(MemoryCacheImageOutputStream dst=new MemoryCacheImageOutputStream(out)){
            if(!ImageIO.write(image,"png",dst))throw new IOException();
        }
        return out.toByteArray();
    }
    private static void equip(int p,int n)throws IOException{
        TextureManager manager=Minecraft.getMinecraft().getTextureManager();
        BufferedImage image=n==0?null:decode(read(file(p==2?1:p,n)),p==2?1:p);
        int w=n==0?64:image.getWidth(),count=n==0?0:p==0?1:image.getHeight()/(w/2);
        ResourceLocation[] frames=new ResourceLocation[count];
        if(textures[p]!=null)for(ResourceLocation loc:textures[p])manager.deleteTexture(loc);
        for(int i=0;i<count;i++){
            BufferedImage frame=image.getSubimage(0,i*(w/2),w,w/2);
            if(p==0)frame=new ImageBufferDownload().parseUserSkin(frame);
            frames[i]=new ResourceLocation("reitsil","local/"+p+"/"+i);
            manager.loadTexture(frames[i],new DynamicTexture(frame));
        }
        textures[p]=frames; active[p]=n; if(p!=2)extra.setProperty(key(p,0),""+n);
    }
    public static ResourceLocation texture(ResourceLocation base,boolean cape){
        init();
        ResourceLocation[] f=textures[cape?1:0];
        return f==null||f.length==0?base:f[(int)((System.currentTimeMillis()/ (1000/speed))%f.length)];
    }
    public static float angle(float value,float x){
        if(active[1]==0)return value;
        float rest=x==1?6:0;
        return rest+(value-rest)*swing/100f;
    }
    public static void model(ModelBiped m,boolean self){
        init();
        boolean narrow=self&&slim&&active[0]!=0;
        ModelRenderer[] pair=arms.get(m);
        if(pair==null){
            if(!narrow)return;
            ModelRenderer r=new ModelRenderer(m,40,16),l=new ModelRenderer(m,40,16);
            r.addBox(-2,-2,-2,3,12,4);r.setRotationPoint(-5,2,0);
            l.mirror=true;l.addBox(-1,-2,-2,3,12,4);l.setRotationPoint(5,2,0);
            arms.put(m,pair=new ModelRenderer[]{m.bipedRightArm,m.bipedLeftArm,r,l});
        }
        m.bipedRightArm=pair[narrow?2:0];m.bipedLeftArm=pair[narrow?3:1];
    }
    private void mannequin(){
        State.begin();
        try{
            glEnable(GL_DEPTH_TEST);glDepthMask(true);glDisable(GL_CULL_FACE);
            glEnable(GL_ALPHA_TEST);glAlphaFunc(GL_GREATER,.1f);
            glTranslatef(panelLeft+61,panelTop+81,75);glScalef(52,52,-52);
            glRotatef(8,1,0,0);glRotatef(angle,0,1,0);
            mc.getTextureManager().bindTexture(texture(AbstractClientPlayer.locationStevePng,false));
            model(preview,true);
            preview.bipedHead.render(.0625f);preview.bipedHeadwear.render(.0625f);
            preview.bipedBody.render(.0625f);preview.bipedLeftArm.render(.0625f);preview.bipedRightArm.render(.0625f);
            preview.bipedLeftLeg.render(.0625f);preview.bipedRightLeg.render(.0625f);
            ResourceLocation cape=page==1&&active[2]!=0?textures[2][(int)((System.currentTimeMillis()/(1000/speed))%textures[2].length)]:texture(null,true);
            if(cape!=null){
                mc.getTextureManager().bindTexture(cape);
                glTranslatef(0,0,.135f);glRotatef(6+swing*(.13f+.04f*(float)Math.sin(System.nanoTime()*3e-9)),1,0,0);glRotatef(180,0,1,0);
                preview.renderCloak(.0625f);
            }
        }finally{State.end();}
    }
    private String username="",rename;
    private int selection(){return active[2]!=0?active[2]:active[1];}
    private String caption(int id){return extra.getProperty("name.cape."+id,""+id);}
    private void saveName(){
        if(rename.trim().isEmpty())extra.remove("name.cape."+selection());
        else extra.setProperty("name.cape."+selection(),rename.trim());
        rename=null;Option.save();status="Name saved";
    }
    private boolean entering;
    private final Scroll library=new Scroll();
    private final ArrayList<Integer> capes=new ArrayList<>();
    private final ResourceLocation[] thumb=new ResourceLocation[12];
    private final int[] cached=new int[12];
    private FutureTask<File[]> picker;
    private final ArrayDeque<File> imports=new ArrayDeque<>();
    private int imported,failed;
    private void refresh(){
        capes.clear();
        try(DirectoryStream<Path> stream=Files.newDirectoryStream(dir.resolve("wardrobe"),"cape.*.png")){
            for(Path path:stream){
                String s=path.getFileName().toString();
                if(s.matches("cape\\.[1-9][0-9]{0,7}\\.png")&&Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))
                    capes.add(Integer.parseInt(s.split("\\.")[1]));
            }
        }catch(IOException ignored){}
        Collections.sort(capes,(a,b)->{
            int order=Boolean.compare(extra.containsKey("fav.cape."+b),extra.containsKey("fav.cape."+a));
            return order!=0?order:Integer.compare(a,b);
        });
        library.layout(56,101,(capes.size()+2)/3*51);
    }
    private void thumbnail(int i,int id,int x,int y){
        int n=i%thumb.length;
        if(cached[n]!=id){
            cached[n]=id;
            try{
                BufferedImage image=decode(read(file(1,id)),1);
                int unit=image.getWidth()/64;
                if(thumb[n]!=null)mc.getTextureManager().deleteTexture(thumb[n]);
                thumb[n]=new ResourceLocation("reitsil","cape_preview/"+n);
                mc.getTextureManager().loadTexture(thumb[n],new DynamicTexture(image.getSubimage(unit,unit,10*unit,16*unit)));
            }catch(IOException ex){thumb[n]=null;}
        }
        if(thumb[n]==null){center("?",x+26,y+18,GRAY);return;}
        mc.getTextureManager().bindTexture(thumb[n]);
        glColor4f(1,1,1,1);
        glEnable(GL_TEXTURE_2D);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        int a=panelLeft+x+16,b=panelTop+y+2;
        glBegin(GL_QUADS);
        glTexCoord2f(0,0);glVertex2i(a,b);glTexCoord2f(0,1);glVertex2i(a,b+32);
        glTexCoord2f(1,1);glVertex2i(a+20,b+32);glTexCoord2f(1,0);glVertex2i(a+20,b);glEnd();
    }
    private void gallery(int x,int y){
        library.update();
        clip(118,56,175,101,1);
        try{
            if(capes.isEmpty()){center("Your cape library",207,88,LIGHT);center("Add PNGs to begin",207,105,GRAY);}
            for(int i=library.offset()/51*3;i<capes.size();i++){
                int a=119+i%3*58,b=56+i/3*51-library.offset(),id=capes.get(i);
                if(b>=157)break;
                surface(a,b,54,48,5,over(x,y,a,b,54,48)?0x88645786:0x50100c22,id==selection()?GREEN:0x99ccccff);
                thumbnail(i,id,a,b);
                center((extra.containsKey("fav.cape."+id)?"* ":"")+trim(caption(id),38),a+26,b+37,id==active[1]?GREEN:LIGHT);
            }
        }finally{glDisable(GL_SCISSOR_TEST);}
        library.paint(this,296);
        if(rename!=null){
            surface(119,160,132,20,5,0x6618132b,GREEN);
            text(trim(rename,116)+"_",124,166,LIGHT);button("Save",254,160,46,true,x,y);
        }else{
            button("Add",119,160,32,true,x,y);button("Apply",153,160,40,active[2]!=0,x,y);
            button("Name",195,160,37,false,x,y);button("*",234,160,19,extra.containsKey("fav.cape."+selection()),x,y);
            button(confirm==1?"Sure?":"Delete",255,160,45,confirm==1,x,y);
        }
        button("Off",119,196,34,false,x,y);
        button("FPS "+speed,156,196,56,false,x,y);
        button("Swing "+swing+"%",215,196,85,false,x,y);
    }
    private void chooseCapes(){
        status="Select one or more PNGs";
        picker=new FutureTask<>(()->{
            java.awt.FileDialog dialog=new java.awt.FileDialog((java.awt.Frame)null,"Import capes",java.awt.FileDialog.LOAD);
            try{dialog.setMultipleMode(true);dialog.setFile("*.png");dialog.setVisible(true);return dialog.getFiles();}
            finally{dialog.dispose();}
        });
        java.awt.EventQueue.invokeLater(picker);
    }
    private void importCapes(){
        if(picker!=null){
            if(!picker.isDone())return;
            imported=failed=0;
            try{Collections.addAll(imports,picker.get());status="Select a cape to preview it";}
            catch(Exception e){status="File picker unavailable";}
            picker=null;
        }
        if(imports.isEmpty())return;
        File input=imports.remove();
        try{
            int id=1;
            while(Files.exists(file(1,id),LinkOption.NOFOLLOW_LINKS))id++;
            byte[] bytes=encode(decode(read(input.toPath()),1));
            Path target=file(1,id);Files.createDirectories(target.getParent());
            Path temp=Files.createTempFile(target.getParent(),"cape",".tmp");
            try{Files.write(temp,bytes);Files.move(temp,target);}finally{Files.deleteIfExists(temp);}
            imported++;
        }catch(Exception e){failed++;}
        if(imports.isEmpty()){refresh();status="Added "+imported+"  /  Skipped "+failed+"  /  Click to wear";}
        else status="Importing... "+imports.size()+" left";
    }
    private void capeClick(int x,int y,int check)throws IOException{
        int id=selection();
        if(rename!=null){
            if(over(x,y,254,160,46,20))saveName();
            else if(!over(x,y,119,160,132,20))rename=null;
            return;
        }
        if(x>=292&&x<305&&library.press(y))return;
        if(over(x,y,119,56,174,101)){
            int dy=y-56+library.offset(),i=dy/51*3+(x-119)/58;
            if(i<capes.size()&&(x-119)%58<54&&dy%51<48){
                equip(2,capes.get(i));status="Preview  /  "+caption(active[2]);return;
            }
        }else if(over(x,y,119,160,32,20))chooseCapes();
        else if(id>0&&over(x,y,153,160,40,20)){equip(1,id);equip(2,0);status="Wearing "+caption(id);}
        else if(id>0&&over(x,y,195,160,37,20)){rename=caption(id);return;}
        else if(over(x,y,119,196,34,20)){equip(2,0);equip(1,0);status="Local cape disabled";}
        else if(over(x,y,156,196,56,20)){speed=speed%20+1;extra.setProperty("cape.fps",""+speed);}
        else if(over(x,y,215,196,85,20)){swing=(swing+25)%225;extra.setProperty("cape.swing",""+swing);}
        else if(id>0&&over(x,y,234,160,19,20)){
            String key="fav.cape."+id;
            if(extra.remove(key)==null)extra.setProperty(key,"1");
            refresh();library.reset();
        }else if(id>0&&over(x,y,255,160,45,20)){
            if(check!=1){confirm=1;status="Delete local cape "+id+"?";return;}
            Files.deleteIfExists(file(1,id));extra.remove("fav.cape."+id);
            extra.remove("name.cape."+id);Arrays.fill(cached,0);equip(2,0);if(active[1]==id)equip(1,0);refresh();status="Cape removed";
        }
        Option.save();
    }
    public void onGuiClosed(){
        rename=null;
        try{equip(2,0);}catch(IOException ignored){}
        for(int i=0;i<thumb.length;i++)if(thumb[i]!=null){
            mc.getTextureManager().deleteTexture(thumb[i]);thumb[i]=null;cached[i]=0;
        }
    }
    public void handleMouseInput(){
        super.handleMouseInput();
        int wheel=org.lwjgl.input.Mouse.getEventDWheel();
        if(page==1&&wheel!=0)library.move(-Math.signum(wheel)*58);
    }
    protected void mouseReleased(int x,int y,int b){library.release();drag=-1;}
    private void fetch(int check){
        if(username.isEmpty()){status="Enter a player name";return;}
        if(Files.exists(file(0,slot))&&check!=4){confirm=4;status="Fetch again to replace slot "+slot;return;}
        entering=false;confirm=0;
        final String user=username;start(new FutureTask<>(()->Skins.download(user)));
    }
    protected void keyTyped(char c,int k){
        if(rename!=null){
            if(k==1)rename=null;
            else if(k==28||k==156)saveName();
            else if(k==14&&!rename.isEmpty())rename=rename.substring(0,rename.length()-1);
            else if(rename.length()<16&&(Character.isLetterOrDigit(c)||" _-".indexOf(c)>=0))rename+=c;
            return;
        }
        if(!entering){super.keyTyped(c,k);return;}
        if(k==org.lwjgl.input.Keyboard.KEY_ESCAPE){entering=false;return;}
        if(k==org.lwjgl.input.Keyboard.KEY_RETURN){fetch(confirm);return;}
        confirm=0;
        if(k==org.lwjgl.input.Keyboard.KEY_BACK&&!username.isEmpty())username=username.substring(0,username.length()-1);
        else if(k==org.lwjgl.input.Keyboard.KEY_V&&isCtrlKeyDown()){
            String s=getClipboardString().trim();if(s.matches("[a-zA-Z0-9_]{1,16}"))username=s;
        }else if(username.length()<16&&String.valueOf(c).matches("[a-zA-Z0-9_]"))username+=c;
    }
    void paint(int x,int y){
        heading("Customization","Local preview");
        surface(10,33,102,147,4,0x65080617,0x99ccccff);
        mannequin();center("Drag to rotate",61,166,GRAY);
        button("Skins",119,32,56,page==0,x,y);button("Capes",179,32,56,page==1,x,y);button("Theme",239,32,61,false,x,y);
        if(page==1)gallery(x,y);else{
        for(int i=1;i<=8;i++){
            boolean fav=extra.containsKey("fav."+key(page,i));
            button((fav?"* ":"")+i+(i==active[page]?" +":""),119+(i-1)%4*46,57+(i-1)/4*23,43,i==slot,x,y);
        }
        surface(119,104,121,20,5,0x6618132b,entering?GREEN:0x88c2b4ea);
        text(username.isEmpty()&&!entering?"Player name":username+(entering?"_":""),124,110,LIGHT);
        button(confirm==4?"Sure?":"Fetch",243,104,57,true,x,y);
        button("Favorite",119,127,89,false,x,y);button(confirm==1?"Delete now?":"Delete",211,127,89,confirm==1,x,y);
        button("Import PNG",119,150,89,false,x,y);
        button(slim?"Slim":"Classic",211,150,89,false,x,y);
        button("Restore",119,196,60,false,x,y);
        button(confirm==2?"Confirm upload":"Sync to account",182,196,118,confirm==2,x,y);
        }
        text(trim(status,290),10,183,GREEN);
        button("Back",10,196,102,false,x,y);
    }
    private void start(FutureTask<byte[]> work){
        job=work;status="Working...";
        Thread t=new Thread(job,"Reitsil wardrobe");t.setDaemon(true);t.start();
    }
    @Override public void updateScreen(){
        importCapes();
        if(job==null||!job.isDone())return;
        try{
            byte[] bytes=job.get();
            if(bytes==null)status="Skin uploaded";else store(bytes);
        }catch(Exception e){status="Cannot read skin or account unavailable";}
        finally{job=null;}
    }
    private void store(byte[] bytes)throws IOException{
        Path path=file(page,slot);
        bytes=encode(decode(bytes,page));
        Files.createDirectories(path.getParent());
        Path tmp=Files.createTempFile(path.getParent(),"png",".tmp");
        try{Files.write(tmp,bytes);Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
        finally{Files.deleteIfExists(tmp);}
        equip(page,slot);Option.save();status="Equipped slot "+slot;
    }
    @Override protected void mouseClickMove(int x,int y,int b,long ms){
        if(page==1)library.drag(y-panelTop);
        if(drag>=0){angle+=2*(x-drag);drag=x;}
    }
    @Override protected void mouseClicked(int mx,int my,int b){
        int x=mx-panelLeft,y=my-panelTop,check=confirm;confirm=0;drag=-1;
        if(b!=0||job!=null||picker!=null||!imports.isEmpty())return;
        entering=false;
        if(over(x,y,10,196,102,20)){mc.displayGuiScreen(parent);return;}
        if(over(x,y,10,33,102,140)){drag=mx;return;}
        if(over(x,y,239,32,61,20)){mc.displayGuiScreen(new Theme(this));return;}
        if(over(x,y,119,32,116,20)){
            rename=null;page=x<179?0:1;angle=page==0?22:158;slot=Math.max(1,active[page]);
            if(page==1){refresh();library.reset();}
            status=page==0?"Enter a player name or copy a PNG path":"PNG width 64, 128 or 256  /  Up to 32 frames";return;
        }
        try{
            if(page==1){capeClick(x,y,check);return;}
            for(int i=1;i<=8;i++)if(over(x,y,119+(i-1)%4*46,57+(i-1)/4*23,43,20)){
                slot=i;
                if(!Files.exists(file(page,i))){status="Empty slot "+slot+"  /  Copy PNG file path";return;}
                equip(page,i);status="Equipped slot "+slot;Option.save();return;
            }
            if(over(x,y,119,150,89,20)){
                if(Files.exists(file(page,slot))&&check!=3){confirm=3;status="Click Import again to replace slot "+slot;return;}
                String path=getClipboardString().trim().replace("\"","");
                if(!path.toLowerCase(Locale.ROOT).endsWith(".png"))throw new IOException();
                store(read(Paths.get(path)));
            }else if(over(x,y,119,104,121,20)){entering=true;
            }else if(over(x,y,243,104,57,20)){fetch(check);
            }else if(over(x,y,119,127,89,20)){
                String key="fav."+key(page,slot);
                if(extra.remove(key)==null)extra.setProperty(key,"1");
            }else if(over(x,y,211,127,89,20)){
                if(check!=1){confirm=1;status="Delete local slot "+slot+"?";return;}
                Files.deleteIfExists(file(page,slot));extra.remove("fav."+key(page,slot));
                if(active[page]==slot)equip(page,0);status="Slot cleared";
            }else if(over(x,y,119,196,60,20)){equip(0,0);status="Using default";}
            else if(over(x,y,211,150,89,20)){
                slim=!slim;extra.setProperty("slim",slim?"1":"0");
            }else if(over(x,y,182,196,118,20)){
                if(active[0]!=slot){status="Equip a skin first";return;}
                final Session session=mc.getSession();
                if(check!=2){confirm=2;status="Change official skin for "+session.getUsername()+"?";return;}
                final byte[] png=encode(decode(read(file(0,slot)),0));
                final boolean narrow=slim;
                start(new FutureTask<>(()->{Skins.upload(session,narrow,png);return null;}));
            }
            Option.save();
        }catch(Exception e){status="Check copied path, PNG size or slot";}
    }
}
